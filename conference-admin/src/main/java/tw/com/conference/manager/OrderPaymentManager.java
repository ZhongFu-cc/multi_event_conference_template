package tw.com.conference.manager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import ecpay.payment.integration.AllInOne;
import ecpay.payment.integration.domain.AioCheckOutOneTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tw.com.conference.constants.I18nMessageKey;
import tw.com.conference.constants.OrderConstants;
import tw.com.conference.enums.ECpayRtnCodeEnum;
import tw.com.conference.enums.GroupRegistrationEnum;
import tw.com.conference.enums.OrderStatusEnum;
import tw.com.conference.enums.RegistrationGroupStatusEnum;
import tw.com.conference.exception.OrderPaymentException;
import tw.com.conference.exception.RegistrationClosedException;
import tw.com.conference.helper.AttendeeAdmissionHelper;
import tw.com.conference.helper.MessageHelper;
import tw.com.conference.pojo.DTO.ECPayDTO.ECPayResponseDTO;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.pojo.entity.Orders;
import tw.com.conference.pojo.entity.OrdersItem;
import tw.com.conference.pojo.entity.Payment;
import tw.com.conference.pojo.entity.RegistrationGroup;
import tw.com.conference.pojo.entity.RegistrationGroupMember;
import tw.com.conference.service.AttendeeEventService;
import tw.com.conference.service.MemberService;
import tw.com.conference.service.OrdersItemService;
import tw.com.conference.service.OrdersService;
import tw.com.conference.service.PaymentService;
import tw.com.conference.service.PromoCodeRedemptionService;
import tw.com.conference.service.RegistrationGroupMemberService;
import tw.com.conference.service.RegistrationGroupService;
import tw.com.conference.service.SettingService;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderPaymentManager {

	@Value("${project.payment.client-back-url}")
	private String CLIENT_BACK_URL;

	@Value("${project.payment.return-url}")
	private String RETURN_URL;

	@Value("${project.payment.prefix}")
	private String PREFIX;

	private final MessageHelper messageHelper;
	private final AttendeeAdmissionHelper attendeeAdmissionHelper;
	private final MemberService memberService;
	private final OrdersService ordersService;
	private final OrdersItemService ordersItemService;
	private final PaymentService paymentService;
	private final AttendeeEventService attendeeEventService;
	private final PromoCodeRedemptionService promoCodeRedemptionService;
	private final RegistrationGroupService registrationGroupService;
	private final RegistrationGroupMemberService registrationGroupMemberService;
	private final SettingService settingService;

	private static final AtomicInteger SEQ = new AtomicInteger(0);
	private static volatile long lastMillis = -1L;

	/**
	 * 使用 project.payment.prefix + <br>
	 * 時間戳轉Base36 ,減少長度 + <br>
	 * 同毫秒內的三位數序列號 <br>
	 * 產生廠商訂單編號
	 * 
	 * @return
	 */
	private String generateTradeNo() {

		// 1.拿到配置文件的payment 前墜
		String prefix = PREFIX;

		// 2.prefix 最多 9 碼 
		if (prefix.length() > 9) {
			prefix = prefix.substring(0, 9);
		}

		// 3.拿到當下毫秒級的時間戳
		long now = System.currentTimeMillis();

		// 4.同毫秒內 sequence 控制
		if (now == lastMillis) {
			int seq = SEQ.incrementAndGet();
			if (seq >= 1000) {
				// 同毫秒超過999則交易等待下一毫秒
				while (System.currentTimeMillis() == now) {
					// 讓出 CPU，允許 JVM 排程其他 thread 執行
					Thread.yield();
				}
				now = System.currentTimeMillis();
				SEQ.set(0);
			}
		} else {
			SEQ.set(0);
			lastMillis = now;
		}

		// 5.Base36 壓縮時間戳
		String base36Time = Long.toString(now, 36).toUpperCase();

		// 6.格式化 3位數的 sequence , 
		String seqPart = String.format("%03d", SEQ.get());

		// 7.組裝TradeNo
		System.out.println(prefix + base36Time + seqPart);

		return prefix + base36Time + seqPart;

	}

	/**
	 * 產生付款頁面
	 * 
	 * @param orderId
	 * @return
	 */
	public String generatePaymentPage(Long orderId) {

		// 獲取當前時間
		LocalDateTime now = LocalDateTime.now();

		// 先判斷是否處於可註冊時間，當超出註冊時間直接拋出異常，讓全局異常去處理
		if (!settingService.isRegistrationOpen()) {
			throw new RegistrationClosedException(messageHelper.get(I18nMessageKey.Payment.CLOSED));
		}

		// 1.創建綠界全方位金流對象
		AllInOne allInOne = new AllInOne("");

		// 2.創建信用卡一次付清模式
		AioCheckOutOneTime aioCheckOutOneTime = new AioCheckOutOneTime();

		// 3.根據前端傳來的資料,獲取訂單
		Orders order = ordersService.getOrders(orderId);

		// 4.根據訂單ID,獲取這個訂單的持有者Member，如果訂單為子報名者要求產生，則直接拋出錯誤
		Member member = memberService.getMember(order.getMemberId());
		if (GroupRegistrationEnum.SLAVE.getValue().equals(member.getGroupRole())) {
			throw new OrderPaymentException(messageHelper.get(I18nMessageKey.Payment.Group.MUST_BE_PRIMARY));
		}

		// 5.獲取當前時間並格式化，為了填充交易時間
		String nowFormat = now.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"));

		// 訂單交易編號,僅接受20位長度，編號不可重複，使用自定義生成function 處理
		aioCheckOutOneTime.setMerchantTradeNo(this.generateTradeNo());
		// 設定交易日期
		aioCheckOutOneTime.setMerchantTradeDate(nowFormat);
		// 綠界金流 僅接受新台幣 以及整數的金額，所以BigDecimal 要進行去掉無意義的0以及轉換成String
		aioCheckOutOneTime.setTotalAmount(order.getTotalAmount().stripTrailingZeros().toPlainString());
		// 設定交易描述
		aioCheckOutOneTime.setTradeDesc(
				"This payment page only displays the total order amount. For details, please see the website membership page");
		// 設定交易產品名稱概要,他沒有辦法一個item對應一個amount , 但可以透過#將item分段顯示
		// 例如: item01#item02#item03
		aioCheckOutOneTime.setItemName(order.getItemsSummary());
		// 設定付款完成後，返回的前端網址，這邊讓他回到官網
		aioCheckOutOneTime.setClientBackURL(CLIENT_BACK_URL);
		// 設定付款完成通知的網址,應該可以直接設定成後端API，實證有效
		aioCheckOutOneTime.setReturnURL(RETURN_URL);
		// 這邊不需要他回傳額外付款資料
		aioCheckOutOneTime.setNeedExtraPaidInfo("N");
		// 設定英文介面，不特別設定為 繁體中文
		aioCheckOutOneTime.setLanguage("ENG");
		// 這邊使用他預留的客製化欄位,填入我們的訂單ID,當他透過return URL 觸發我們API時會回傳
		// 這邊因為還是只能String , 所以要將Long 類型做轉換
		aioCheckOutOneTime.setCustomField1(String.valueOf(order.getOrdersId()));

		// 6.前述設定完成,放入全方位金流對象
		String form = allInOne.aioCheckOut(aioCheckOutOneTime, null);
		System.out.println("產生的form " + form);
		return form;

	}

	/**
	 * 處理綠界的回調資訊
	 * 
	 * @param ECPayResponseDTO
	 */
	@Transactional
	public void handleEcpayCallback(ECPayResponseDTO ECPayResponseDTO) {

		// 1.新增此筆交易明細
		Payment payment = paymentService.addPayment(ECPayResponseDTO);

		// 2.獲取此筆交易的訂單
		Orders currentOrder = ordersService.getOrders(payment.getOrdersId());

		// 會員可能開著綠界付款頁時刪除了訂單，之後才完成付款
		// 此時保留交易明細並正常結束 (拋出異常會連交易明細一起回滾)，由後台人工退款
		if (currentOrder == null) {
			log.warn("收到付款通知但找不到訂單，若為付款成功需人工退款。交易明細ID: {}, 訂單ID: {}, 回傳代碼: {}, 金額: {}",
					payment.getPaymentId(), payment.getOrdersId(), payment.getRtnCode(), payment.getTradeAmt());
			return;
		}

		// 3.查詢此訂單的會員
		Member member = memberService.getMember(currentOrder.getMemberId());

		// 4.付款成功，更新訂單的付款狀態
		if (ECpayRtnCodeEnum.SUCCESS.getCode().equals(payment.getRtnCode())) {

			// 如果當前訂單狀態不是 '付款成功' 則變更狀態
			if (!currentOrder.getStatus().equals(OrderStatusEnum.PAYMENT_SUCCESS)) {
				this.markOrderPaid(currentOrder, member, null);
				log.info(currentOrder.getOrdersId() + " 付款成功，更新資料狀態");
			}

			// 5.付款失敗，更新訂單的付款狀態
		} else {
			// 如果已經成功過就不用在更新成失敗
			if (!currentOrder.getStatus().equals(OrderStatusEnum.PAYMENT_SUCCESS)) {
				// 5-1付款失敗，並更新這筆訂單資料
				currentOrder.setStatus(OrderStatusEnum.PAYMENT_FAILED);
				ordersService.updateById(currentOrder);
				log.warn(currentOrder.getOrdersId() + " 付款失敗，更新資料狀態");
			}
		}

	}

	/**
	 * 後台人工審核通過訂單<br>
	 * 適用於非系統金流收款 (匯款) 的情況
	 *
	 * @param ordersId
	 */
	@Transactional
	public void manualApprove(Long ordersId) {

		Orders order = ordersService.getOrders(ordersId);
		if (order == null) {
			throw new OrderPaymentException(messageHelper.get(I18nMessageKey.Payment.ORDER_NOT_FOUND));
		}

		// 已付款成功的訂單不重複處理
		if (OrderStatusEnum.PAYMENT_SUCCESS.equals(order.getStatus())) {
			return;
		}

		Member member = memberService.getMember(order.getMemberId());
		this.markOrderPaid(order, member, OrderConstants.REMARK_MANUAL_APPROVED);
		log.info(order.getOrdersId() + " 人工審核通過，更新資料狀態");
	}

	/**
	 * 訂單付款成功後的共用處理：<br>
	 * 更新訂單狀態 → 更新訂單內所有活動的報名付款狀態 → 移除未付款標籤 → 成為與會者<br>
	 * 團體訂單 (由負責人付款) 會對團體內所有成員做相同處理
	 *
	 * @param order  訂單
	 * @param member 訂單持有者
	 * @param remark 訂單備註，null 為不變更
	 */
	private void markOrderPaid(Orders order, Member member, String remark) {

		// 1.更新這筆訂單資料
		order.setStatus(OrderStatusEnum.PAYMENT_SUCCESS);
		if (remark != null) {
			order.setRemark(remark);
		}
		ordersService.updateById(order);

		// 2.先獲取這個訂單的細項，才知道這次付款包含哪些eventId
		List<OrdersItem> orderItems = ordersItemService.findOrderItemsByOrderId(order.getOrdersId());
		Set<Long> eventIds = orderItems.stream().map(OrdersItem::getEventId).collect(Collectors.toSet());

		// 3.找出這張訂單涵蓋的會員; 團體訂單為所有成員 (含負責人)，個人訂單為持有者本人
		RegistrationGroup registrationGroup = registrationGroupService.getByOrdersId(order.getOrdersId());
		List<Member> paidMembers = List.of(member);
		if (registrationGroup != null) {
			List<Long> memberIds = registrationGroupMemberService
					.findByGroupId(registrationGroup.getRegistrationGroupId())
					.stream()
					.map(RegistrationGroupMember::getMemberId)
					.toList();
			paidMembers = memberService.listByIds(memberIds);
			registrationGroupService.transitStatus(registrationGroup.getRegistrationGroupId(),
					RegistrationGroupStatusEnum.LOCKED, RegistrationGroupStatusEnum.PAID, order.getOrdersId());
		}

		// 4.更新報名的付款狀態
		for (Member paidMember : paidMembers) {
			attendeeEventService.batchConfirmPayment(paidMember.getMemberId(), eventIds);
		}

		// 5.若此訂單使用了優惠碼，將使用紀錄從 reserved 轉為 redeemed
		// (付款失敗不處理，額度維持占用，因為訂單還在、折扣已寫進金額)
		promoCodeRedemptionService.markRedeemed(order.getOrdersId());

		// 6.移除未付款標籤，成為與會者 (任一活動付清即具備與會者身分)
		// 這裡也會回填 attendee_event.attendee_id，場次報到要靠它關聯
		for (Member paidMember : paidMembers) {
			attendeeAdmissionHelper.admitAfterPayment(paidMember);
		}
	}

}

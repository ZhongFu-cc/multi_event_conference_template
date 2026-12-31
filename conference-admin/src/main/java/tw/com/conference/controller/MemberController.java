package tw.com.conference.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wf.captcha.SpecCaptcha;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.SaTokenInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tw.com.conference.convert.MemberConvert;
import tw.com.conference.enums.CommonStatusEnum;
import tw.com.conference.exception.RegistrationInfoException;
import tw.com.conference.manager.LegacyMemberManager;
import tw.com.conference.manager.MemberAuthManager;
import tw.com.conference.manager.MemberManager;
import tw.com.conference.manager.MemberOrderManager;
import tw.com.conference.manager.MemberRegistrationManager;
import tw.com.conference.manager.MemberReviewManager;
import tw.com.conference.manager.MemberTagManager;
import tw.com.conference.pojo.DTO.AddMemberForAdminDTO;
import tw.com.conference.pojo.DTO.ForgetPwdDTO;
import tw.com.conference.pojo.DTO.GroupRegistrationDTO;
import tw.com.conference.pojo.DTO.LegacyMemberActivateDTO;
import tw.com.conference.pojo.DTO.MemberEmailLogin;
import tw.com.conference.pojo.DTO.MemberIdCardLogin;
import tw.com.conference.pojo.DTO.MemberLoginDTO;
import tw.com.conference.pojo.DTO.ReviewMemberDTO;
import tw.com.conference.pojo.DTO.addEntityDTO.AddMemberDTO;
import tw.com.conference.pojo.DTO.addEntityDTO.AddTagToMemberDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutMemberDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutMemberForAdminDTO;
import tw.com.conference.pojo.VO.LegacyMemberActivateVO;
import tw.com.conference.pojo.VO.MemberOrderVO;
import tw.com.conference.pojo.VO.MemberTagVO;
import tw.com.conference.pojo.VO.MemberVO;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.saToken.StpKit;
import tw.com.conference.service.MemberService;
import tw.com.conference.utils.R;

@Tag(name = "會員API")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/member")
public class MemberController {

	private static final String LEGACY_LOGIN_DESCRIPTION = "先以帳號查詢今年會員，有就驗證密碼<br>"
			+ "今年會員中沒有此帳號時，改比對往年報名者資料：比對成功會寄送設定密碼連結到往年信箱，"
			+ "並回傳 code=409、data={status: \"LEGACY_MEMBER_FOUND\", maskedEmail: \"j***@gmail.com\"}<br>"
			+ "都比對不到則回傳「錯誤的帳號或密碼」";

	@Qualifier("businessRedissonClient")
	private final RedissonClient redissonClient;

	private final LegacyMemberManager legacyMemberManager;

	private final MemberService memberService;
	private final MemberConvert memberConvert;
	private final MemberOrderManager memberOrderManager;
	private final MemberRegistrationManager memberRegistrationManager;
	private final MemberAuthManager memberAuthManager;
	private final MemberTagManager memberTagManager;
	private final MemberManager memberManager;
	private final MemberReviewManager memberReviewManager;

	@GetMapping("/captcha")
	@Operation(summary = "獲取驗證碼")
	public R<HashMap<Object, Object>> captcha() {
		SpecCaptcha specCaptcha = new SpecCaptcha(130, 50, 5);
		String verCode = specCaptcha.text().toLowerCase();
		String key = "Captcha:" + UUID.randomUUID().toString();
		// 明確調用String類型的Bucket,存入String類型的Value 進redis並設置過期時間為30分鐘
		redissonClient.<String>getBucket(key).set(verCode, 30, TimeUnit.MINUTES);

		// 将key和base64返回给前端
		HashMap<Object, Object> hashMap = new HashMap<>();
		hashMap.put("key", key);
		hashMap.put("image", specCaptcha.toBase64());

		return R.ok(hashMap);
	}

	@GetMapping("owner")
	@Operation(summary = "查詢單一會員For會員本人")
	@Parameters({
			@Parameter(name = "Authorization-member", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckLogin(type = StpKit.MEMBER_TYPE)
	public R<MemberVO> getMemberForOwner() {
		// 根據token 拿取本人的數據
		Member memberCache = memberService.getMemberInfo();
		MemberVO memberVO = memberOrderManager.getMemberVO(memberCache.getMemberId());
		return R.ok(memberVO);
	}

	@GetMapping("{id}")
	@Operation(summary = "查詢單一會員For管理者")
	@SaCheckRole("super-admin")
	public R<Member> getMember(@PathVariable("id") Long memberId) {
		Member member = memberService.getMember(memberId);
		return R.ok(member);
	}

	@GetMapping
	@Operation(summary = "查詢全部會員")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<List<MemberVO>> getMemberList() {
		List<Member> memberList = memberService.getMemberList();
		List<MemberVO> memberVOList = memberConvert.entityListToVOList(memberList);
		return R.ok(memberVOList);
	}

	@GetMapping("pagination")
	@Operation(summary = "查詢全部會員(分頁)")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<IPage<Member>> getMemberPage(@RequestParam Integer page, @RequestParam Integer size) {
		Page<Member> pageable = new Page<Member>(page, size);
		IPage<Member> memberPage = memberService.getMemberPage(pageable);
		return R.ok(memberPage);
	}

	@GetMapping("count")
	@Operation(summary = "查詢全部會員總數")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Long> getMemberCount() {
		Long memberCount = memberService.getMemberCount();
		return R.ok(memberCount);
	}

	@GetMapping("count-by-event")
	@SaCheckRole("super-admin")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@Operation(summary = "查詢報名某活動 且 符合繳費狀態 的會員總數; isPaid 0=未付,1=已付,不帶為不限")
	public R<Integer> getMemberCountByEvent(@RequestParam Long eventId,
			@RequestParam(value = "isPaid", required = false) Integer isPaid) {
		Integer memberCount = memberOrderManager.getMemberCountByEvent(eventId, toStatusEnum(isPaid));
		return R.ok(memberCount);
	}

	@GetMapping("member-and-order")
	@SaCheckRole("super-admin")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@Operation(summary = "查詢報名某活動 且 符合繳費狀態 的會員列表(含此活動的訂單); isPaid 0=未付,1=已付,不帶為不限")
	public R<IPage<MemberOrderVO>> getMemberOrder(@RequestParam Integer page, @RequestParam Integer size,
			@RequestParam Long eventId, @RequestParam(value = "isPaid", required = false) Integer isPaid,
			@RequestParam(value = "queryText", required = false) String queryText) {
		Page<Member> pageable = new Page<Member>(page, size);
		IPage<MemberOrderVO> memberOrderVO = memberOrderManager.getMemberOrderVO(pageable, eventId,
				toStatusEnum(isPaid), queryText);

		return R.ok(memberOrderVO);
	}

	/**
	 * request param 的 0/1 轉成 CommonStatusEnum, null 維持 null (不限)
	 */
	private static CommonStatusEnum toStatusEnum(Integer value) {
		return value == null ? null : CommonStatusEnum.fromValue(value);
	}

	@PostMapping
	@Operation(summary = "新增單一會員，也就是註冊功能", description = "所選身分需審核、且身分證字號不在學會名單內、或與名單上的身分不同時，註冊後為待審核<br>"
			+ "審核狀態請看 GET /member/owner 的 reviewStatus，pending 時不可報名活動")
	public R<SaTokenInfo> saveMember(@RequestBody @Valid AddMemberDTO addMemberDTO) throws RegistrationInfoException {
		// 透過key 獲取redis中的驗證碼
		String redisCode = redissonClient.<String>getBucket(addMemberDTO.getVerificationKey()).get();
		String userVerificationCode = addMemberDTO.getVerificationCode();

		// 判斷驗證碼是否正確,如果不正確就直接返回前端,不做後續的業務處理
//		if (userVerificationCode == null || redisCode == null
//				|| !redisCode.equals(userVerificationCode.trim().toLowerCase())) {
//			return R.fail("Verification code is incorrect");
//		}

		// 驗證通過,刪除key 並往後執行添加操作
//		redissonClient.getBucket(addMemberDTO.getVerificationKey()).delete();

		SaTokenInfo tokenInfo = memberRegistrationManager.addMember(addMemberDTO);

		return R.ok(tokenInfo);
	}

	@PostMapping("admin")
	@Operation(summary = "新增單一會員For管理者")
	@SaCheckRole("super-admin")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	public R<Void> saveMemberForAdmin(@RequestBody @Valid AddMemberForAdminDTO addMemberForAdminDTO) {
		memberRegistrationManager.addMemberForAdmin(addMemberForAdminDTO);

		return R.ok();
	}

	@PostMapping("group")
	@Operation(summary = "團體報名，也就是團體註冊功能")
	public R<Void> groupRegistration(@RequestBody @Valid GroupRegistrationDTO groupRegistrationDTO)
			throws RegistrationInfoException {
		// 透過key 獲取redis中的驗證碼
		String redisCode = redissonClient.<String>getBucket(groupRegistrationDTO.getVerificationKey()).get();
		String userVerificationCode = groupRegistrationDTO.getVerificationCode();

		// 判斷驗證碼是否正確,如果不正確就直接返回前端,不做後續的業務處理
		if (userVerificationCode == null || redisCode == null
				|| !redisCode.equals(userVerificationCode.trim().toLowerCase())) {
			return R.fail("Verification code is incorrect");
		}

		// 驗證通過,刪除key 並往後執行添加操作
		redissonClient.getBucket(groupRegistrationDTO.getVerificationKey()).delete();
//		memberRegistrationManager.addGroupMember(groupRegistrationDTO);

		return R.ok();
	}

	/**
	 * 個人修改自身資料
	 * 
	 * @param putMemberDTO
	 * @return
	 */
	@PutMapping("owner")
	@Parameters({
			@Parameter(name = "Authorization-member", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckLogin(type = StpKit.MEMBER_TYPE)
	@Operation(summary = "修改會員資料For會員本人")
	public R<Member> updateMemberForOwner(@RequestBody @Valid PutMemberDTO putMemberDTO) {
		// 根據token 拿取本人的數據
		Member memberCache = memberService.getMemberInfo();
		if (memberCache.getMemberId().equals(putMemberDTO.getMemberId())) {
			memberService.updateMember(putMemberDTO);
			return R.ok();
		}

		return R.fail("The Token is not the user's own and cannot retrieve non-user's information.");

	}

	/**
	 * 管理者修改的必填項為 title、firstName、lastName、country、category<br>
	 * 其餘都可以不用填
	 * 
	 * @param putMemberForAdminDTO
	 * @return
	 */
	@PutMapping
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@Operation(summary = "修改會員資料For管理者")
	@SaCheckRole("super-admin")
	public R<Member> updateMember(@RequestBody @Valid PutMemberForAdminDTO putMemberForAdminDTO) {
		// 直接更新會員
		memberService.updateMemberForAdmin(putMemberForAdminDTO);
		return R.ok();

	}

	@DeleteMapping("{id}")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	@Operation(summary = "刪除會員")
	public R<Member> deleteMember(@PathVariable("id") Long memberId) {
		memberManager.deleteMember(memberId);
		return R.ok();
	}

	@DeleteMapping
	@Operation(summary = "批量刪除會員")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> batchDeleteMember(@RequestBody List<Long> ids) {
		memberManager.deleteMemberList(ids);
		return R.ok();

	}

	/** 以下與會員身分審核有關 */
	@GetMapping("review/pending")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	@Operation(summary = "查詢待審核身分的會員(分頁)", description = "queryText 可模糊查詢 姓名 / 身分證字號 / E-Mail / 電話")
	public R<IPage<MemberVO>> getPendingMemberPage(@RequestParam Integer page, @RequestParam Integer size,
			@RequestParam(required = false) String queryText) {
		return R.ok(memberReviewManager.getPendingMemberPage(new Page<Member>(page, size), queryText));
	}

	@PutMapping("review")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	@Operation(summary = "審核會員身分", description = "通過則維持原身分；不通過時 memberTypeId 必填，會員改為該身分<br>" + "審核完成後會員即可報名活動")
	public R<Void> reviewMember(@RequestBody @Valid ReviewMemberDTO reviewMemberDTO) {
		memberReviewManager.review(reviewMemberDTO);
		return R.ok();
	}

	/** 以下與會員登入有關 */
	@Operation(summary = "會員登入-使用 email 和 password")
	@PostMapping("login")
	public R<SaTokenInfo> login(@Valid @RequestBody MemberEmailLogin memberEmailLogin) {

		// 透過key 獲取redis中的驗證碼
		String redisCode = redissonClient.<String>getBucket(memberEmailLogin.getVerificationKey()).get();
		String userVerificationCode = memberEmailLogin.getVerificationCode();

		// 判斷驗證碼是否正確,如果不正確就直接返回前端,不做後續的業務處理
		if (userVerificationCode == null || redisCode == null
				|| !redisCode.equals(userVerificationCode.trim().toLowerCase())) {
			return R.fail("Verification code is incorrect");
		}

		// 驗證通過,刪除key 並往後執行添加操作
		redissonClient.getBucket(memberEmailLogin.getVerificationKey()).delete();
		SaTokenInfo tokenInfo = memberAuthManager.login(memberEmailLogin);
		return R.ok(tokenInfo);
	}

	@Operation(summary = "會員登入-使用 id_card 和 password")
	@PostMapping("login-idCard")
	public R<SaTokenInfo> login(@Valid @RequestBody MemberIdCardLogin memberIdCardLogin) {

		// 透過key 獲取redis中的驗證碼
//		String redisCode = redissonClient.<String>getBucket(memberIdCardLogin.getVerificationKey()).get();
//		String userVerificationCode = memberIdCardLogin.getVerificationCode();

		// 判斷驗證碼是否正確,如果不正確就直接返回前端,不做後續的業務處理
//		if (userVerificationCode == null || redisCode == null
//				|| !redisCode.equals(userVerificationCode.trim().toLowerCase())) {
//			return R.fail("Verification code is incorrect");
//		}

		// 驗證通過,刪除key 並往後執行添加操作
		redissonClient.getBucket(memberIdCardLogin.getVerificationKey()).delete();
		SaTokenInfo tokenInfo = memberAuthManager.login(memberIdCardLogin);
		return R.ok(tokenInfo);
	}

	@Operation(summary = "「外國」會員登入 - 使用 email 和 password，國籍綁定為「非」台灣", description = LEGACY_LOGIN_DESCRIPTION)
	@PostMapping("login-foreign")
	public R<SaTokenInfo> loginForForeign(@Valid @RequestBody MemberLoginDTO memberLoginDTO) {

		// 透過key 獲取redis中的驗證碼
		String redisCode = redissonClient.<String>getBucket(memberLoginDTO.getVerificationKey()).get();
		String userVerificationCode = memberLoginDTO.getVerificationCode();

		// 判斷驗證碼是否正確,如果不正確就直接返回前端,不做後續的業務處理
		if (userVerificationCode == null || redisCode == null
				|| !redisCode.equals(userVerificationCode.trim().toLowerCase())) {
			return R.fail("Verification code is incorrect");
		}

		// 驗證通過,刪除key 並往後執行添加操作
		redissonClient.getBucket(memberLoginDTO.getVerificationKey()).delete();
		SaTokenInfo tokenInfo = memberAuthManager.foreignLogin(memberLoginDTO);
		return R.ok(tokenInfo);
	}

	@Operation(summary = "「國內」會員登入 - 使用 id_card 和 password，國籍綁定為 台灣", description = LEGACY_LOGIN_DESCRIPTION)
	@PostMapping("login-local")
	public R<SaTokenInfo> loginForLocal(@Valid @RequestBody MemberLoginDTO memberLoginDTO) {

		// 透過key 獲取redis中的驗證碼
		String redisCode = redissonClient.<String>getBucket(memberLoginDTO.getVerificationKey()).get();
		String userVerificationCode = memberLoginDTO.getVerificationCode();

		// 判斷驗證碼是否正確,如果不正確就直接返回前端,不做後續的業務處理
		if (userVerificationCode == null || redisCode == null
				|| !redisCode.equals(userVerificationCode.trim().toLowerCase())) {
			return R.fail("Verification code is incorrect");
		}

		// 驗證通過,刪除key 並往後執行添加操作
		redissonClient.getBucket(memberLoginDTO.getVerificationKey()).delete();
		SaTokenInfo tokenInfo = memberAuthManager.localLogin(memberLoginDTO);
		return R.ok(tokenInfo);
	}

	@Operation(summary = "會員登出")
	@Parameters({
			@Parameter(name = "Authorization-member", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckLogin(type = StpKit.MEMBER_TYPE)
	@PostMapping("logout")
	public R<Void> logout() {
		memberAuthManager.logout();
		return R.ok();
	}

	@Operation(summary = "找回密碼")
	@PostMapping("forget-password")
	public R<Void> forgetPassword(@Validated @RequestBody ForgetPwdDTO forgetPwdDTO) throws MessagingException {
		memberAuthManager.forgetPassword(forgetPwdDTO.getEmail());
		return R.ok("A password retrieval email has been sent to your mailbox");
	}

	@Operation(summary = "往年報名者 - 以信件連結中的 token 取得往年資料，用來預先帶入註冊表單", description = "token 無效、過期或已使用時回傳失敗<br>"
			+ "前端需另外呼叫 GET /member-type/frontend 取得今年開放的會員身分讓使用者選擇")
	@GetMapping("legacy/activate/{token}")
	public R<LegacyMemberActivateVO> getLegacyActivateInfo(@PathVariable("token") String token) {
		return R.ok(legacyMemberManager.getActivateInfo(token));
	}

	@Operation(summary = "往年報名者 - 設定密碼並完成註冊，成功後直接登入", description = "身分證字號 與 E-Mail 沿用往年資料，不可修改<br>"
			+ "memberTypeId 必填，且需為前台開放的會員身分<br>" + "成功後連結作廢，回傳登入 token")
	@PostMapping("legacy/activate")
	public R<SaTokenInfo> activateLegacyMember(@Valid @RequestBody LegacyMemberActivateDTO legacyMemberActivateDTO) {
		return R.ok(legacyMemberManager.activate(legacyMemberActivateDTO));
	}

	@Operation(summary = "獲取緩存內的會員資訊")
	@SaCheckLogin(type = StpKit.MEMBER_TYPE)
	@Parameters({
			@Parameter(name = "Authorization-member", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER), })
	@GetMapping("getMemberInfo")
	public R<Member> getMemberInfo() {

		// 獲取token 對應會員資料
		Member memberInfo = memberAuthManager.getMemberInfo();

		// 返回會員資料
		return R.ok(memberInfo);

	}

	/**
	 * 產生參加證明，測試時不能使用 knife4j 或者 swagger
	 * 
	 * @param response
	 * @throws IOException
	 */
	@Operation(summary = "產生參加證明")
	@SaCheckLogin(type = StpKit.MEMBER_TYPE)
	@Parameters({
			@Parameter(name = "Authorization-member", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER), })
	@GetMapping("certificate")
	public void generateCertificate(HttpServletResponse response) throws IOException {

		// 1.獲取token 對應會員資料
		Member memberInfo = memberAuthManager.getMemberInfo();

		// 2.將會員ID 及 響應Servlet給Manager 由它創建參加證明
		memberManager.generateCertificate(response, memberInfo.getMemberId());

	}

	@Operation(summary = "產生 Invoice")
	@SaCheckLogin(type = StpKit.MEMBER_TYPE)
	@Parameters({
			@Parameter(name = "Authorization-member", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER), })
	@GetMapping("conference_invoice")
	public void generateConferenceInvoice(HttpServletResponse response) throws IOException {

		// 1.獲取token 對應會員資料
		Member memberInfo = memberAuthManager.getMemberInfo();

		// 2.將會員ID 及 響應Servlet給Manager 由它創建參加證明
		memberManager.generateConferenceInvoice(response, memberInfo.getMemberId());

	}

	/** 以下是跟Tag有關的Controller */

	@Operation(summary = "根據會員ID 查詢會員資料及他持有的標籤")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	@GetMapping("tag/{id}")
	public R<MemberTagVO> getMemberTagVOByMember(@PathVariable("id") Long memberId) {
		MemberTagVO memberTagVOByMember = memberTagManager.getMemberTagVOByMember(memberId);
		return R.ok(memberTagVOByMember);

	}

	@Operation(summary = "根據條件 查詢會員資料及他持有的標籤(分頁)")
	@SaCheckRole("super-admin")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@GetMapping("tag/pagination")
	public R<IPage<MemberTagVO>> getMemberTagVOsByQuery(@RequestParam Integer page, @RequestParam Integer size,
			@RequestParam(required = false) String queryText, @RequestParam(required = false) Long eventId,
			@RequestParam(required = false) Integer isPaid,
			@RequestParam(required = false) @Schema(description = "標籤ID列表(type=member)，持有任一標籤即符合") List<Long> tagIds) {

		Page<Member> pageInfo = new Page<>(page, size);
		IPage<MemberTagVO> memberList;

		// eventId 有帶時，才會依該活動的繳費狀態篩選並填入 status
		memberList = memberTagManager.getMemberTagVOByQuery(pageInfo, queryText, eventId, toStatusEnum(isPaid),
				tagIds);

		return R.ok(memberList);
	}

	@Operation(summary = "為會員新增/更新/刪除 複數標籤")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	@PutMapping("tag")
	public R<Void> assignTagToMember(@Validated @RequestBody AddTagToMemberDTO addTagToMemberDTO) {
		memberTagManager.assignTagToMember(addTagToMemberDTO.getTargetTagIdList(), addTagToMemberDTO.getMemberId());
		return R.ok();

	}

	@Operation(summary = "下載 報名某活動 的會員excel列表 (含該活動的付款狀態與費用)")
	@SaCheckRole("super-admin")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@GetMapping("/download-excel")
	public void downloadExcel(HttpServletResponse response, @RequestParam Long eventId) throws IOException {
		memberOrderManager.downloadExcel(response, eventId);
	}

}

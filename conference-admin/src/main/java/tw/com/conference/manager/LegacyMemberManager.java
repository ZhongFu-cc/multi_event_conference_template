package tw.com.conference.manager;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cn.dev33.satoken.stp.SaTokenInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tw.com.conference.constants.I18nMessageKey;
import tw.com.conference.convert.LegacyMemberConvert;
import tw.com.conference.enums.UsageContextEnum;
import tw.com.conference.exception.LegacyMemberActivateException;
import tw.com.conference.exception.LegacyMemberFoundException;
import tw.com.conference.exception.RegisteredAlreadyExistsException;
import tw.com.conference.helper.MessageHelper;
import tw.com.conference.pojo.DTO.EmailBodyContent;
import tw.com.conference.pojo.DTO.LegacyMemberActivateDTO;
import tw.com.conference.pojo.DTO.addEntityDTO.AddMemberDTO;
import tw.com.conference.pojo.VO.LegacyMemberActivateVO;
import tw.com.conference.pojo.entity.LegacyMember;
import tw.com.conference.pojo.entity.MemberType;
import tw.com.conference.service.AsyncService;
import tw.com.conference.service.LegacyMemberService;
import tw.com.conference.service.MemberService;
import tw.com.conference.service.MemberTypeService;
import tw.com.conference.service.NotificationService;
import tw.com.conference.utils.CountryUtil;

/**
 * 往年報名者 登入比對 / 設定密碼連結 / 轉為正式會員
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LegacyMemberManager {

	/** 設定密碼連結有效分鐘數 */
	public static final long ACTIVATE_EXPIRE_MINUTES = 30;

	/** 同一筆往年資料重寄連結的最短間隔(秒) */
	private static final long RESEND_INTERVAL_SECONDS = 60;

	/** token -> legacyMemberId */
	private static final String TOKEN_KEY_PREFIX = "legacyMember:activate:token:";

	/** legacyMemberId -> 目前有效的 token，用來讓舊連結失效 */
	private static final String CURRENT_TOKEN_KEY_PREFIX = "legacyMember:activate:current:";

	/** legacyMemberId 的重寄冷卻 */
	private static final String THROTTLE_KEY_PREFIX = "legacyMember:activate:throttle:";

	private static final String DAILY_EMAIL_QUOTA_KEY = "email:dailyQuota";

	@Value("${project.name}")
	private String PROJECT_NAME;

	@Value("${project.domain}")
	private String PROJECT_DOMAIN;

	/** 前端「設定密碼並完成註冊」頁面路徑，連結為 domain + path + ?token=xxx */
	@Value("${project.legacy-activate-path:/legacy-activate}")
	private String LEGACY_ACTIVATE_PATH;

	private final RedissonClient redissonClient;
	private final LegacyMemberService legacyMemberService;
	private final LegacyMemberConvert legacyMemberConvert;
	private final MemberService memberService;
	private final MemberTypeService memberTypeService;
	private final MemberRegistrationManager memberRegistrationManager;
	private final NotificationService notificationService;
	private final AsyncService asyncService;
	private final MessageHelper messageHelper;

	/**
	 * 國內會員登入時，member 表找不到此身分證字號，改比對往年報名者<br>
	 * 比對成功會寄出設定密碼連結，並拋出 {@link LegacyMemberFoundException}；比對失敗則直接返回
	 *
	 * @param idCard
	 */
	public void checkLegacyByIdCard(String idCard) {
		this.handleLegacy(legacyMemberService.findUnmigratedByIdCard(idCard));
	}

	/**
	 * 國外會員登入時，member 表找不到此E-Mail，改比對往年報名者<br>
	 * 比對成功會寄出設定密碼連結，並拋出 {@link LegacyMemberFoundException}；比對失敗則直接返回
	 *
	 * @param email
	 */
	public void checkLegacyByEmail(String email) {
		this.handleLegacy(legacyMemberService.findUnmigratedByEmail(email));
	}

	private void handleLegacy(LegacyMember legacyMember) {

		// 1.沒有往年資料，視同查無帳號
		if (legacyMember == null) {
			return;
		}

		// 2.往年資料沒有信箱，無法寄出設定密碼信件 (匯入時已要求必填，此處為防禦)
		if (StringUtils.isBlank(legacyMember.getEmail())) {
			throw new LegacyMemberActivateException(
					messageHelper.get(I18nMessageKey.Registration.Auth.LEGACY_EMAIL_MISSING));
		}

		// 3.往年的 E-Mail 或 身分證字號 今年已被註冊，開通時一定會重複，直接告知
		if (memberService.findMemberByEmail(legacyMember.getEmail()) != null) {
			throw new RegisteredAlreadyExistsException(
					messageHelper.get(I18nMessageKey.Registration.Auth.EMAIL_REGISTERED));
		}
		if (memberService.findMemberByIdCard(legacyMember.getIdCard()) != null) {
			throw new RegisteredAlreadyExistsException(
					messageHelper.get(I18nMessageKey.Registration.Auth.ID_CARD_REGISTERED));
		}

		String maskedEmail = maskEmail(legacyMember.getEmail());

		// 4.冷卻時間內不重寄，但仍告知前端已寄出
		RBucket<String> throttle = redissonClient.getBucket(THROTTLE_KEY_PREFIX + legacyMember.getLegacyMemberId());
		if (throttle.trySet("1", RESEND_INTERVAL_SECONDS, TimeUnit.SECONDS)) {
			this.sendActivationLink(legacyMember);
		}

		throw new LegacyMemberFoundException(messageHelper.get(I18nMessageKey.Registration.Auth.LEGACY_MEMBER_FOUND,
				new Object[] { maskedEmail, ACTIVATE_EXPIRE_MINUTES }), maskedEmail);
	}

	/**
	 * 產生一次性 token 並寄出設定密碼連結，舊的連結會一併失效
	 */
	private void sendActivationLink(LegacyMember legacyMember) {

		Long legacyMemberId = legacyMember.getLegacyMemberId();

		// 1.讓之前寄出的連結失效
		RBucket<String> currentTokenBucket = redissonClient.getBucket(CURRENT_TOKEN_KEY_PREFIX + legacyMemberId);
		String oldToken = currentTokenBucket.get();
		if (oldToken != null) {
			redissonClient.getBucket(TOKEN_KEY_PREFIX + oldToken).delete();
		}

		// 2.產生新 token
		String token = UUID.randomUUID().toString().replace("-", "");
		redissonClient.<String>getBucket(TOKEN_KEY_PREFIX + token)
				.set(legacyMemberId.toString(), ACTIVATE_EXPIRE_MINUTES, TimeUnit.MINUTES);
		currentTokenBucket.set(token, ACTIVATE_EXPIRE_MINUTES, TimeUnit.MINUTES);

		// 3.組裝連結並寄信
		String activateLink = PROJECT_DOMAIN + LEGACY_ACTIVATE_PATH + "?token=" + token;
		EmailBodyContent content = notificationService.generateLegacyActivationContent(displayName(legacyMember),
				activateLink, ACTIVATE_EXPIRE_MINUTES);
		asyncService.sendCommonEmail(legacyMember.getEmail(), PROJECT_NAME + " Set Your Password",
				content.getHtmlContent(), content.getPlainTextContent());

		// 4.扣除本日寄信額度
		redissonClient.getAtomicLong(DAILY_EMAIL_QUOTA_KEY).decrementAndGet();

		log.info("已寄送往年報名者設定密碼連結, legacyMemberId={}", legacyMemberId);
	}

	/**
	 * 以 token 取得往年資料，給前端預先帶入註冊表單
	 *
	 * @param token
	 * @return
	 */
	public LegacyMemberActivateVO getActivateInfo(String token) {
		LegacyMember legacyMember = this.getLegacyMemberByToken(token);
		return legacyMemberConvert.entityToActivateVO(legacyMember);
	}

	/**
	 * 往年報名者 設定密碼並完成註冊，成功後直接登入<br>
	 * 身分證字號 與 E-Mail 沿用往年資料，會員身分需為前台開放的身分
	 *
	 * @param activateDTO
	 * @return
	 */
	@Transactional
	public SaTokenInfo activate(LegacyMemberActivateDTO activateDTO) {

		// 1.驗證 token，取得往年資料
		LegacyMember legacyMember = this.getLegacyMemberByToken(activateDTO.getToken());

		// 2.會員身分需存在，且為前台開放報名的身分
		MemberType memberType = memberTypeService.get(activateDTO.getMemberTypeId());
		if (memberType == null || memberType.getUsageContext() != UsageContextEnum.FRONTEND) {
			throw new LegacyMemberActivateException(
					messageHelper.get(I18nMessageKey.Registration.Auth.LEGACY_MEMBER_TYPE_INVALID));
		}

		// 3.組裝成一般註冊資料，身分證字號 與 E-Mail 沿用往年資料
		AddMemberDTO addMemberDTO = legacyMemberConvert.activateDTOToAddMemberDTO(activateDTO);
		addMemberDTO.setIdCard(legacyMember.getIdCard());
		addMemberDTO.setEmail(legacyMember.getEmail());

		// 4.走一般註冊流程 (重複註冊檢查、連結並標記所有年份的往年資料、標籤分組、寄送註冊成功信、回傳登入token)
		SaTokenInfo tokenInfo = memberRegistrationManager.addMember(addMemberDTO);

		// 5.作廢連結
		redissonClient.getBucket(TOKEN_KEY_PREFIX + activateDTO.getToken()).delete();
		redissonClient.getBucket(CURRENT_TOKEN_KEY_PREFIX + legacyMember.getLegacyMemberId()).delete();

		return tokenInfo;
	}

	/**
	 * 以 token 取得「尚未轉換」的往年資料，token 無效、過期或資料已轉換時拋出異常
	 */
	private LegacyMember getLegacyMemberByToken(String token) {
		String legacyMemberId = StringUtils.isBlank(token) ? null
				: redissonClient.<String>getBucket(TOKEN_KEY_PREFIX + token).get();

		LegacyMember legacyMember = legacyMemberId == null ? null
				: legacyMemberService.getLegacyMember(Long.valueOf(legacyMemberId));

		if (legacyMember == null || legacyMember.getMigratedMemberId() != null) {
			throw new LegacyMemberActivateException(
					messageHelper.get(I18nMessageKey.Registration.Auth.LEGACY_TOKEN_INVALID));
		}
		return legacyMember;
	}

	/**
	 * 信件中的稱呼，本國人優先使用中文姓名
	 */
	private String displayName(LegacyMember legacyMember) {
		if (CountryUtil.isNational(legacyMember.getCountry()) && StringUtils.isNotBlank(legacyMember.getChineseName())) {
			return legacyMember.getChineseName();
		}
		String fullName = StringUtils.trimToEmpty(
				StringUtils.defaultString(legacyMember.getFirstName()) + " "
						+ StringUtils.defaultString(legacyMember.getLastName()));
		if (StringUtils.isNotBlank(fullName)) {
			return fullName;
		}
		return StringUtils.defaultIfBlank(legacyMember.getChineseName(), legacyMember.getEmail());
	}

	/**
	 * 信箱遮罩，例如 john@gmail.com -> j***@gmail.com
	 */
	static String maskEmail(String email) {
		int at = email.indexOf('@');
		if (at <= 0) {
			return "***";
		}
		return email.charAt(0) + "***" + email.substring(at);
	}

}

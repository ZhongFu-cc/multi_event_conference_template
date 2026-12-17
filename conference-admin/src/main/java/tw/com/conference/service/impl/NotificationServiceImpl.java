package tw.com.conference.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import lombok.RequiredArgsConstructor;
import tw.com.conference.service.SettingService;
import tw.com.conference.enums.MemberReviewStatusEnum;
import tw.com.conference.pojo.DTO.EmailBodyContent;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.pojo.entity.MemberType;
import tw.com.conference.pojo.entity.Paper;
import tw.com.conference.service.NotificationService;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

	private final SpringTemplateEngine templateEngine;

	@Value("${project.name}")
	private String PROJECT_NAME;

	@Value("${project.email.reply-to}")
	private String REPLY_TO;

	@Value("${project.banner-url}")
	private String BANNER_PHOTO_URL;

	@Value("${project.language}")
	private String LANGUAGE;

	private final SettingService settingService;

	/**
	 * 信件模板以 mode 決定文案：<br>
	 * prepaid = 投稿前需先付清主活動費用 ; postpaid = 可先投稿再付費
	 */
	private String resolveMode() {
		return Boolean.TRUE.equals(settingService.isPaymentRequiredForSubmission()) ? "prepaid" : "postpaid";
	}

	/**
	 * 固定通用的信件變量
	 */
	private static final String FIELD_BANNER_PHOTO_URL = "bannerPhotoUrl";
	private static final String FIELD_CONFERENCE_NAME = "conferenceName";
	private static final String FIELD_UPDATE_TIME = "updateTime";
	private static final String FIELD_CURRENT_YEAR = "currentYear";
	private static final String FIELD_REPLY_TO = "replyTo";
	private static final String FIELD_MODE = "mode";

	/**
	 * 註冊通知使用的信件變量
	 */
	private static final String FIELD_FIRST_NAME = "firstName";
	private static final String FIELD_LAST_NAME = "lastName";
	private static final String FIELD_COUNTRY = "country";
	private static final String FIELD_AFFILIATION = "affiliation";
	private static final String FIELD_JOB_TITLE = "jobTitle";
	private static final String FIELD_PHONE = "phone";
	private static final String FIELD_CATEGORY = "category";

	@Override
	public EmailBodyContent generateRegistrationSuccessContent(Member member, MemberType memberType) {
		Context context = new Context();

		// 1.設置通用變量
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);
		context.setVariable(FIELD_BANNER_PHOTO_URL, BANNER_PHOTO_URL);
		context.setVariable(FIELD_MODE, resolveMode());
		context.setVariable(FIELD_UPDATE_TIME,
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		context.setVariable(FIELD_CURRENT_YEAR, String.valueOf(LocalDate.now().getYear()));
		context.setVariable(FIELD_REPLY_TO, REPLY_TO);

		// 2.設置註冊信變量
		context.setVariable(FIELD_FIRST_NAME, member.getFirstName());
		context.setVariable(FIELD_LAST_NAME, member.getLastName());
		context.setVariable(FIELD_COUNTRY, member.getCountry());
		context.setVariable(FIELD_AFFILIATION, member.getAffiliation());
		context.setVariable(FIELD_JOB_TITLE, member.getJobTitle());
		context.setVariable(FIELD_PHONE, member.getPhone());
		
		// Category 要轉換成字串
		// 身分尚在審核時一併標示，避免誤以為已通過
		boolean isPending = MemberReviewStatusEnum.PENDING.equals(member.getReviewStatus());
		context.setVariable(FIELD_CATEGORY, memberType.getLabelZh() + (isPending ? " (待審核 / Pending review)" : ""));

		// 3. 根據 project.language 選擇模板路徑（無需 if-else 太多，簡單拼接）
		String languagePath = "";
		if ("zh_TW".equalsIgnoreCase(LANGUAGE)) {
			languagePath = "/zh_tw";
		}
		String htmlTemplatePath = "html" + languagePath + "/registration-success-notification.html";
		String textTemplatePath = "plain-text" + languagePath + "/registration-success-notification.txt";

		// 4.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);
		return new EmailBodyContent(htmlContent, plainTextContent);

	}

	@Override
	public EmailBodyContent generateGroupRegistrationSuccessContent(Member member, MemberType memberType) {
		Context context = new Context();
		// 1.設置通用變量
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);
		context.setVariable(FIELD_BANNER_PHOTO_URL, BANNER_PHOTO_URL);
		context.setVariable(FIELD_MODE, resolveMode());
		context.setVariable(FIELD_UPDATE_TIME,
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		context.setVariable(FIELD_CURRENT_YEAR, String.valueOf(LocalDate.now().getYear()));
		context.setVariable(FIELD_REPLY_TO, REPLY_TO);

		// 2.設置註冊信變量
		context.setVariable(FIELD_FIRST_NAME, member.getFirstName());
		context.setVariable(FIELD_LAST_NAME, member.getLastName());
		context.setVariable(FIELD_COUNTRY, member.getCountry());
		context.setVariable(FIELD_AFFILIATION, member.getAffiliation());
		context.setVariable(FIELD_JOB_TITLE, member.getJobTitle());
		context.setVariable(FIELD_PHONE, member.getPhone());
		// Category 要轉換成字串
		context.setVariable(FIELD_CATEGORY, memberType.getLabelZh());

		// 3. 根據 project.language 選擇模板路徑（無需 if-else 太多，簡單拼接）
		String languagePath = "";
		if ("zh_TW".equalsIgnoreCase(LANGUAGE)) {
			languagePath = "/zh_tw";
		}
		String htmlTemplatePath = "html" + languagePath + "/group-registration-success-notification.html";
		String textTemplatePath = "plain-text" + languagePath + "/group-registration-success-notification.txt";

		// 4.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);
		return new EmailBodyContent(htmlContent, plainTextContent);
	}

	@Override
	public EmailBodyContent generateRetrieveContent(String password) {
		// 1.設置通用變量
		Context context = new Context();
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);
		context.setVariable(FIELD_REPLY_TO, REPLY_TO);
		context.setVariable(FIELD_UPDATE_TIME,
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		context.setVariable(FIELD_CURRENT_YEAR, String.valueOf(LocalDate.now().getYear()));

		// 2.設置 忘記密碼 變量
		context.setVariable("password", password);

		// 3. 根據 project.language 選擇模板路徑（無需 if-else 太多，簡單拼接）
		String languagePath = "";
		if ("zh_TW".equalsIgnoreCase(LANGUAGE)) {
			languagePath = "/zh_tw";
		}
		String htmlTemplatePath = "html" + languagePath + "/retrieve-password.html";
		String textTemplatePath = "plain-text" + languagePath + "/retrieve-password.txt";

		// 4.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);

		return new EmailBodyContent(htmlContent, plainTextContent);

	}

	@Override
	public EmailBodyContent generateLegacyActivationContent(String name, String activateLink, long expireMinutes) {
		// 1.設置通用變量
		Context context = new Context();
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);
		context.setVariable(FIELD_REPLY_TO, REPLY_TO);
		context.setVariable(FIELD_UPDATE_TIME,
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		context.setVariable(FIELD_CURRENT_YEAR, String.valueOf(LocalDate.now().getYear()));

		// 2.設置 往年報名者設定密碼 變量
		context.setVariable("name", name);
		context.setVariable("activateLink", activateLink);
		context.setVariable("expireMinutes", expireMinutes);

		// 3.根據 project.language 選擇模板路徑
		String languagePath = "";
		if ("zh_TW".equalsIgnoreCase(LANGUAGE)) {
			languagePath = "/zh_tw";
		}
		String htmlTemplatePath = "html" + languagePath + "/legacy-member-activation.html";
		String textTemplatePath = "plain-text" + languagePath + "/legacy-member-activation.txt";

		// 4.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);

		return new EmailBodyContent(htmlContent, plainTextContent);
	}

	@Override
	public EmailBodyContent generateAbstractSuccessContent(Paper paper) {

		// 1.設置通用變量
		Context context = new Context();
		context.setVariable(FIELD_BANNER_PHOTO_URL, BANNER_PHOTO_URL);
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);
		context.setVariable(FIELD_REPLY_TO, REPLY_TO);
		context.setVariable(FIELD_UPDATE_TIME,
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		context.setVariable(FIELD_CURRENT_YEAR, String.valueOf(LocalDate.now().getYear()));

		// 2.設置 稿件 變量
		context.setVariable("paper", paper);

		// 3. 根據 project.language 選擇模板路徑（無需 if-else 太多，簡單拼接）
		String languagePath = "";
		if ("zh_TW".equalsIgnoreCase(LANGUAGE)) {
			languagePath = "/zh_tw";
		}
		String htmlTemplatePath = "html" + languagePath + "/abstract-success-notification.html";
		String textTemplatePath = "plain-text" + languagePath + "/abstract-success-notification.txt";

		// 4.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);
		return new EmailBodyContent(htmlContent, plainTextContent);
	}

	@Override
	public EmailBodyContent generateSpeakerUpdateContent(String speakerName, String adminDashboardUrl) {

		// 1.設置通用變量
		Context context = new Context();
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);
		context.setVariable(FIELD_UPDATE_TIME,
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		context.setVariable(FIELD_CURRENT_YEAR, String.valueOf(LocalDate.now().getYear()));

		// 2.設置講者更新資料變量
		context.setVariable("speakerName", speakerName);
		context.setVariable("updatedItems", "CV and Profile Photo");
		context.setVariable("adminDashboardUrl", adminDashboardUrl);

		// 3. 這是給管理者的信，所以預設信件就好
		String languagePath = "";

		String htmlTemplatePath = "html" + languagePath + "/speaker-update-notification.html";
		String textTemplatePath = "plain-text" + languagePath + "/speaker-update-notification.txt";

		// 4.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);

		return new EmailBodyContent(htmlContent, plainTextContent);
	}

	@Override
	public EmailBodyContent generateWalkInRegistrationContent(Long attendeesId, String bannerPhotoUrl) {
		Context context = new Context();
		// 1.設置通用變量
		context.setVariable(FIELD_BANNER_PHOTO_URL, bannerPhotoUrl);
		context.setVariable(FIELD_CONFERENCE_NAME, PROJECT_NAME);

		// 2. 這是給管理者的信，所以預設信件就好
		String languagePath = "";

		String htmlTemplatePath = "html" + languagePath + "/walk-in-registration-notification.html";
		String textTemplatePath = "plain-text" + languagePath + "/walk-in-registration-notification.txt";

		// 3.產生具有HTML 和 純文字的兩種信件內容 EmailBodyContent  並返回
		String htmlContent = templateEngine.process(htmlTemplatePath, context);
		String plainTextContent = templateEngine.process(textTemplatePath, context);
		return new EmailBodyContent(htmlContent, plainTextContent);
	}

}

package tw.com.conference.manager;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cn.dev33.satoken.stp.SaTokenInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tw.com.conference.enums.CommonStatusEnum;
import tw.com.conference.enums.MemberReviewStatusEnum;
import tw.com.conference.helper.TagAssignmentHelper;
import tw.com.conference.pojo.DTO.AddMemberForAdminDTO;
import tw.com.conference.pojo.DTO.EmailBodyContent;
import tw.com.conference.pojo.DTO.addEntityDTO.AddMemberDTO;
import tw.com.conference.pojo.entity.LegacyMember;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.pojo.entity.MemberType;
import tw.com.conference.service.AsyncService;
import tw.com.conference.service.LegacyMemberService;
import tw.com.conference.service.MemberService;
import tw.com.conference.service.MemberTagService;
import tw.com.conference.service.MemberTypeService;
import tw.com.conference.service.NotificationService;
import tw.com.conference.service.SocietyMemberService;
import tw.com.conference.service.TagService;

@Slf4j
@Component
@RequiredArgsConstructor
public class MemberRegistrationManager {

	@Value("${project.name}")
	private String PROJECT_NAME;

	private final TagAssignmentHelper tagAssignmentHelper;
	private final MemberService memberService;
	private final MemberTagService memberTagService;
	private final MemberTypeService memberTypeService;
	private final TagService tagService;
	private final NotificationService notificationService;
	private final AsyncService asyncService;
	private final RegistrationEventManager registrationEventManager;
	private final LegacyMemberService legacyMemberService;
	private final SocietyMemberService societyMemberService;

	/**
	 * 註冊功能,新增網站會員<br>
	 * 註冊本身不產生訂單，會員之後再自行選擇活動報名 (見 {@link RegistrationEventManager})<br>
	 * 選擇需審核的身分、但不在學會名單內或與名單上的身分不同時，仍可註冊與登入，但審核完成前不可報名活動
	 *
	 * @param addMemberDTO
	 * @return
	 */
	@Transactional
	public SaTokenInfo addMember(AddMemberDTO addMemberDTO) {

		// 拿到會員身分
		MemberType memberType = memberTypeService.get(addMemberDTO.getMemberTypeId());

		// 1.比對學會名單，並新增會員
		MemberReviewStatusEnum reviewStatus = this.resolveReviewStatus(memberType, addMemberDTO.getIdCard());
		Member member = memberService.addMember(addMemberDTO, reviewStatus);

		// 有往年報名資料的話，直接連結到此會員 (不打斷註冊，以這次填寫的資料為準)
		this.linkLegacyMember(member);

		// 2.獲取當下Member群體的Index,進行會員標籤分組
		tagAssignmentHelper.assignTag(member.getMemberId(), memberService::getMemberGroupIndex,
				tagService::getOrCreateMemberGroupTag, memberTagService::addMemberTag);

		// 3.獲取當下Member Category群體的Index,進行會員身份標籤分組
		// 待審核者身分尚未確定，等審核完成才分組 (見 MemberReviewManager)
		if (!MemberReviewStatusEnum.PENDING.equals(reviewStatus)) {
			tagAssignmentHelper.assignMemberCategoryTag(member.getMemberId(), memberType,
					memberService::getMemberCategoryGroupIndex, tagService::getOrCreateMemberCategoryGroupTag,
					memberTagService::addMemberTag);
		}

		// 4.創建註冊成功通知信件內容
		EmailBodyContent registrationSuccessContent = notificationService.generateRegistrationSuccessContent(member,
				memberType);

		// 5.異步寄送信件
		asyncService.sendCommonEmail(member.getEmail(), PROJECT_NAME + " Registration Successful",
				registrationSuccessContent.getHtmlContent(), registrationSuccessContent.getPlainTextContent());

		// 6.返回token , 讓用戶於註冊後登入
		return memberService.login(member);
	}

	/**
	 * 決定註冊後的審核狀態：所選身分不需審核、或學會名單上的身分與所選身分相同則直接通過，其餘待審核
	 */
	private MemberReviewStatusEnum resolveReviewStatus(MemberType memberType, String idCard) {
		if (!CommonStatusEnum.YES.equals(memberType.getRequireReview())
				|| societyMemberService.matchesMemberType(idCard, memberType.getCode())) {
			return MemberReviewStatusEnum.APPROVED;
		}
		return MemberReviewStatusEnum.PENDING;
	}

	/**
	 * 後台新增會員功能<br>
	 * 走與一般報名相同的流程，但訂單為「免費」且直接付款完成，並直接成為與會者
	 *
	 * @param addMemberForAdminDTO
	 */
	@Transactional
	public void addMemberForAdmin(AddMemberForAdminDTO addMemberForAdminDTO) {

		// 1.判斷Email是否被註冊，如果沒有新增會員
		Member member = memberService.addMemberForAdmin(addMemberForAdminDTO);

		// 有往年報名資料的話，直接連結到此會員
		this.linkLegacyMember(member);

		// 拿到會員身分
		MemberType memberType = memberTypeService.get(addMemberForAdminDTO.getMemberTypeId());

		// 2.獲取當下Member群體的Index,進行會員標籤分組
		tagAssignmentHelper.assignTag(member.getMemberId(), memberService::getMemberGroupIndex,
				tagService::getOrCreateMemberGroupTag, memberTagService::addMemberTag);

		// 3.獲取當下Member Category群體的Index,進行會員身份標籤分組
		tagAssignmentHelper.assignMemberCategoryTag(member.getMemberId(), memberType,
				memberService::getMemberCategoryGroupIndex, tagService::getOrCreateMemberCategoryGroupTag,
				memberTagService::addMemberTag);

		// 4.免費報名管理員指定的活動 (產生 0 元已付款訂單、報名紀錄，並成為與會者)
		registrationEventManager.freeRegistration(member, addMemberForAdminDTO.getEventIds());

	}

	/**
	 * 將往年資料連結到剛註冊的會員 (所有年份一次標記為已轉換)<br>
	 * 往年資料的 E-Mail 或 身分證字號 若已屬於「其他」正式會員，代表資料有衝突，該筆不連結
	 *
	 * @param member 已新增完成的會員
	 */
	private void linkLegacyMember(Member member) {

		List<Long> legacyMemberIds = new ArrayList<>();

		for (LegacyMember legacyMember : legacyMemberService.findUnmigratedForMember(member)) {
			if (this.belongsToOtherMember(memberService.findMemberByEmail(legacyMember.getEmail()), member)
					|| this.belongsToOtherMember(memberService.findMemberByIdCard(legacyMember.getIdCard()), member)) {
				log.warn("往年資料與其他正式會員衝突，略過連結, legacyMemberId={}, memberId={}",
						legacyMember.getLegacyMemberId(), member.getMemberId());
				continue;
			}
			legacyMemberIds.add(legacyMember.getLegacyMemberId());
		}

		int count = legacyMemberService.markMigrated(legacyMemberIds, member.getMemberId());
		if (count > 0) {
			log.info("新會員已連結往年報名資料, memberId={}, 筆數={}", member.getMemberId(), count);
		}
	}

	/**
	 * 查到的會員存在，且不是自己
	 */
	private boolean belongsToOtherMember(Member found, Member self) {
		return found != null && !found.getMemberId().equals(self.getMemberId());
	}

}

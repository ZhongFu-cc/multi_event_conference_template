package tw.com.conference.manager;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import tw.com.conference.convert.MemberConvert;
import tw.com.conference.enums.CommonStatusEnum;
import tw.com.conference.enums.MemberReviewStatusEnum;
import tw.com.conference.exception.MemberException;
import tw.com.conference.helper.TagAssignmentHelper;
import tw.com.conference.pojo.DTO.ReviewMemberDTO;
import tw.com.conference.pojo.VO.MemberVO;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.pojo.entity.MemberType;
import tw.com.conference.service.MemberService;
import tw.com.conference.service.MemberTagService;
import tw.com.conference.service.MemberTypeService;
import tw.com.conference.service.TagService;

/**
 * 後台審核會員身分<br>
 * 註冊時選了需審核的身分、但不在學會名單內的會員，需由後台決定最終身分後才能報名活動
 */
@Component
@RequiredArgsConstructor
public class MemberReviewManager {

	private final MemberService memberService;
	private final MemberConvert memberConvert;
	private final MemberTypeService memberTypeService;
	private final MemberTagService memberTagService;
	private final TagService tagService;
	private final TagAssignmentHelper tagAssignmentHelper;

	/**
	 * 查詢待審核的會員(分頁)
	 *
	 * @param page
	 * @param queryText 姓名 / 身分證字號 / E-Mail / 電話 模糊查詢
	 * @return
	 */
	public IPage<MemberVO> getPendingMemberPage(Page<Member> page, String queryText) {
		return memberService.getPendingReviewMemberPage(page, queryText).convert(memberConvert::entityToVO);
	}

	/**
	 * 審核會員身分<br>
	 * 通過：維持註冊時選擇的身分；不通過：改為管理員指定的身分。兩者審核後皆可報名活動
	 *
	 * @param reviewMemberDTO
	 */
	@Transactional
	public void review(ReviewMemberDTO reviewMemberDTO) {

		Member member = memberService.getMember(reviewMemberDTO.getMemberId());
		if (member == null) {
			throw new MemberException("查無此會員");
		}

		// 1.決定最終身分
		boolean approved = reviewMemberDTO.getApproved();
		MemberType memberType = approved ? memberTypeService.get(member.getMemberTypeId())
				: this.resolveRejectedMemberType(reviewMemberDTO.getMemberTypeId());

		// 2.只更新仍在待審核的會員，避免重複審核
		MemberReviewStatusEnum result = approved ? MemberReviewStatusEnum.APPROVED : MemberReviewStatusEnum.REJECTED;
		if (!memberService.completeReview(member.getMemberId(), result, memberType.getMemberTypeId())) {
			throw new MemberException("此會員不在待審核狀態，請重新整理後再試");
		}

		// 3.身分確定後，才進行會員身份標籤分組
		tagAssignmentHelper.assignMemberCategoryTag(member.getMemberId(), memberType,
				memberService::getMemberCategoryGroupIndex, tagService::getOrCreateMemberCategoryGroupTag,
				memberTagService::addMemberTag);
	}

	/**
	 * 審核不通過時必須指定新身分，且不可又是需審核的身分
	 */
	private MemberType resolveRejectedMemberType(Long memberTypeId) {
		MemberType memberType = memberTypeId == null ? null : memberTypeService.get(memberTypeId);
		if (memberType == null) {
			throw new MemberException("審核不通過時，需指定新的會員身分");
		}
		if (CommonStatusEnum.YES.equals(memberType.getRequireReview())) {
			throw new MemberException("審核不通過時，不可指定需審核的會員身分");
		}
		return memberType;
	}

}

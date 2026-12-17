package tw.com.conference.helper;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tw.com.conference.constants.I18nMessageKey;
import tw.com.conference.enums.MemberReviewStatusEnum;
import tw.com.conference.exception.MemberException;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.service.MemberService;

/**
 * 會員身分審核的共用檢查
 */
@Component
@RequiredArgsConstructor
public class MemberReviewHelper {

	private final MemberService memberService;
	private final MessageHelper messageHelper;

	/**
	 * 取得身分已確定的會員，仍在待審核則拋出異常<br>
	 * 一律從 DB 讀取：登入 session 內的會員資料是登入當下的快照，審核後的身分與狀態不會同步
	 *
	 * @param memberId
	 * @return DB 中最新的會員資料
	 */
	public Member requireReviewed(Long memberId) {
		Member member = memberService.getMember(memberId);
		if (MemberReviewStatusEnum.PENDING.equals(member.getReviewStatus())) {
			throw new MemberException(messageHelper.get(I18nMessageKey.Registration.PENDING_REVIEW));
		}
		return member;
	}

}

package tw.com.conference.manager;

import org.springframework.stereotype.Component;

import cn.dev33.satoken.stp.SaTokenInfo;
import lombok.RequiredArgsConstructor;
import tw.com.conference.pojo.DTO.EmailBodyContent;
import tw.com.conference.pojo.DTO.MemberEmailLogin;
import tw.com.conference.pojo.DTO.MemberIdCardLogin;
import tw.com.conference.pojo.DTO.MemberLoginDTO;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.service.AsyncService;
import tw.com.conference.service.MemberService;
import tw.com.conference.service.NotificationService;

@RequiredArgsConstructor
@Component
public class MemberAuthManager {

	private final MemberService memberService;
	private final NotificationService notificationService;
	private final AsyncService asyncService;
	private final LegacyMemberManager legacyMemberManager;

	/**
	 * 會員登入 - Email & Password
	 * 
	 * @param memberEmailLogin
	 * @return
	 */
	public SaTokenInfo login(MemberEmailLogin memberEmailLogin) {
		return memberService.login(memberEmailLogin);
	}
	
	/**
	 * 會員登入 - IdCard & Password
	 * 
	 * @param memberIdCardLogin
	 * @return
	 */
	public SaTokenInfo login(MemberIdCardLogin memberIdCardLogin) {
		return memberService.login(memberIdCardLogin);
	}
	
	/**
	 * 「外國人」登入 - Email & Password 綁定國籍「非」台灣 <br>
	 * 1.先看 member 表是否有此 Email，有就驗證密碼<br>
	 * 2.member 表沒有，改比對往年報名者，比對成功就寄送設定密碼連結 (拋出 LegacyMemberFoundException)
	 *
	 * @param memberLoginDTO
	 * @return
	 */
	public SaTokenInfo foreignLogin(MemberLoginDTO memberLoginDTO) {
		if (memberService.findMemberByEmail(memberLoginDTO.getAccount()) == null) {
			legacyMemberManager.checkLegacyByEmail(memberLoginDTO.getAccount());
		}
		return memberService.foreignLogin(memberLoginDTO);
	}

	/**
	 * 「本國人」登入 - IdCard & Password 綁定國籍 台灣 <br>
	 * 1.先看 member 表是否有此身分證字號，有就驗證密碼<br>
	 * 2.member 表沒有，改比對往年報名者，比對成功就寄送設定密碼連結 (拋出 LegacyMemberFoundException)
	 *
	 * @param memberLoginDTO
	 * @return
	 */
	public SaTokenInfo localLogin(MemberLoginDTO memberLoginDTO) {
		if (memberService.findMemberByIdCard(memberLoginDTO.getAccount()) == null) {
			legacyMemberManager.checkLegacyByIdCard(memberLoginDTO.getAccount());
		}
		return memberService.localLogin(memberLoginDTO);
	}
	
	

	/**
	 * 會員登出
	 * 
	 */
	public void logout() {
		memberService.logout();
	};

	/**
	 * 忘記密碼
	 * 
	 * @param email
	 */
	public void forgetPassword(String email) {

		// 1.先透過email查找是否為註冊過的會員
		Member member = memberService.getMemberByEmail(email);

		// 2.產生找回密碼的信件內容
		EmailBodyContent retrieveContent = notificationService.generateRetrieveContent(member.getPassword());

		// 3.將密碼寄送到信箱
		asyncService.sendCommonEmail(email, "Retrieve password", retrieveContent.getHtmlContent(),
				retrieveContent.getPlainTextContent());

	}
	
	public Member getMemberInfo() {
		return memberService.getMemberInfo();
	};
	
}

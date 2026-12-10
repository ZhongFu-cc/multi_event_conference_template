package tw.com.conference.exception;

import lombok.Getter;

/**
 * 登入時在 member 表找不到帳號，但比對到往年報名者資料，已寄出設定密碼連結<br>
 * 由全局異常處理轉成 code=409、data=LegacyMemberFoundVO 回傳給前端
 */
@Getter
public class LegacyMemberFoundException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	/** 遮罩後的信箱，例如 j***@gmail.com */
	private final String maskedEmail;

	public LegacyMemberFoundException(String message, String maskedEmail) {
		super(message);
		this.maskedEmail = maskedEmail;
	}
}

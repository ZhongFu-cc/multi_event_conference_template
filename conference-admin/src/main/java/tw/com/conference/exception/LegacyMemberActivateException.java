package tw.com.conference.exception;

/**
 * 往年報名者 設定密碼並註冊 相關的異常 (連結失效、身分不開放等)
 */
public class LegacyMemberActivateException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public LegacyMemberActivateException(String message) {
		super(message);
	}
}

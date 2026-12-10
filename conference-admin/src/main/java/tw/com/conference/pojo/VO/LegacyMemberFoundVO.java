package tw.com.conference.pojo.VO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登入時比對到往年報名者資料，已寄出設定密碼連結時回傳的內容
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LegacyMemberFoundVO {

	public static final String STATUS = "LEGACY_MEMBER_FOUND";

	@Schema(description = "固定為 LEGACY_MEMBER_FOUND，前端用來判斷要顯示「已寄送設定連結」")
	private String status = STATUS;

	@Schema(description = "遮罩後的信箱，例如 j***@gmail.com")
	private String maskedEmail;

	public LegacyMemberFoundVO(String maskedEmail) {
		this.maskedEmail = maskedEmail;
	}

}

package tw.com.conference.pojo.DTO.putEntityDTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PutSocietyMemberDTO {

	@NotNull
	@Schema(description = "主鍵ID")
	private Long societyMemberId;

	@NotBlank
	@Schema(description = "身分證字號 / 護照號碼，不可與名單內其他資料重複")
	private String idCard;

	@Schema(description = "姓名；不帶則維持原值，空字串為清空")
	private String name;

	@Schema(description = "學會會員編號；不帶則維持原值，空字串為清空")
	private String organizationNumber;

	@NotBlank
	@Schema(description = "會員身分代號，需為 member_type 已設定的 code")
	private String memberTypeCode;

	@Schema(description = "備註；不帶則維持原值，空字串為清空")
	private String remark;

}

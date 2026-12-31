package tw.com.conference.pojo.DTO.addEntityDTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddSocietyMemberDTO {

	@NotBlank
	@Schema(description = "身分證字號 / 護照號碼，不可與名單內其他資料重複")
	private String idCard;

	@Schema(description = "姓名")
	private String name;

	@Schema(description = "學會會員編號")
	private String organizationNumber;

	@NotBlank
	@Schema(description = "會員身分代號，需為 member_type 已設定的 code")
	private String memberTypeCode;

	@Schema(description = "備註")
	private String remark;

}

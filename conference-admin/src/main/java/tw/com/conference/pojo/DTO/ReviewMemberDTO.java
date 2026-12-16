package tw.com.conference.pojo.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewMemberDTO {

	@NotNull
	@Schema(description = "會員ID")
	private Long memberId;

	@NotNull
	@Schema(description = "是否通過審核")
	private Boolean approved;

	@Schema(description = "不通過時必填，改為此會員身分；通過時忽略")
	private Long memberTypeId;

}

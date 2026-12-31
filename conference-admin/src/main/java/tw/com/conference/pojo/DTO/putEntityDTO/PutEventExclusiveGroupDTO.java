package tw.com.conference.pojo.DTO.putEntityDTO;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PutEventExclusiveGroupDTO {

	@NotNull
	@Schema(description = "主鍵ID")
	private Long eventExclusiveGroupId;

	@NotBlank
	@Size(max = 255)
	@Schema(description = "群組名稱")
	private String name;

	@NotEmpty(message = "活動事件 ID 列表不能為空")
	@Schema(description = "互斥的活動事件IDs, 至少兩個; 會整批取代原本的設定")
	private List<@NotNull Long> eventIds;

}

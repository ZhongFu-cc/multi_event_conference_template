package tw.com.conference.pojo.VO;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EventExclusiveGroupVO {

	@Schema(description = "主鍵ID")
	private Long eventExclusiveGroupId;

	@Schema(description = "群組名稱")
	private String name;

	@Schema(description = "互斥的活動事件IDs")
	private List<Long> eventIds;

}

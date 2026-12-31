package tw.com.conference.pojo.entity;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 活動互斥群組 - 包含的活動<br>
 * 一個活動可同時屬於多個群組
 * </p>
 */
@Getter
@Setter
@TableName("event_exclusive_group_item")
@Schema(name = "EventExclusiveGroupItem", description = "活動互斥群組-包含的活動表")
public class EventExclusiveGroupItem implements Serializable {

	private static final long serialVersionUID = 1L;

	@Schema(description = "主鍵ID")
	@TableId("event_exclusive_group_item_id")
	private Long eventExclusiveGroupItemId;

	@Schema(description = "互斥群組ID")
	@TableField("event_exclusive_group_id")
	private Long eventExclusiveGroupId;

	@Schema(description = "活動事件ID")
	@TableField("event_id")
	private Long eventId;
}

package tw.com.conference.mapper;

import java.util.Collection;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import tw.com.conference.pojo.entity.EventExclusiveGroupItem;

/**
 * <p>
 * 活動互斥群組-包含的活動 Mapper 接口
 * </p>
 */
public interface EventExclusiveGroupItemMapper extends BaseMapper<EventExclusiveGroupItem> {

	/**
	 * 查詢多個群組包含的活動
	 *
	 * @param groupIds
	 * @return
	 */
	default List<EventExclusiveGroupItem> selectByGroupIds(Collection<Long> groupIds) {
		if (groupIds == null || groupIds.isEmpty()) {
			return List.of();
		}
		LambdaQueryWrapper<EventExclusiveGroupItem> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(EventExclusiveGroupItem::getEventExclusiveGroupId, groupIds);
		return this.selectList(queryWrapper);
	}

	/**
	 * 查詢某活動所屬的群組紀錄
	 *
	 * @param eventId
	 * @return
	 */
	default List<EventExclusiveGroupItem> selectByEventId(Long eventId) {
		LambdaQueryWrapper<EventExclusiveGroupItem> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(EventExclusiveGroupItem::getEventId, eventId);
		return this.selectList(queryWrapper);
	}

	/**
	 * 移除某群組包含的全部活動
	 *
	 * @param groupId
	 */
	default void deleteByGroupId(Long groupId) {
		LambdaQueryWrapper<EventExclusiveGroupItem> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(EventExclusiveGroupItem::getEventExclusiveGroupId, groupId);
		this.delete(queryWrapper);
	}

	/**
	 * 將某活動移出所有群組 (刪除 event 時連帶清理)
	 *
	 * @param eventId
	 */
	default void deleteByEventId(Long eventId) {
		LambdaQueryWrapper<EventExclusiveGroupItem> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(EventExclusiveGroupItem::getEventId, eventId);
		this.delete(queryWrapper);
	}

}

package tw.com.conference.service.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.RequiredArgsConstructor;
import tw.com.conference.exception.EventException;
import tw.com.conference.mapper.EventExclusiveGroupItemMapper;
import tw.com.conference.mapper.EventExclusiveGroupMapper;
import tw.com.conference.mapper.EventMapper;
import tw.com.conference.pojo.DTO.addEntityDTO.AddEventExclusiveGroupDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutEventExclusiveGroupDTO;
import tw.com.conference.pojo.VO.EventExclusiveGroupVO;
import tw.com.conference.pojo.entity.EventExclusiveGroup;
import tw.com.conference.pojo.entity.EventExclusiveGroupItem;
import tw.com.conference.service.EventExclusiveGroupService;

@Service
@RequiredArgsConstructor
public class EventExclusiveGroupServiceImpl extends ServiceImpl<EventExclusiveGroupMapper, EventExclusiveGroup>
		implements EventExclusiveGroupService {

	private final EventExclusiveGroupItemMapper itemMapper;
	private final EventMapper eventMapper;

	@Override
	public EventExclusiveGroupVO getVO(Long eventExclusiveGroupId) {
		EventExclusiveGroup group = this.requireGroup(eventExclusiveGroupId);
		return this.toVO(group, itemMapper.selectByGroupIds(List.of(eventExclusiveGroupId)));
	}

	@Override
	public List<EventExclusiveGroupVO> listVO() {
		List<EventExclusiveGroup> groups = baseMapper.selectList(null);
		Map<Long, List<EventExclusiveGroupItem>> itemsByGroupId = itemMapper
				.selectByGroupIds(groups.stream().map(EventExclusiveGroup::getEventExclusiveGroupId).toList())
				.stream()
				.collect(Collectors.groupingBy(EventExclusiveGroupItem::getEventExclusiveGroupId));

		return groups.stream()
				.map(group -> this.toVO(group,
						itemsByGroupId.getOrDefault(group.getEventExclusiveGroupId(), Collections.emptyList())))
				.toList();
	}

	@Override
	@Transactional
	public void create(AddEventExclusiveGroupDTO addDTO) {
		Set<Long> eventIds = this.validateEventIds(addDTO.getEventIds());

		EventExclusiveGroup group = new EventExclusiveGroup();
		group.setName(addDTO.getName());
		baseMapper.insert(group);

		this.insertItems(group.getEventExclusiveGroupId(), eventIds);
	}

	@Override
	@Transactional
	public void update(PutEventExclusiveGroupDTO putDTO) {
		EventExclusiveGroup group = this.requireGroup(putDTO.getEventExclusiveGroupId());
		Set<Long> eventIds = this.validateEventIds(putDTO.getEventIds());

		group.setName(putDTO.getName());
		baseMapper.updateById(group);

		itemMapper.deleteByGroupId(group.getEventExclusiveGroupId());
		this.insertItems(group.getEventExclusiveGroupId(), eventIds);
	}

	@Override
	@Transactional
	public void remove(Long eventExclusiveGroupId) {
		itemMapper.deleteByGroupId(eventExclusiveGroupId);
		baseMapper.deleteById(eventExclusiveGroupId);
	}

	@Override
	public void removeByEventId(Long eventId) {
		itemMapper.deleteByEventId(eventId);
	}

	@Override
	public Set<Long> findExclusiveEventIds(Long eventId) {
		List<Long> groupIds = itemMapper.selectByEventId(eventId)
				.stream()
				.map(EventExclusiveGroupItem::getEventExclusiveGroupId)
				.toList();
		return itemMapper.selectByGroupIds(groupIds)
				.stream()
				.map(EventExclusiveGroupItem::getEventId)
				.filter(id -> !id.equals(eventId))
				.collect(Collectors.toSet());
	}

	@Override
	public Map<Long, Set<Long>> getExclusiveEventIdMap() {
		Map<Long, Set<Long>> eventIdsByGroupId = itemMapper.selectList(null)
				.stream()
				.collect(Collectors.groupingBy(EventExclusiveGroupItem::getEventExclusiveGroupId,
						Collectors.mapping(EventExclusiveGroupItem::getEventId, Collectors.toSet())));

		Map<Long, Set<Long>> exclusiveMap = new HashMap<>();
		for (Set<Long> eventIds : eventIdsByGroupId.values()) {
			for (Long eventId : eventIds) {
				exclusiveMap.computeIfAbsent(eventId, key -> new HashSet<>()).addAll(eventIds);
			}
		}
		// 同群組的活動整批加入時會包含自己，最後再移除
		exclusiveMap.forEach((eventId, exclusiveEventIds) -> exclusiveEventIds.remove(eventId));
		return exclusiveMap;
	}

	private EventExclusiveGroup requireGroup(Long eventExclusiveGroupId) {
		EventExclusiveGroup group = baseMapper.selectById(eventExclusiveGroupId);
		if (group == null) {
			throw new EventException("互斥群組不存在");
		}
		return group;
	}

	/**
	 * 校驗並去除重複的活動ID：至少兩個不同的活動，且都必須存在
	 */
	private Set<Long> validateEventIds(Collection<Long> eventIds) {
		Set<Long> distinctEventIds = new HashSet<>(eventIds);
		if (distinctEventIds.size() < 2) {
			throw new EventException("互斥群組至少需要兩個不同的活動");
		}
		if (eventMapper.selectBatchIds(distinctEventIds).size() != distinctEventIds.size()) {
			throw new EventException("互斥群組包含不存在的活動");
		}
		return distinctEventIds;
	}

	private void insertItems(Long eventExclusiveGroupId, Set<Long> eventIds) {
		for (Long eventId : eventIds) {
			EventExclusiveGroupItem item = new EventExclusiveGroupItem();
			item.setEventExclusiveGroupId(eventExclusiveGroupId);
			item.setEventId(eventId);
			itemMapper.insert(item);
		}
	}

	private EventExclusiveGroupVO toVO(EventExclusiveGroup group, List<EventExclusiveGroupItem> items) {
		EventExclusiveGroupVO vo = new EventExclusiveGroupVO();
		vo.setEventExclusiveGroupId(group.getEventExclusiveGroupId());
		vo.setName(group.getName());
		vo.setEventIds(items.stream().map(EventExclusiveGroupItem::getEventId).toList());
		return vo;
	}

}

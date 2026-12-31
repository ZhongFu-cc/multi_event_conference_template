package tw.com.conference.service;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.baomidou.mybatisplus.extension.service.IService;

import tw.com.conference.pojo.DTO.addEntityDTO.AddEventExclusiveGroupDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutEventExclusiveGroupDTO;
import tw.com.conference.pojo.VO.EventExclusiveGroupVO;
import tw.com.conference.pojo.entity.EventExclusiveGroup;

/**
 * 活動互斥群組<br>
 * 同一群組內的活動，每位會員只能報名其中一個; 一個活動可同時屬於多個群組
 */
public interface EventExclusiveGroupService extends IService<EventExclusiveGroup> {

	EventExclusiveGroupVO getVO(Long eventExclusiveGroupId);

	List<EventExclusiveGroupVO> listVO();

	void create(AddEventExclusiveGroupDTO addDTO);

	/**
	 * 更新群組，包含的活動會整批取代
	 *
	 * @param putDTO
	 */
	void update(PutEventExclusiveGroupDTO putDTO);

	void remove(Long eventExclusiveGroupId);

	/**
	 * 將某活動移出所有群組 (刪除 event 時連帶清理)
	 *
	 * @param eventId
	 */
	void removeByEventId(Long eventId);

	/**
	 * 查詢與某活動互斥的所有活動 (不含自己)
	 *
	 * @param eventId
	 * @return 沒有互斥活動則為空集合
	 */
	Set<Long> findExclusiveEventIds(Long eventId);

	/**
	 * 一次查出所有活動的互斥對照
	 *
	 * @return eventId -> 與其互斥的活動IDs (不含自己); 沒有互斥設定的活動不會出現在 key 中
	 */
	Map<Long, Set<Long>> getExclusiveEventIdMap();

}

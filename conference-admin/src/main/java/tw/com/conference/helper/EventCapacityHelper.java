package tw.com.conference.helper;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tw.com.conference.constants.I18nMessageKey;
import tw.com.conference.exception.EventException;
import tw.com.conference.pojo.entity.Event;
import tw.com.conference.service.AttendeeEventService;
import tw.com.conference.service.EventService;

/**
 * 活動名額檢查 (個人報名與團體報名共用)<br>
 * 未付款的報名也佔名額，與活動列表的當前報名人數算法一致
 */
@Component
@RequiredArgsConstructor
public class EventCapacityHelper {

	private final EventService eventService;
	private final AttendeeEventService attendeeEventService;
	private final RegistrationLockHelper registrationLockHelper;
	private final MessageHelper messageHelper;

	/**
	 * 取得檢查名額前需持有的活動鎖，已依 eventId 排序<br>
	 * 不限人數的活動不需排隊，不會包含在內
	 *
	 * @param eventIds
	 * @return
	 */
	public List<String> getLockKeys(Collection<Long> eventIds) {
		return eventIds.stream()
				.distinct()
				.sorted()
				.map(eventService::get)
				.filter(Objects::nonNull)
				.filter(this::isLimited)
				.map(event -> registrationLockHelper.eventLockKey(event.getEventId()))
				.toList();
	}

	/**
	 * 校驗活動剩餘名額足夠
	 *
	 * @param eventId
	 * @param requiredCount 這次需要的名額
	 */
	public void requireCapacity(Long eventId, int requiredCount) {

		Event event = eventService.get(eventId);
		if (event == null || !this.isLimited(event)) {
			return;
		}

		// 後台報名不受名額限制，已報名人數可能超過上限，剩餘名額最少為 0
		long remaining = Math.max(0, event.getCapacity() - attendeeEventService.countByEventId(eventId));
		if (remaining == 0) {
			throw new EventException(
					messageHelper.get(I18nMessageKey.Registration.EVENT_FULL, (Object) event.getTitle()));
		}
		if (remaining < requiredCount) {
			throw new EventException(messageHelper.get(I18nMessageKey.Registration.EVENT_CAPACITY_INSUFFICIENT,
					(Object) event.getTitle(), remaining, requiredCount));
		}
	}

	/** 人數限制為 0 代表不限人數 */
	private boolean isLimited(Event event) {
		return event.getCapacity() != null && event.getCapacity() != 0;
	}

}

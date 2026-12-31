package tw.com.conference.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.RequiredArgsConstructor;

/**
 * 報名相關的分散鎖 (個人報名與團體報名共用)<br>
 * <br>
 * 會員鎖以「會員」為單位而非「會員+活動」，因為互斥活動的檢查橫跨多個活動，
 * 同一會員同時報名兩個互斥活動時必須排隊。<br>
 * <br>
 * 活動鎖用於名額檢查，讓不同會員搶同一場活動時排隊，避免超賣。<br>
 * <br>
 * 取鎖順序固定為「團體 → 活動 → 會員」，同類有多個時依 ID 由小到大，避免死鎖;
 * 活動鎖最容易排隊，排在會員鎖之前可避免會員鎖在等待期間過期
 */
@Component
@RequiredArgsConstructor
public class RegistrationLockHelper {

	private static final String GROUP_LOCK_PREFIX = "registration-group:group:";
	private static final String EVENT_LOCK_PREFIX = "registration:event:";
	private static final String MEMBER_LOCK_PREFIX = "registration:member:";
	private static final long LOCK_LEASE_SECONDS = 30;

	private final RedissonClient redissonClient;
	private final TransactionTemplate transactionTemplate;

	public String groupLockKey(Long registrationGroupId) {
		return GROUP_LOCK_PREFIX + registrationGroupId;
	}

	public String eventLockKey(Long eventId) {
		return EVENT_LOCK_PREFIX + eventId;
	}

	public String memberLockKey(Long memberId) {
		return MEMBER_LOCK_PREFIX + memberId;
	}

	/**
	 * 依序取得分散鎖後執行，完成後釋放鎖; 不開啟交易
	 *
	 * @param lockKeys 依固定順序 (團體 → 活動 → 會員) 傳入，避免死鎖
	 * @param action
	 * @return
	 */
	public <T> T withLocks(List<String> lockKeys, Supplier<T> action) {
		List<RLock> acquired = new ArrayList<>();
		try {
			for (String lockKey : lockKeys) {
				RLock lock = redissonClient.getLock(lockKey);
				lock.lock(LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
				acquired.add(lock);
			}
			return action.get();
		} finally {
			for (int i = acquired.size() - 1; i >= 0; i--) {
				RLock lock = acquired.get(i);
				if (lock.isHeldByCurrentThread()) {
					lock.unlock();
				}
			}
		}
	}

	/**
	 * 依序取得分散鎖後，在交易內執行; 交易提交後才釋放鎖
	 *
	 * @param lockKeys 依固定順序 (團體 → 活動 → 會員) 傳入，避免死鎖
	 * @param action
	 * @return
	 */
	public <T> T withLocksInTransaction(List<String> lockKeys, Supplier<T> action) {
		return this.withLocks(lockKeys, () -> transactionTemplate.execute(status -> action.get()));
	}

}

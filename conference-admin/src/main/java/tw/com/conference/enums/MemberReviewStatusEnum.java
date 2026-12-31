package tw.com.conference.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 會員身分審核狀態Enum<br>
 * 只有 pending 不可報名活動；rejected 代表已由後台改為其他身分，可用新身分的價格報名
 */
@Getter
@AllArgsConstructor
public enum MemberReviewStatusEnum {

	/** 審核通過，或所選身分不需審核 */
	APPROVED("approved", "通過"),

	/** 不在學會名單內，或與名單上的身分不同，待後台審核 */
	PENDING("pending", "待審核"),

	/** 審核不通過，已改為後台指定的身分 */
	REJECTED("rejected", "不通過");

	/** DB table 中的代號 */
	@EnumValue
	@JsonValue // JSON 輸出用
	private final String value;

	/** 說明 */
	private final String label;

	/**
	 * 從value獲取 Enum
	 *
	 * @param value
	 * @return
	 */
	@JsonCreator // JSON 輸入用
	public static MemberReviewStatusEnum fromValue(String value) {
		for (MemberReviewStatusEnum object : values()) {
			if (object.value.equals(value))
				return object;
		}
		throw new IllegalArgumentException("無效的會員審核狀態: " + value);
	}

}

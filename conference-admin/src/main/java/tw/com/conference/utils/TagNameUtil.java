package tw.com.conference.utils;

import java.util.Collection;
import java.util.Objects;
import java.util.stream.Collectors;

import tw.com.conference.pojo.entity.Tag;

/**
 * 標籤名稱的工具類，主要用於匯出Excel時，將持有的標籤轉成單一欄位
 */
public final class TagNameUtil {

	private static final String DELIMITER = ",";

	private TagNameUtil() {
	}

	/**
	 * 將標籤列表 轉成以逗號分隔的標籤名稱字串
	 *
	 * @param tags 標籤列表, 可為 null
	 * @return 例如 "VIP,講者"; 沒有標籤時回傳空字串
	 */
	public static String joinNames(Collection<Tag> tags) {
		if (tags == null || tags.isEmpty()) {
			return "";
		}
		return tags.stream().map(Tag::getName).filter(Objects::nonNull).collect(Collectors.joining(DELIMITER));
	}

}

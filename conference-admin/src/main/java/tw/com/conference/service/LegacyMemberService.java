package tw.com.conference.service;

import java.io.IOException;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import jakarta.servlet.http.HttpServletResponse;
import tw.com.conference.pojo.VO.ImportResultVO;
import tw.com.conference.pojo.entity.LegacyMember;
import tw.com.conference.pojo.entity.Member;

/**
 * <p>
 * 往年報名者 服务类
 * </p>
 */
public interface LegacyMemberService extends IService<LegacyMember> {

	/**
	 * 根據ID，獲取往年報名者
	 *
	 * @param id
	 * @return
	 */
	LegacyMember getLegacyMember(Long id);

	/**
	 * 根據查詢條件，獲取往年報名者(分頁)
	 *
	 * @param page       分頁資訊
	 * @param queryText  姓名 / 身分證字號 / E-Mail 模糊查詢
	 * @param sourceYear 資料來源年份
	 * @param migrated   是否已轉為正式會員，null 為不限
	 * @return
	 */
	IPage<LegacyMember> getLegacyMemberPage(Page<LegacyMember> page, String queryText, Integer sourceYear,
			Boolean migrated);

	/**
	 * 以身分證字號，查找「尚未轉為正式會員」的往年報名者，有多筆時取年份最新的一筆
	 *
	 * @param idCard
	 * @return 找不到時返回 null
	 */
	LegacyMember findUnmigratedByIdCard(String idCard);

	/**
	 * 以E-Mail，查找「尚未轉為正式會員」的「外國籍」往年報名者，有多筆時取年份最新的一筆<br>
	 * 本國籍的主帳號為身分證字號，不以E-Mail比對
	 *
	 * @param email
	 * @return 找不到時返回 null
	 */
	LegacyMember findUnmigratedByEmail(String email);

	/**
	 * 查找可能屬於此會員、且「尚未轉換」的往年資料 (所有年份)<br>
	 * 只用主帳號比對，主帳號依會員國籍決定：本國人為 身分證字號，外國人為 E-Mail<br>
	 * 不檢查 member 表衝突，由呼叫端處理
	 *
	 * @param member 已新增完成的會員
	 * @return 找不到時返回空列表
	 */
	List<LegacyMember> findUnmigratedForMember(Member member);

	/**
	 * 將指定的往年資料標記為已轉為正式會員，已轉換過的資料不會被覆蓋
	 *
	 * @param legacyMemberIds
	 * @param memberId
	 * @return 被標記的筆數
	 */
	int markMigrated(List<Long> legacyMemberIds, Long memberId);

	/**
	 * 會員被刪除時，將轉入此會員的往年資料還原為「尚未轉換」<br>
	 * 清空 migrated_member_id 與 migrated_at，讓之後重新註冊時可以再次比對
	 *
	 * @param memberId 被刪除的會員ID
	 * @return 被還原的筆數
	 */
	int revertMigrated(Long memberId);

	/**
	 * 匯入往年報名者Excel，同一年份中 身分證字號 或 E-Mail 已存在的資料會略過
	 *
	 * @param file
	 * @return
	 * @throws IOException
	 */
	ImportResultVO importExcel(MultipartFile file) throws IOException;

	/**
	 * 下載匯入用的空白Excel範本
	 *
	 * @param response
	 * @throws IOException
	 */
	void downloadTemplate(HttpServletResponse response) throws IOException;

	/**
	 * 根據ID，刪除往年報名者
	 *
	 * @param id
	 */
	void deleteLegacyMember(Long id);

	/**
	 * 根據ID列表，刪除往年報名者
	 *
	 * @param ids
	 */
	void deleteLegacyMemberList(List<Long> ids);

}

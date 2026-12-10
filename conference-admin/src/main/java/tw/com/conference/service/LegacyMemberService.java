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
	 * 以E-Mail，查找「尚未轉為正式會員」的往年報名者，有多筆時取年份最新的一筆
	 *
	 * @param email
	 * @return 找不到時返回 null
	 */
	LegacyMember findUnmigratedByEmail(String email);

	/**
	 * 標記往年報名者已轉為正式會員
	 *
	 * @param legacyMemberId
	 * @param memberId
	 */
	void markMigrated(Long legacyMemberId, Long memberId);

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

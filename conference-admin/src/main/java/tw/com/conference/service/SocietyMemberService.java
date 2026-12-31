package tw.com.conference.service;

import java.io.IOException;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import jakarta.servlet.http.HttpServletResponse;
import tw.com.conference.pojo.DTO.addEntityDTO.AddSocietyMemberDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutSocietyMemberDTO;
import tw.com.conference.pojo.VO.ImportResultVO;
import tw.com.conference.pojo.entity.SocietyMember;

/**
 * <p>
 * 學會會員名單 服务类
 * </p>
 */
public interface SocietyMemberService extends IService<SocietyMember> {

	/**
	 * 身分證字號是否在學會名單內，且名單上的身分代號與傳入的相同 (忽略前後空白與大小寫)
	 *
	 * @param idCard         為空時視為不符
	 * @param memberTypeCode 會員身分的 code，為空時視為不符
	 * @return
	 */
	boolean matchesMemberType(String idCard, String memberTypeCode);

	/**
	 * 根據查詢條件，獲取學會名單(分頁)
	 *
	 * @param page
	 * @param queryText 姓名 / 身分證字號 / 學會會員編號 模糊查詢
	 * @return
	 */
	IPage<SocietyMember> getSocietyMemberPage(Page<SocietyMember> page, String queryText);

	/**
	 * 新增單筆學會名單，身分證字號已存在、或身分代號不存在時拋出 MemberException
	 *
	 * @param addSocietyMemberDTO
	 */
	void addSocietyMember(AddSocietyMemberDTO addSocietyMemberDTO);

	/**
	 * 更新單筆學會名單，資料不存在、身分證字號與其他筆重複、或身分代號不存在時拋出 MemberException
	 *
	 * @param putSocietyMemberDTO
	 */
	void updateSocietyMember(PutSocietyMemberDTO putSocietyMemberDTO);

	/**
	 * 匯入學會名單Excel，身分證字號已存在、或身分代號不存在的資料會略過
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
	 * 根據ID列表，刪除學會名單
	 *
	 * @param ids
	 */
	void deleteSocietyMemberList(List<Long> ids);

}

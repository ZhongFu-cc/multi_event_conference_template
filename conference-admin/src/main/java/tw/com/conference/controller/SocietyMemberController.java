package tw.com.conference.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.dev33.satoken.annotation.SaCheckRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import tw.com.conference.pojo.DTO.addEntityDTO.AddSocietyMemberDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutSocietyMemberDTO;
import tw.com.conference.pojo.VO.ImportResultVO;
import tw.com.conference.pojo.entity.SocietyMember;
import tw.com.conference.service.SocietyMemberService;
import tw.com.conference.utils.R;

/**
 * <p>
 * 學會會員名單 前端控制器 (後台管理用)
 * </p>
 */
@Tag(name = "學會會員名單API")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/society-member")
public class SocietyMemberController {

	private final SocietyMemberService societyMemberService;

	@GetMapping("pagination")
	@Operation(summary = "查詢學會會員名單(分頁)", description = "queryText 可模糊查詢 姓名 / 身分證字號 / 學會會員編號")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<IPage<SocietyMember>> getSocietyMemberPage(@RequestParam Integer page, @RequestParam Integer size,
			@RequestParam(required = false) String queryText) {
		return R.ok(societyMemberService.getSocietyMemberPage(new Page<SocietyMember>(page, size), queryText));
	}

	@PostMapping
	@Operation(summary = "新增單筆學會會員名單", description = "身分證字號不可重複<br>" + "只影響之後的註冊，不會自動通過已在待審核的會員")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> saveSocietyMember(@RequestBody @Valid AddSocietyMemberDTO addSocietyMemberDTO) {
		societyMemberService.addSocietyMember(addSocietyMemberDTO);
		return R.ok();
	}

	@PutMapping
	@Operation(summary = "更新單筆學會會員名單", description = "身分證字號不可與其他筆重複<br>" + "只影響之後的註冊，不會改變已註冊會員的審核狀態")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> updateSocietyMember(@RequestBody @Valid PutSocietyMemberDTO putSocietyMemberDTO) {
		societyMemberService.updateSocietyMember(putSocietyMemberDTO);
		return R.ok();
	}

	@PostMapping("import-excel")
	@Operation(summary = "匯入學會會員名單Excel", description = "格式請參考 GET /society-member/download-template<br>"
			+ "身分證字號與會員身分代號必填，代號需為 member_type 已設定的 code<br>" + "已存在的資料會略過並列在失敗清單<br>" + "只影響之後的註冊，不會自動通過已在待審核的會員")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
		return R.ok(societyMemberService.importExcel(file));
	}

	@GetMapping("download-template")
	@Operation(summary = "下載學會會員名單匯入用的Excel範本")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public void downloadTemplate(HttpServletResponse response) throws IOException {
		societyMemberService.downloadTemplate(response);
	}

	@DeleteMapping
	@Operation(summary = "批量刪除學會會員名單")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> batchDeleteSocietyMember(@RequestBody @NotEmpty List<Long> ids) {
		societyMemberService.deleteSocietyMemberList(ids);
		return R.ok();
	}

}

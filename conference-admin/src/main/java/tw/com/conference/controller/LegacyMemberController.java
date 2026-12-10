package tw.com.conference.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
import lombok.RequiredArgsConstructor;
import tw.com.conference.pojo.VO.ImportResultVO;
import tw.com.conference.pojo.entity.LegacyMember;
import tw.com.conference.service.LegacyMemberService;
import tw.com.conference.utils.R;

/**
 * <p>
 * 往年報名者 前端控制器 (後台管理用)
 * </p>
 */
@Tag(name = "往年報名者API")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/legacy-member")
public class LegacyMemberController {

	private final LegacyMemberService legacyMemberService;

	@GetMapping("{id}")
	@Operation(summary = "查詢單一往年報名者")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<LegacyMember> getLegacyMember(@PathVariable("id") Long legacyMemberId) {
		return R.ok(legacyMemberService.getLegacyMember(legacyMemberId));
	}

	@GetMapping("pagination")
	@Operation(summary = "查詢全部往年報名者(分頁)", description = "queryText 可模糊查詢 姓名 / 身分證字號 / E-Mail<br>"
			+ "migrated: true=只看已轉為正式會員, false=只看尚未轉換, 不帶為全部")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<IPage<LegacyMember>> getLegacyMemberPage(@RequestParam Integer page, @RequestParam Integer size,
			@RequestParam(required = false) String queryText, @RequestParam(required = false) Integer sourceYear,
			@RequestParam(required = false) Boolean migrated) {
		Page<LegacyMember> pageable = new Page<LegacyMember>(page, size);
		return R.ok(legacyMemberService.getLegacyMemberPage(pageable, queryText, sourceYear, migrated));
	}

	@PostMapping("import-excel")
	@Operation(summary = "匯入往年報名者Excel", description = "格式請參考 GET /legacy-member/download-template<br>"
			+ "身分證字號 與 E-Mail 至少需填一項；同一年份中 身分證字號 或 E-Mail 已存在的資料會略過並列在失敗清單")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
		return R.ok(legacyMemberService.importExcel(file));
	}

	@GetMapping("download-template")
	@Operation(summary = "下載往年報名者匯入用的Excel範本")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public void downloadTemplate(HttpServletResponse response) throws IOException {
		legacyMemberService.downloadTemplate(response);
	}

	@DeleteMapping("{id}")
	@Operation(summary = "刪除往年報名者")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> deleteLegacyMember(@PathVariable("id") Long legacyMemberId) {
		legacyMemberService.deleteLegacyMember(legacyMemberId);
		return R.ok();
	}

	@DeleteMapping
	@Operation(summary = "批量刪除往年報名者")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> batchDeleteLegacyMember(@RequestBody List<Long> ids) {
		legacyMemberService.deleteLegacyMemberList(ids);
		return R.ok();
	}

}

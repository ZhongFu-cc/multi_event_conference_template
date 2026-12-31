package tw.com.conference.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cn.dev33.satoken.annotation.SaCheckRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tw.com.conference.pojo.DTO.addEntityDTO.AddEventExclusiveGroupDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutEventExclusiveGroupDTO;
import tw.com.conference.pojo.VO.EventExclusiveGroupVO;
import tw.com.conference.service.EventExclusiveGroupService;
import tw.com.conference.utils.R;

/**
 * <p>
 * 活動互斥群組 前端控制器
 * </p>
 */
@Tag(name = "活動互斥群組 API")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/event-exclusive-group")
public class EventExclusiveGroupController {

	private final EventExclusiveGroupService eventExclusiveGroupService;

	@GetMapping
	@Operation(summary = "查詢所有互斥群組")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<List<EventExclusiveGroupVO>> listEventExclusiveGroup() {
		return R.ok(eventExclusiveGroupService.listVO());
	}

	@GetMapping("{id}")
	@Operation(summary = "查詢單一互斥群組")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<EventExclusiveGroupVO> getEventExclusiveGroup(@PathVariable("id") Long eventExclusiveGroupId) {
		return R.ok(eventExclusiveGroupService.getVO(eventExclusiveGroupId));
	}

	@PostMapping
	@Operation(summary = "新增互斥群組", description = "同一群組內的活動，每位會員只能報名其中一個; 一個活動可同時屬於多個群組")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> saveEventExclusiveGroup(@RequestBody @Valid AddEventExclusiveGroupDTO addDTO) {
		eventExclusiveGroupService.create(addDTO);
		return R.ok();
	}

	@PutMapping
	@Operation(summary = "更新互斥群組", description = "eventIds 會整批取代原本的設定; 不影響已成立的報名")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> updateEventExclusiveGroup(@RequestBody @Valid PutEventExclusiveGroupDTO putDTO) {
		eventExclusiveGroupService.update(putDTO);
		return R.ok();
	}

	@DeleteMapping("{id}")
	@Operation(summary = "刪除互斥群組")
	@Parameters({
			@Parameter(name = "Authorization", description = "請求頭token,token-value開頭必須為Bearer ", required = true, in = ParameterIn.HEADER) })
	@SaCheckRole("super-admin")
	public R<Void> deleteEventExclusiveGroup(@PathVariable("id") Long eventExclusiveGroupId) {
		eventExclusiveGroupService.remove(eventExclusiveGroupId);
		return R.ok();
	}

}

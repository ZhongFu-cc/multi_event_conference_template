package tw.com.conference.manager;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Sets;
import com.google.common.collect.Sets.SetView;

import lombok.RequiredArgsConstructor;
import tw.com.conference.convert.PaperConvert;
import tw.com.conference.enums.CommonStatusEnum;
import tw.com.conference.enums.OrderStatusEnum;
import tw.com.conference.pojo.VO.AssignedReviewersVO;
import tw.com.conference.pojo.VO.PaperTagVO;
import tw.com.conference.pojo.entity.Paper;
import tw.com.conference.pojo.entity.PaperFileUpload;
import tw.com.conference.pojo.entity.PaperReviewer;
import tw.com.conference.pojo.entity.PaperTag;
import tw.com.conference.pojo.entity.Tag;
import tw.com.conference.service.AttendeeEventService;
import tw.com.conference.service.EventService;
import tw.com.conference.service.PaperAndPaperReviewerService;
import tw.com.conference.service.PaperFileUploadService;
import tw.com.conference.service.PaperReviewerService;
import tw.com.conference.service.PaperService;
import tw.com.conference.service.PaperTagService;

@Component
@RequiredArgsConstructor
public class PaperTagManager {

	private final EventService eventService;
	private final AttendeeEventService attendeeEventService;
	private final PaperService paperService;
	private final PaperConvert paperConvert;
	private final PaperFileUploadService paperFileUploadService;
	private final PaperReviewerService paperReviewerService;
	private final PaperAndPaperReviewerService paperAndPaperReviewerService;
	private final PaperTagService paperTagService;

	/**
	 * 根據paperId獲取PaperTagVO
	 * 
	 * @param paperId
	 * @return
	 */
	public PaperTagVO getPaperTagVO(Long paperId) {

		// 1.先獲取稿件
		Paper paper = paperService.getPaper(paperId);

		// 2.資料轉換
		PaperTagVO paperTagVO = paperConvert.entityToTagVO(paper);

		// 3.找尋稿件的附件列表，將附件列表塞進vo
		List<PaperFileUpload> paperFileUploadList = paperFileUploadService.getPaperFileListByPaperId(paperId);
		paperTagVO.setPaperFileUpload(paperFileUploadList);

		// 4.找尋符合稿件類別的 可選擇評審名單，將可選擇評審名單塞進vo
		List<PaperReviewer> paperReviewerListByAbsType = paperReviewerService
				.getReviewerListByAbsType(paperTagVO.getAbsType());
		paperTagVO.setAvailablePaperReviewers(paperReviewerListByAbsType);

		// 5.查詢已分配的審稿委員 (按 paperId 分組)，將已分配評審名單塞進vo
		List<AssignedReviewersVO> assignedReviewers = paperAndPaperReviewerService
				.getAssignedReviewersByPaperId(paperId);
		paperTagVO.setAssignedPaperReviewers(assignedReviewers);

		// 6.根據paperId找到 tagList，並將其塞進VO
		List<Tag> tagList = paperTagService.getTagByPaperId(paperId);
		paperTagVO.setTagList(tagList);

		// 7.根據memberId找到 註冊費訂單狀態，並塞進VO
		boolean isMainEventPaid = attendeeEventService.isEventPaid(paper.getMemberId(), eventService.getMain().getEventId());
		paperTagVO.setMemberPaymentStatus(toPaymentStatusLabel(isMainEventPaid));

		return paperTagVO;
	}

	/**
	 * 根據條件,獲取PaperTagVO的分頁對象
	 * 
	 * @param pageable  分頁對象
	 * @param queryText 查詢input
	 * @param status    稿件狀態
	 * @param absType   稿件類別
	 * @param absProp   稿件屬性
	 * @param tagIds    選填; 持有其中任一標籤的稿件
	 * @return
	 */
	public IPage<PaperTagVO> getPaperTagVOPage(Page<Paper> pageable, String queryText, Integer status, String absType,
			String absProp, List<Long> tagIds) {

		// 初始化返回值
		Page<PaperTagVO> voPage = new Page<>(pageable.getCurrent(), pageable.getSize());

		// 0.有指定標籤時，先抽出持有任一標籤的稿件ID，null 代表不限制
		Set<Long> paperIdsByTag = null;
		if (tagIds != null && !tagIds.isEmpty()) {
			paperIdsByTag = paperTagService.getPaperTagBytagIdList(tagIds)
					.stream()
					.map(PaperTag::getPaperId)
					.collect(Collectors.toSet());
			if (paperIdsByTag.isEmpty()) {
				return voPage;
			}
		}

		// 1.根據條件,獲取paperPage
		IPage<Paper> paperPage = paperService.getPaperPageByQuery(pageable, queryText, status, absType, absProp,
				paperIdsByTag);

		// 2.抽取memberIds , 為了之後拿取繳費狀態
		Set<Long> memberIds = paperPage.getRecords().stream().map(Paper::getMemberId).collect(Collectors.toSet());

		// 3.如果查無資訊則直接返回
		if (paperPage.getRecords().isEmpty()) {
			return voPage;
		}

		// 4.拿到稿件ID 和 稿件 列表的映射對象
		Map<Long, List<PaperFileUpload>> filesMapByPaperId = paperFileUploadService
				.getFilesMapByPaperId(paperPage.getRecords());

		// 5.拿到稿件ID 和 Tag 列表的映射對象
		Map<Long, List<Tag>> tagsMapByPaperId = paperTagService.getTagsMapByPaperId(paperPage.getRecords());

		// 6.拿到稿件ID 和 已分配評審 列表的映射對象
		Map<Long, List<AssignedReviewersVO>> assignedReviewersMapByPaperId = paperAndPaperReviewerService
				.getAssignedReviewersMapByPaperId(paperPage.getRecords());

		// 7. 拿到memberId 與 註冊費訂單的映射
		Map<Long, CommonStatusEnum> paidMapByMemberId = attendeeEventService
				.getPaidMapByEventAndMemberIds(eventService.getMain().getEventId(), memberIds);

		// 8.對paperPage做stream流處理
		List<PaperTagVO> voList = paperPage.getRecords().stream().map(paper -> {

			// 8-1 轉換成vo
			PaperTagVO vo = paperConvert.entityToTagVO(paper);

			// 8-2 透過映射找到對應附件列表,放入VO
			vo.setPaperFileUpload(filesMapByPaperId.getOrDefault(paper.getPaperId(), Collections.emptyList()));

			// 8-3 映射找到 tagList,放入VO
			vo.setTagList(tagsMapByPaperId.getOrDefault(paper.getPaperId(), Collections.emptyList()));

			// 8-4 暫時不優化,因為AbsType為逗號分隔的字符串，不好查詢，找尋符合稿件類別的 可選擇評審名單
			List<PaperReviewer> paperReviewerListByAbsType = paperReviewerService
					.getReviewerListByAbsType(vo.getAbsType());
			// 將可選擇評審名單塞進vo
			vo.setAvailablePaperReviewers(paperReviewerListByAbsType);

			// 8-5 將已分配的評審名單塞進vo
			vo.setAssignedPaperReviewers(
					assignedReviewersMapByPaperId.getOrDefault(paper.getPaperId(), Collections.emptyList()));

			// 8-6 拿到會員繳費狀態塞進vo
			CommonStatusEnum isPaid = paidMapByMemberId.get(paper.getMemberId());
			vo.setMemberPaymentStatus(toPaymentStatusLabel(CommonStatusEnum.YES.equals(isPaid)));

			return vo;

		}).collect(Collectors.toList());

		// 7.創建voPage對象
		voPage = new Page<>(paperPage.getCurrent(), paperPage.getSize(), paperPage.getTotal());

		// 8.將分頁資訊 和 voList 塞入至records屬性
		voPage.setRecords(voList);

		return voPage;

	}

	/**
	 * 為 稿件 新增/更新/刪除 複數tag
	 * 
	 * @param targetTagIdList
	 * @param paperId
	 */
	public void assignTagToPaper(List<Long> targetTagIdList, Long paperId) {
		// 1. 查詢當前 paper 的所有關聯 tag
		List<PaperTag> currentPaperTags = paperTagService.getPaperTagByPaperId(paperId);

		// 2. 提取當前關聯的 tagId Set
		Set<Long> currentTagIdSet = currentPaperTags.stream().map(PaperTag::getTagId).collect(Collectors.toSet());

		// 3. 對比目標 paperIdList 和當前 paperIdList
		Set<Long> targetTagIdSet = new HashSet<>(targetTagIdList);

		// 4. 差集：當前有但目標沒有
		SetView<Long> tagsToRemove = Sets.difference(currentTagIdSet, targetTagIdSet);

		// 5.差集：目標有但當前沒有
		SetView<Long> tagsToAdd = Sets.difference(targetTagIdSet, currentTagIdSet);

		// 6. 執行刪除操作，如果 需刪除集合 中不為空，則開始刪除
		if (!tagsToRemove.isEmpty()) {
			paperTagService.removeTagsFromPaper(paperId, tagsToRemove);
		}

		// 7. 執行新增操作，如果 需新增集合 中不為空，則開始新增
		if (!tagsToAdd.isEmpty()) {
			paperTagService.addTagsToPaper(paperId, tagsToAdd);
		}
	}

	/**
	 * 主活動繳費狀態 → 顯示用文字 (沿用訂單狀態的標籤)
	 */
	private static String toPaymentStatusLabel(boolean isPaid) {
		return isPaid ? OrderStatusEnum.PAYMENT_SUCCESS.getLabelZh() : OrderStatusEnum.UNPAID.getLabelZh();
	}

}

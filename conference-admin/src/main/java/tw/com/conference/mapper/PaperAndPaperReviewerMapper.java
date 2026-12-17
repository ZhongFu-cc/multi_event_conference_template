package tw.com.conference.mapper;

import java.util.Collection;

import org.apache.ibatis.annotations.Param;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;

import tw.com.conference.pojo.VO.ReviewerScoreStatsVO;
import tw.com.conference.pojo.entity.PaperAndPaperReviewer;

/**
 * <p>
 * 投稿-審稿委員 關聯表 Mapper 接口
 * </p>
 *
 * @author Joey
 * @since 2025-02-05
 */
public interface PaperAndPaperReviewerMapper extends BaseMapper<PaperAndPaperReviewer> {

	  /**
     * 分頁查詢審稿人分數統計 (聚合查詢)
     * @param page 分頁參數，注意這裡的泛型是 ReviewerScoreStatsVO
     * @param reviewStage 審稿階段 (可選)
     * @param reviewerIds 限制的審稿人ID範圍 (可選，null 或空集合為不限制)
     * @return 包含 ReviewerScoreStatsVO 的分頁結果
     */
    IPage<ReviewerScoreStatsVO> getReviewerScoreStatsPage(IPage<ReviewerScoreStatsVO> page,
                                                          @Param("reviewStage") String reviewStage,
                                                          @Param("reviewerIds") Collection<Long> reviewerIds);
	
}

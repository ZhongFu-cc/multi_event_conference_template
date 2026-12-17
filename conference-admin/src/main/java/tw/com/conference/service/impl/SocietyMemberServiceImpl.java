package tw.com.conference.service.impl;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tw.com.conference.convert.SocietyMemberConvert;
import tw.com.conference.exception.MemberException;
import tw.com.conference.mapper.SocietyMemberMapper;
import tw.com.conference.pojo.DTO.addEntityDTO.AddSocietyMemberDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutSocietyMemberDTO;
import tw.com.conference.pojo.VO.ImportResultVO;
import tw.com.conference.pojo.entity.SocietyMember;
import tw.com.conference.pojo.excelPojo.SocietyMemberExcel;
import tw.com.conference.service.SocietyMemberService;

/**
 * <p>
 * 學會會員名單 服务实现类
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SocietyMemberServiceImpl extends ServiceImpl<SocietyMemberMapper, SocietyMember>
		implements SocietyMemberService {

	private final SocietyMemberConvert societyMemberConvert;

	/**
	 * 匯入與比對共用的正規化：去除前後空白並轉大寫，空字串視為 null
	 */
	private static String normalizeIdCard(String idCard) {
		return StringUtils.upperCase(StringUtils.trimToNull(idCard), Locale.ROOT);
	}

	@Override
	public boolean existsByIdCard(String idCard) {
		String normalized = normalizeIdCard(idCard);
		if (normalized == null) {
			return false;
		}
		LambdaQueryWrapper<SocietyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(SocietyMember::getIdCard, normalized);
		return baseMapper.selectCount(wrapper) > 0;
	}

	@Override
	public IPage<SocietyMember> getSocietyMemberPage(Page<SocietyMember> page, String queryText) {
		LambdaQueryWrapper<SocietyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.and(StringUtils.isNotBlank(queryText),
				w -> w.like(SocietyMember::getName, queryText)
						.or()
						.like(SocietyMember::getIdCard, queryText)
						.or()
						.like(SocietyMember::getOrganizationNumber, queryText))
				.orderByDesc(SocietyMember::getSocietyMemberId);
		return baseMapper.selectPage(page, wrapper);
	}

	@Override
	public void addSocietyMember(AddSocietyMemberDTO addSocietyMemberDTO) {
		SocietyMember societyMember = societyMemberConvert.addDTOToEntity(addSocietyMemberDTO);
		societyMember.setIdCard(normalizeIdCard(societyMember.getIdCard()));
		this.requireIdCardUnique(societyMember);
		baseMapper.insert(societyMember);
	}

	@Override
	public void updateSocietyMember(PutSocietyMemberDTO putSocietyMemberDTO) {
		SocietyMember societyMember = societyMemberConvert.putDTOToEntity(putSocietyMemberDTO);
		societyMember.setIdCard(normalizeIdCard(societyMember.getIdCard()));
		this.requireIdCardUnique(societyMember);
		if (baseMapper.updateById(societyMember) == 0) {
			throw new MemberException("查無此筆學會名單資料");
		}
	}

	/**
	 * 身分證字號不可與名單內「其他筆」重複 (新增時尚無ID，比對全部)
	 */
	private void requireIdCardUnique(SocietyMember societyMember) {
		LambdaQueryWrapper<SocietyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(SocietyMember::getIdCard, societyMember.getIdCard())
				.ne(societyMember.getSocietyMemberId() != null, SocietyMember::getSocietyMemberId,
						societyMember.getSocietyMemberId());
		if (baseMapper.selectCount(wrapper) > 0) {
			throw new MemberException("名單中已存在相同的身分證字號");
		}
	}

	@Override
	public ImportResultVO importExcel(MultipartFile file) throws IOException {

		// 統一返回結果的對象
		ImportResultVO result = new ImportResultVO();

		EasyExcel.read(file.getInputStream(), SocietyMemberExcel.class, new ReadListener<SocietyMemberExcel>() {

			// 批次數量
			private static final int BATCH_COUNT = 500;
			// 新增暫存列表
			private final List<SocietyMember> cachedDataList = new ArrayList<>();
			// 同一份檔案內已讀過的身分證字號，避免檔案內重複
			private final Set<String> seenIdCards = new HashSet<>();

			@Override
			public void invoke(SocietyMemberExcel row, AnalysisContext context) {

				// Excel 行號從1開始，再加上表頭那一行
				int rowIndex = context.readRowHolder().getRowIndex() + 1;
				result.setTotalCount(result.getTotalCount() + 1);

				try {
					SocietyMember societyMember = societyMemberConvert.excelToEntity(row);
					societyMember.setIdCard(normalizeIdCard(row.getIdCard()));

					if (societyMember.getIdCard() == null) {
						throw new IllegalArgumentException("身分證字號為必填");
					}
					if (!seenIdCards.add(societyMember.getIdCard())) {
						throw new IllegalArgumentException("檔案內重複的身分證字號，已略過");
					}
					if (existsByIdCard(societyMember.getIdCard())) {
						throw new IllegalArgumentException("名單中已存在相同的身分證字號，已略過");
					}

					cachedDataList.add(societyMember);
					if (cachedDataList.size() >= BATCH_COUNT) {
						flush();
					}

				} catch (Exception e) {
					// 捕獲單行錯誤，不影響整個批次
					result.getFailList().add(new ImportResultVO.FailDetail(rowIndex, e.getMessage()));
					log.warn("學會名單匯入 第 {} 行失敗: {}", rowIndex, e.getMessage());
				}
			}

			@Override
			public void doAfterAllAnalysed(AnalysisContext context) {
				if (!cachedDataList.isEmpty()) {
					flush();
				}
				result.setFailCount(result.getFailList().size());
			}

			private void flush() {
				try {
					saveBatch(cachedDataList);
					result.setSuccessCount(result.getSuccessCount() + cachedDataList.size());
				} catch (Exception e) {
					log.error("學會名單批次寫入失敗", e);
					for (SocietyMember societyMember : cachedDataList) {
						result.getFailList()
								.add(new ImportResultVO.FailDetail(-1,
										societyMember.getIdCard() + " 批次寫入失敗: " + e.getMessage()));
					}
				}
				cachedDataList.clear();
			}

		}).sheet().doRead();

		return result;
	}

	@Override
	public void downloadTemplate(HttpServletResponse response) throws IOException {
		response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		response.setCharacterEncoding("utf-8");
		String fileName = URLEncoder.encode("學會會員名單匯入範本", "UTF-8").replaceAll("\\+", "%20");
		response.setHeader("Content-disposition", "attachment;filename*=" + fileName + ".xlsx");

		EasyExcel.write(response.getOutputStream(), SocietyMemberExcel.class)
				.sheet("學會會員名單")
				.doWrite(new ArrayList<SocietyMemberExcel>());
	}

	@Override
	public void deleteSocietyMemberList(List<Long> ids) {
		baseMapper.deleteBatchIds(ids);
	}

}

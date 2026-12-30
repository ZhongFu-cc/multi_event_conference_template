package tw.com.conference.service.impl;

import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tw.com.conference.convert.LegacyMemberConvert;
import tw.com.conference.mapper.LegacyMemberMapper;
import tw.com.conference.pojo.VO.ImportResultVO;
import tw.com.conference.pojo.entity.LegacyMember;
import tw.com.conference.pojo.entity.Member;
import tw.com.conference.pojo.excelPojo.LegacyMemberExcel;
import tw.com.conference.service.LegacyMemberService;
import tw.com.conference.utils.CountryUtil;

/**
 * <p>
 * 往年報名者 服务实现类
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LegacyMemberServiceImpl extends ServiceImpl<LegacyMemberMapper, LegacyMember>
		implements LegacyMemberService {

	/** 民國年與西元年的差距 */
	private static final int ROC_YEAR_OFFSET = 1911;

	private final LegacyMemberConvert legacyMemberConvert;

	@Override
	public LegacyMember getLegacyMember(Long id) {
		return baseMapper.selectById(id);
	}

	@Override
	public IPage<LegacyMember> getLegacyMemberPage(Page<LegacyMember> page, String queryText, Integer sourceYear,
			Boolean migrated) {
		LambdaQueryWrapper<LegacyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(sourceYear != null, LegacyMember::getSourceYear, sourceYear)
				.isNotNull(Boolean.TRUE.equals(migrated), LegacyMember::getMigratedMemberId)
				.isNull(Boolean.FALSE.equals(migrated), LegacyMember::getMigratedMemberId)
				.and(StringUtils.isNotBlank(queryText),
						w -> w.like(LegacyMember::getChineseName, queryText)
								.or()
								.like(LegacyMember::getFirstName, queryText)
								.or()
								.like(LegacyMember::getLastName, queryText)
								.or()
								.like(LegacyMember::getIdCard, queryText)
								.or()
								.like(LegacyMember::getEmail, queryText))
				.orderByDesc(LegacyMember::getSourceYear)
				.orderByDesc(LegacyMember::getLegacyMemberId);
		return baseMapper.selectPage(page, wrapper);
	}

	@Override
	public LegacyMember findUnmigratedByIdCard(String idCard) {
		if (StringUtils.isBlank(idCard)) {
			return null;
		}
		LambdaQueryWrapper<LegacyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(LegacyMember::getIdCard, idCard.trim());
		return this.findLatestUnmigrated(wrapper);
	}

	@Override
	public LegacyMember findUnmigratedByEmail(String email) {
		if (StringUtils.isBlank(email)) {
			return null;
		}
		// E-Mail 只是外國人的主帳號，本國籍的往年資料不以 E-Mail 比對 (國籍需經 CountryUtil 正規化，故在程式中過濾)
		LambdaQueryWrapper<LegacyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(LegacyMember::getEmail, email.trim())
				.isNull(LegacyMember::getMigratedMemberId)
				.orderByDesc(LegacyMember::getSourceYear)
				.orderByDesc(LegacyMember::getLegacyMemberId);
		return baseMapper.selectList(wrapper)
				.stream()
				.filter(legacyMember -> !CountryUtil.isNational(legacyMember.getCountry()))
				.findFirst()
				.orElse(null);
	}

	/**
	 * 在條件下找「尚未轉換」且年份最新的一筆
	 */
	private LegacyMember findLatestUnmigrated(LambdaQueryWrapper<LegacyMember> wrapper) {
		wrapper.isNull(LegacyMember::getMigratedMemberId)
				.orderByDesc(LegacyMember::getSourceYear)
				.orderByDesc(LegacyMember::getLegacyMemberId)
				.last("LIMIT 1");
		return baseMapper.selectOne(wrapper);
	}

	@Override
	public List<LegacyMember> findUnmigratedForMember(Member member) {
		// 主帳號依國籍決定：本國人為 身分證字號，外國人為 E-Mail；只用主帳號比對，不以另一欄位補找
		boolean national = CountryUtil.isNational(member.getCountry());
		SFunction<LegacyMember, String> primaryColumn = national ? LegacyMember::getIdCard : LegacyMember::getEmail;
		String primaryValue = StringUtils.trimToNull(national ? member.getIdCard() : member.getEmail());

		if (primaryValue == null) {
			return new ArrayList<>();
		}

		LambdaQueryWrapper<LegacyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.isNull(LegacyMember::getMigratedMemberId).eq(primaryColumn, primaryValue);
		return baseMapper.selectList(wrapper);
	}

	@Override
	public int markMigrated(List<Long> legacyMemberIds, Long memberId) {
		if (legacyMemberIds == null || legacyMemberIds.isEmpty()) {
			return 0;
		}
		LambdaUpdateWrapper<LegacyMember> wrapper = new LambdaUpdateWrapper<>();
		wrapper.in(LegacyMember::getLegacyMemberId, legacyMemberIds)
				.isNull(LegacyMember::getMigratedMemberId)
				.set(LegacyMember::getMigratedMemberId, memberId)
				.set(LegacyMember::getMigratedAt, LocalDateTime.now());
		// 傳入空實體，讓 update_by / update_date 自動填充生效 (entity 為 null 時不會觸發)
		return baseMapper.update(new LegacyMember(), wrapper);
	}

	@Override
	public int revertMigrated(Long memberId) {
		if (memberId == null) {
			return 0;
		}
		LambdaUpdateWrapper<LegacyMember> wrapper = new LambdaUpdateWrapper<>();
		wrapper.eq(LegacyMember::getMigratedMemberId, memberId)
				.set(LegacyMember::getMigratedMemberId, null)
				.set(LegacyMember::getMigratedAt, null);
		// 傳入空實體，讓 update_by / update_date 自動填充生效 (entity 為 null 時不會觸發)
		return baseMapper.update(new LegacyMember(), wrapper);
	}

	@Override
	public ImportResultVO importExcel(MultipartFile file) throws IOException {

		// 統一返回結果的對象
		ImportResultVO result = new ImportResultVO();

		EasyExcel.read(file.getInputStream(), LegacyMemberExcel.class, new ReadListener<LegacyMemberExcel>() {

			// 批次數量
			private static final int BATCH_COUNT = 500;
			// 新增暫存列表
			private final List<LegacyMember> cachedDataList = new ArrayList<>();
			// 同一份檔案內已讀過的 key (年份|身分證、年份|email)，避免檔案內重複
			private final Set<String> seenKeys = new HashSet<>();

			@Override
			public void invoke(LegacyMemberExcel row, AnalysisContext context) {

				// Excel 行號從1開始，再加上表頭那一行
				int rowIndex = context.readRowHolder().getRowIndex() + 1;
				result.setTotalCount(result.getTotalCount() + 1);

				try {
					LegacyMember legacyMember = legacyMemberConvert.excelToEntity(row);
					legacyMember.setSourceYear(toGregorianYear(legacyMember.getSourceYear()));
					legacyMember.setIdCard(StringUtils.trimToNull(legacyMember.getIdCard()));
					legacyMember.setEmail(StringUtils.trimToNull(legacyMember.getEmail()));

					// E-Mail 必填，否則登入比對到往年資料時無法寄出設定密碼信件
					if (legacyMember.getEmail() == null) {
						throw new IllegalArgumentException("E-Mail 為必填");
					}

					String idCardKey = legacyMember.getIdCard() == null ? null
							: legacyMember.getSourceYear() + "|id|" + legacyMember.getIdCard();
					String emailKey = legacyMember.getEmail() == null ? null
							: legacyMember.getSourceYear() + "|email|" + legacyMember.getEmail().toLowerCase();

					if ((idCardKey != null && seenKeys.contains(idCardKey))
							|| (emailKey != null && seenKeys.contains(emailKey))) {
						throw new IllegalArgumentException("檔案內重複的身分證字號或E-Mail，已略過");
					}

					if (existsInSameYear(legacyMember)) {
						throw new IllegalArgumentException("同年份已存在相同的身分證字號或E-Mail，已略過");
					}

					if (idCardKey != null) {
						seenKeys.add(idCardKey);
					}
					if (emailKey != null) {
						seenKeys.add(emailKey);
					}

					cachedDataList.add(legacyMember);
					if (cachedDataList.size() >= BATCH_COUNT) {
						flush();
					}

				} catch (Exception e) {
					// 捕獲單行錯誤，不影響整個批次
					result.getFailList().add(new ImportResultVO.FailDetail(rowIndex, e.getMessage()));
					log.warn("往年報名者匯入 第 {} 行失敗: {}", rowIndex, e.getMessage());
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
					log.error("往年報名者批次寫入失敗", e);
					for (LegacyMember legacyMember : cachedDataList) {
						String key = legacyMember.getIdCard() != null ? legacyMember.getIdCard()
								: legacyMember.getEmail();
						result.getFailList().add(new ImportResultVO.FailDetail(-1, key + " 批次寫入失敗: " + e.getMessage()));
					}
				}
				cachedDataList.clear();
			}

		}).sheet().doRead();

		return result;
	}

	/**
	 * 資料來源年份統一為西元年，小於 1911 視為民國年並自動換算 (115 -> 2026)<br>
	 * 年份為必填，否則無法判斷哪一筆往年資料最新
	 */
	private Integer toGregorianYear(Integer year) {
		if (year == null) {
			throw new IllegalArgumentException("資料來源年份為必填");
		}
		int gregorianYear = year > 0 && year < ROC_YEAR_OFFSET ? year + ROC_YEAR_OFFSET : year;
		if (gregorianYear <= ROC_YEAR_OFFSET || gregorianYear > Year.now().getValue()) {
			throw new IllegalArgumentException("資料來源年份不正確: " + year + "，請填寫西元年");
		}
		return gregorianYear;
	}

	/**
	 * 同一年份中，是否已存在相同的 身分證字號 或 E-Mail
	 */
	private boolean existsInSameYear(LegacyMember legacyMember) {
		LambdaQueryWrapper<LegacyMember> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(legacyMember.getSourceYear() != null, LegacyMember::getSourceYear, legacyMember.getSourceYear())
				.isNull(legacyMember.getSourceYear() == null, LegacyMember::getSourceYear)
				.and(w -> {
					if (legacyMember.getIdCard() != null) {
						w.eq(LegacyMember::getIdCard, legacyMember.getIdCard());
					}
					if (legacyMember.getIdCard() != null && legacyMember.getEmail() != null) {
						w.or();
					}
					if (legacyMember.getEmail() != null) {
						w.eq(LegacyMember::getEmail, legacyMember.getEmail());
					}
				});
		return baseMapper.selectCount(wrapper) > 0;
	}

	@Override
	public void downloadTemplate(HttpServletResponse response) throws IOException {
		response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		response.setCharacterEncoding("utf-8");
		String fileName = URLEncoder.encode("往年報名者匯入範本", "UTF-8").replaceAll("\\+", "%20");
		response.setHeader("Content-disposition", "attachment;filename*=" + fileName + ".xlsx");

		EasyExcel.write(response.getOutputStream(), LegacyMemberExcel.class)
				.sheet("往年報名者")
				.doWrite(new ArrayList<LegacyMemberExcel>());
	}

	@Override
	public void deleteLegacyMember(Long id) {
		baseMapper.deleteById(id);
	}

	@Override
	public void deleteLegacyMemberList(List<Long> ids) {
		baseMapper.deleteBatchIds(ids);
	}

}

package tw.com.conference.pojo.excelPojo;

import com.alibaba.excel.annotation.ExcelProperty;

import lombok.Data;

/**
 * 學會會員名單 Excel 匯入格式 (同時作為下載範本)
 */
@Data
public class SocietyMemberExcel {

	@ExcelProperty("身分證字號")
	private String idCard;

	@ExcelProperty("姓名")
	private String name;

	@ExcelProperty("學會會員編號")
	private String organizationNumber;

	@ExcelProperty("會員身分代號(code)")
	private String memberTypeCode;

	@ExcelProperty("備註")
	private String remark;

}

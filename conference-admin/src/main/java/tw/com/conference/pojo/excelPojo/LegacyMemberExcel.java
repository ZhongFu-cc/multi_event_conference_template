package tw.com.conference.pojo.excelPojo;

import com.alibaba.excel.annotation.ExcelProperty;

import lombok.Data;

/**
 * 往年報名者 Excel 匯入格式 (同時作為下載範本)
 */
@Data
public class LegacyMemberExcel {

	@ExcelProperty("資料來源年份")
	private Integer sourceYear;

	@ExcelProperty("護照號碼 OR 台灣身分證字號")
	private String idCard;

	@ExcelProperty("頭銜")
	private String title;

	@ExcelProperty("中文姓名")
	private String chineseName;

	@ExcelProperty("名字")
	private String firstName;

	@ExcelProperty("姓氏")
	private String lastName;

	@ExcelProperty("E-Mail")
	private String email;

	@ExcelProperty("國家")
	private String country;

	@ExcelProperty("單位(所屬的機構)")
	private String affiliation;

	@ExcelProperty("職稱")
	private String jobTitle;

	@ExcelProperty("電話號碼")
	private String phone;

	@ExcelProperty("收據抬頭")
	private String receipt;

	@ExcelProperty("統一編號")
	private String taxId;

	@ExcelProperty("學會會員編號")
	private String organizationNumber;

	@ExcelProperty("專業證照號碼")
	private String professionalNumber;

	@ExcelProperty("餐食調查")
	private String food;

	@ExcelProperty("飲食禁忌")
	private String foodTaboo;

	@ExcelProperty("備註")
	private String remark;

}

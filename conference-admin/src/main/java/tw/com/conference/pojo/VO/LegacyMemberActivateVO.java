package tw.com.conference.pojo.VO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 往年報名者點開設定連結後，用來預先帶入註冊表單的資料
 */
@Data
public class LegacyMemberActivateVO {

	@Schema(description = "身分證字號 / 護照號碼，不可修改")
	private String idCard;

	@Schema(description = "E-Mail，不可修改")
	private String email;

	@Schema(description = "頭銜 - 前墜詞")
	private String title;

	@Schema(description = "中文姓名")
	private String chineseName;

	@Schema(description = "名字")
	private String firstName;

	@Schema(description = "姓氏")
	private String lastName;

	@Schema(description = "國家")
	private String country;

	@Schema(description = "單位(所屬的機構)")
	private String affiliation;

	@Schema(description = "職稱")
	private String jobTitle;

	@Schema(description = "電話號碼")
	private String phone;

	@Schema(description = "收據抬頭")
	private String receipt;

	@Schema(description = "統一編號")
	private String taxId;

	@Schema(description = "學會會員編號")
	private String organizationNumber;

	@Schema(description = "專業證照號碼(例如醫師證、中醫師證、護理師證)")
	private String professionalNumber;

	@Schema(description = "餐食調查，填寫葷 或 素")
	private String food;

	@Schema(description = "飲食禁忌")
	private String foodTaboo;

}

package tw.com.conference.pojo.DTO;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AddMemberForAdminDTO {

	@Schema(description = "同時作為護照號碼 和 台灣身分證字號使用")
	private String idCard;
	
	@NotNull
	@Schema(description = "會員類別ID")
	private Long memberTypeId;
	
	@NotBlank
	@Schema(description = "頭銜 - 前墜詞")
	private String title;
	
	@Schema(description = "中文姓名，外國人非必填，台灣人必填")
	private String chineseName;

	@NotBlank
	@Schema(description = "名字, 華人的名在後  , 外國人的名在前")
	private String firstName;

	@NotBlank
	@Schema(description = "姓氏, 華人的姓氏在前, 外國人的姓氏在後")
	private String lastName;

	@NotBlank
	@Schema(description = "E-Mail")
	private String email;

	@NotBlank
	@Schema(description = "密碼")
	private String password;

	@NotBlank
	@Schema(description = "國家")
	private String country;
	
	@Schema(description = "匯款帳號-後五碼  台灣會員使用")
	private String remitAccountLast5;
	
	@Schema(description = "會員資格的身份補充")
	private String categoryExtra;

	@Schema(description = "單位(所屬的機構)")
	private String affiliation;

	@Schema(description = "職稱")
	private String jobTitle;

	@Schema(description = "電話號碼,這邊要使用 國碼-號碼")
	private String phone;
	
	@Schema(description = "收據抬頭")
	private String receipt;

	@Schema(description = "統一編號")
	@Pattern(regexp = "^$|^\\d{8}$", message = "統一編號必須為8位數字")
	private String taxId;

	@Schema(description = "學會會員編號")
	private String organizationNumber;

	@Schema(description = "專業證照號碼(例如醫師證、中醫師證、護理師證)")
	private String professionalNumber;
	
	@NotBlank
	@Schema(description = "餐食調查，填寫葷 或 素")
	private String food;

	@Schema(description = "飲食禁忌")
	private String foodTaboo;
	
	@Schema(description = "備註")
	private String remark;

	@NotEmpty
	@Schema(description = "要報名的活動ID列表; 後台新增的會員視為免費報名並直接付款完成")
	private List<Long> eventIds;

}

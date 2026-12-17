package tw.com.conference.pojo.BO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class MemberExcelRaw {

	@Schema(description = "頭銜 - 前墜詞")
	private String title;

	@Schema(description = "名字, 華人的名在後  , 外國人的名在前")
	private String firstName;

	@Schema(description = "姓氏, 華人的姓氏在前, 外國人的姓氏在後")
	private String lastName;

	@Schema(description = "同時作為護照號碼 和 台灣身分證字號使用")
	private String idCard;

	@Schema(description = "中文姓名，外國人非必填，台灣人必填")
	private String chineseName;

	@Schema(description = "E-Mail")
	private String email;

	@Schema(description = "單位(所屬的機構)")
	private String affiliation;

	@Schema(description = "職稱")
	private String jobTitle;

	@Schema(description = "國家")
	private String country;

	@Schema(description = "匯款帳號-後五碼  台灣會員使用")
	private String remitAccountLast5;

	@Schema(description = "電話號碼,這邊要使用 國碼-號碼")
	private String phone;

	@Schema(description = "會員類別ID")
	private Long memberTypeId;

	// 由 memberTypeId 查出的中文名稱，手動塞入
	@Schema(description = "會員類別名稱")
	private String memberType;

	@Schema(description = "會員資格的身份補充")
	private String categoryExtra;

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

	@Schema(description = "群組代號, 用UUID randomUUID() 產生")
	private String groupCode;

	@Schema(description = "當如果今天member具有群組, 那麼用這個確認他是主報名者 master,還是子報名者 slave , 這也是讓子報名者更換成主報名者的機制")
	private String groupRole;

	@Schema(description = "註冊時間")
	private LocalDateTime createDate;

	// Entity中為Integer , Excel最終為String 
	@Schema(description = "未付款,已付款-待確認,付款成功,付款失敗")
	private String status;

	@Schema(description = "註冊費金額")
	private BigDecimal registrationFee;

	@Schema(description = "持有標籤,以逗號分隔")
	private String tagNames;

}

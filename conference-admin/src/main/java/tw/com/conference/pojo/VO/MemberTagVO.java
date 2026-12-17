package tw.com.conference.pojo.VO;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import tw.com.conference.enums.MemberReviewStatusEnum;
import tw.com.conference.pojo.BO.MemberEventStatusBO;
import tw.com.conference.pojo.entity.Tag;

@Data
public class MemberTagVO {

	@Schema(description = "會員ID")
	private Long memberId;

	@Schema(description = "會員身分審核狀態 approved:通過或不需審核, pending:待審核(不可報名活動), rejected:不通過(已改為其他身分)")
	private MemberReviewStatusEnum reviewStatus;

	@Schema(description = "同時作為護照號碼 和 台灣身分證字號使用")
	private String idCard;

	@Schema(description = "群組代號, 用UUID randomUUID() 產生")
	private String group;

	@Schema(description = "當如果今天member具有群組, 那麼用這個確認他是主報名者 master,還是子報名者 slave , 這也是讓子報名者更換成主報名者的機制")
	private String groupRole;

	@Schema(description = "頭銜 - 前墜詞")
	private String title;

	@Schema(description = "信箱")
	private String email;

	@Schema(description = "中文姓名，外國人非必填，台灣人必填")
	private String chineseName;

	@Schema(description = "名字")
	private String firstName;

	@Schema(description = "姓氏")
	private String lastName;

	@Schema(description = "國家")
	private String country;

	@Schema(description = "匯款帳號-後五碼  台灣會員使用")
	private String remitAccountLast5;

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

	@Schema(description = "用於分類會員資格, 1為 Member，2為 Others，3為 Non-Member，4為 MVP，5為 Speaker，6為 Moderator，7為 Staff")
	private Integer category;

	@Schema(description = "會員資格的身份補充")
	private String categoryExtra;
	
	@Schema(description = "備註")
	private String remark;

	@Schema(description = "指定活動的繳費狀態 (列表查詢帶 eventId 時填入)")
	private String status;

	@Schema(description = "已報名的活動 及 各自的繳費狀態 (單筆查詢時填入)")
	private List<MemberEventStatusBO> eventStatusList;

	@Schema(description = "持有的標籤")
	private List<Tag> tagList;
	


}

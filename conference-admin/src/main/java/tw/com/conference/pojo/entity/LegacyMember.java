package tw.com.conference.pojo.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * <p>
 * 往年報名者<br>
 * 由後台匯入，會員登入時若在 member 表找不到帳號，會再比對此表，比對成功即寄送設定密碼連結
 * </p>
 */
@ToString
@Getter
@Setter
@TableName("legacy_member")
@Schema(name = "LegacyMember", description = "往年報名者")
public class LegacyMember implements Serializable {

	private static final long serialVersionUID = 1L;

	@Schema(description = "主鍵ID")
	@TableId("legacy_member_id")
	private Long legacyMemberId;

	@Schema(description = "資料來源年份 (西元年)")
	@TableField("source_year")
	private Integer sourceYear;

	@Schema(description = "身分證字號 / 護照號碼")
	@TableField("id_card")
	private String idCard;

	@Schema(description = "頭銜 - 前墜詞")
	@TableField("title")
	private String title;

	@Schema(description = "中文姓名")
	@TableField("chinese_name")
	private String chineseName;

	@Schema(description = "名字, 華人的名在後  , 外國人的名在前")
	@TableField("first_name")
	private String firstName;

	@Schema(description = "姓氏, 華人的姓氏在前, 外國人的姓氏在後")
	@TableField("last_name")
	private String lastName;

	@Schema(description = "E-Mail")
	@TableField("email")
	private String email;

	@Schema(description = "國家")
	@TableField("country")
	private String country;

	@Schema(description = "單位(所屬的機構)")
	@TableField("affiliation")
	private String affiliation;

	@Schema(description = "職稱")
	@TableField("job_title")
	private String jobTitle;

	@Schema(description = "電話號碼")
	@TableField("phone")
	private String phone;

	@Schema(description = "收據抬頭")
	@TableField("receipt")
	private String receipt;

	@Schema(description = "統一編號")
	@TableField("tax_id")
	private String taxId;

	@Schema(description = "學會會員編號")
	@TableField("organization_number")
	private String organizationNumber;

	@Schema(description = "專業證照號碼(例如醫師證、中醫師證、護理師證)")
	@TableField("professional_number")
	private String professionalNumber;

	@Schema(description = "餐食調查，填寫葷 或 素")
	@TableField("food")
	private String food;

	@Schema(description = "飲食禁忌")
	@TableField("food_taboo")
	private String foodTaboo;

	@Schema(description = "備註")
	@TableField("remark")
	private String remark;

	@Schema(description = "已轉為正式會員時，對應的 memberId；null 代表尚未轉換")
	@TableField("migrated_member_id")
	private Long migratedMemberId;

	@Schema(description = "轉為正式會員的時間")
	@TableField("migrated_at")
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime migratedAt;

	@Schema(description = "創建者")
	@TableField(value = "create_by", fill = FieldFill.INSERT)
	private String createBy;

	@Schema(description = "創建時間")
	@TableField(value = "create_date", fill = FieldFill.INSERT)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createDate;

	@Schema(description = "最後修改者")
	@TableField(value = "update_by", fill = FieldFill.UPDATE)
	private String updateBy;

	@Schema(description = "最後修改時間")
	@TableField(value = "update_date", fill = FieldFill.UPDATE)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updateDate;

	@Schema(description = "邏輯刪除,預設為0活耀,1為刪除")
	@TableField("is_deleted")
	@TableLogic
	private Integer isDeleted;
}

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

/**
 * <p>
 * 學會會員名單<br>
 * 由學會提供、後台匯入，會員註冊時以身分證字號與身分代號比對
 * </p>
 */
@Getter
@Setter
@TableName("society_member")
@Schema(name = "SocietyMember", description = "學會會員名單")
public class SocietyMember implements Serializable {

	private static final long serialVersionUID = 1L;

	@Schema(description = "主鍵ID")
	@TableId("society_member_id")
	private Long societyMemberId;

	@Schema(description = "身分證字號 / 護照號碼，一律存大寫")
	@TableField("id_card")
	private String idCard;

	@Schema(description = "姓名")
	@TableField("name")
	private String name;

	@Schema(description = "學會會員編號")
	@TableField("organization_number")
	private String organizationNumber;

	@Schema(description = "會員身分代號，對應 member_type 的 code")
	@TableField("member_type_code")
	private String memberTypeCode;

	@Schema(description = "備註")
	@TableField("remark")
	private String remark;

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

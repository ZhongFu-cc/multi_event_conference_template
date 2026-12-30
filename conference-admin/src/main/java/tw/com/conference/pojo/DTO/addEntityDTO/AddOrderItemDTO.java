package tw.com.conference.pojo.DTO.addEntityDTO;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.baomidou.mybatisplus.annotation.TableField;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class AddOrderItemDTO {
	
	@Schema(description = "訂單ID")
	private Long ordersId;

	@Schema(description = "活動事件ID")
	private Long eventId;

	@Schema(description = "下單時套用的價格規則ID; null = 免費報名且當下無符合的規則")
	private Long pricingRuleId;

	@Schema(description = "此細項所屬的會員ID; 個人訂單不填, 團體訂單為各成員")
	private Long memberId;
	
	@Schema(description = "產品名稱")
	private String productName;

	@Schema(description = "產品類型")
	private String productType;

	@Schema(description = "數量")
	private Integer quantity;

	@Schema(description = "單價")
	private BigDecimal unitPrice;

	@Schema(description = "折扣")
	private BigDecimal discount;

	@Schema(description = "小計")
	private BigDecimal subtotal;

	@Schema(description = "入住時間")
	private LocalDate checkInDate;

	@Schema(description = "退房時間")
	private LocalDate checkOutDate;
}

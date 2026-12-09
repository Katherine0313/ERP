package com.erp.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 采购单据明细入参，请购单/采购订单/采购入库/采购退货共用。
 *
 * <p>{@code sourceItemId} 按单据类型分别表示：请购明细 id、订单明细 id、入库明细 id。
 */
@Data
public class PurchaseItemDTO {

    @NotNull(message = "商品不能为空")
    private Long skuId;

    @NotNull(message = "单位不能为空")
    private Long unitId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量必须大于 0")
    private Long qty;

    /** 单价；缺省按 0 处理 */
    private BigDecimal price;

    /** 税率(%) */
    private BigDecimal taxRate;

    /** 1含税价 0不含税价 */
    private String includeTax;

    /** 来源明细 id */
    private Long sourceItemId;

    @Size(max = 255, message = "行备注不能超过255个字符")
    private String remark;
}

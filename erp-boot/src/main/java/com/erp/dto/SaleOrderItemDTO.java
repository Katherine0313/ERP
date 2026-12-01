package com.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 销售订单明细入参。 */
@Data
public class SaleOrderItemDTO {

    @NotNull(message = "商品不能为空")
    private Long productId;

    private Long skuId;

    /** 电商订单明细ID，仅供电商落单内部使用，手工订单不传 */
    private Long externalItemId;

    @NotNull(message = "单位不能为空")
    private Long unitId;

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "数量必须大于0")
    private BigDecimal qty;

    /** 不含税单价；不传则后端取价 */
    private BigDecimal price;

    /** 税率(%)；不传则取价带出或回落客户税率 */
    private BigDecimal taxRate;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}

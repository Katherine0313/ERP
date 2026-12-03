package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EcommerceSyncResult {

    @Schema(description = "外部订单号")
    private String sourceOrderNo;
    @Schema(description = "同步结果状态")
    private String syncStatus;
    @Schema(description = "ERP 订单ID")
    private Long erpOrderId;
    @Schema(description = "结果说明")
    private String message;

    public static EcommerceSyncResult of(String orderNo, String status, Long erpOrderId, String message) {
        return new EcommerceSyncResult(orderNo, status, erpOrderId, message);
    }
}

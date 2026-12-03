package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EcommerceMappingSaveDTO {

    @Schema(description = "实体类型：CUSTOMER/PRODUCT/SKU", requiredMode = Schema.RequiredMode.REQUIRED)
    private String entityType;
    @Schema(description = "外部实体标识（平台原始值）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sourceKey;
    @Schema(description = "映射到的 ERP 记录ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long erpId;
    @Schema(description = "是否启用，默认 true")
    private Boolean enabled = Boolean.TRUE;
}

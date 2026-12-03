package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EcommerceMappingVO {

    @Schema(description = "主键ID")
    private Long id;
    @Schema(description = "来源系统")
    private String sourceSystem;
    @Schema(description = "实体类型：CUSTOMER/PRODUCT/SKU")
    private String entityType;
    @Schema(description = "外部实体标识（平台原始值）")
    private String sourceKey;
    @Schema(description = "映射到的 ERP 记录ID")
    private Long erpId;
    @Schema(description = "映射到的 ERP 记录名称")
    private String erpName;
    @Schema(description = "是否启用")
    private Boolean enabled;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}

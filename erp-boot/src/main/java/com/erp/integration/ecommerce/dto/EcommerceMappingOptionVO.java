package com.erp.integration.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EcommerceMappingOptionVO {

    @Schema(description = "ERP 记录ID")
    private Long id;
    @Schema(description = "下拉显示名称")
    private String label;
}

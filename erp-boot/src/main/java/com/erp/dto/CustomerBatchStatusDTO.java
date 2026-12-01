package com.erp.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** 客户批量启用/停用入参。 */
@Data
public class CustomerBatchStatusDTO {

    @NotEmpty(message = "请先选择要操作的客户")
    private List<Long> ids;

    @NotNull(message = "状态不能为空")
    private Boolean enabled;
}

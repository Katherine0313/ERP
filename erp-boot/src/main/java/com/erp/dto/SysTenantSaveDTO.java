package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/** 租户新增/修改入参。 */
@Data
public class SysTenantSaveDTO {

    @NotBlank(message = "租户编码不能为空")
    @Size(max = 64, message = "租户编码不能超过64个字符")
    private String tenantCode;

    @NotBlank(message = "租户名称不能为空")
    @Size(max = 128, message = "租户名称不能超过128个字符")
    private String tenantName;

    @Size(max = 64, message = "联系人不能超过64个字符")
    private String contactName;

    @Size(max = 20, message = "联系电话不能超过20个字符")
    private String contactPhone;

    /** 用户数上限，0 表示不限 */
    private Integer userLimit;

    private LocalDateTime expireTime;

    private Integer status;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}

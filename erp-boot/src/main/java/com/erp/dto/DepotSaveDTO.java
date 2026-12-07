package com.erp.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 仓库档案新增/修改入参。 */
@Data
public class DepotSaveDTO {

    @NotBlank(message = "仓库编码不能为空")
    @Size(max = 32, message = "仓库编码不能超过32个字符")
    private String depotCode;

    @NotBlank(message = "仓库名称不能为空")
    @Size(max = 64, message = "仓库名称不能超过64个字符")
    private String depotName;

    /** WAREHOUSE 仓库 / STORE 门店 / VIRTUAL 虚拟仓，留空按 WAREHOUSE */
    private String depotType;

    @Size(max = 255, message = "地址不能超过255个字符")
    private String address;

    @Size(max = 64, message = "负责人不能超过64个字符")
    private String principal;

    @Size(max = 32, message = "联系电话不能超过32个字符")
    private String phone;

    /** 设为默认仓；默认仓全库唯一，取消需先把其他仓库设为默认 */
    private Boolean isDefault;

    /** 是否启用，留空表示启用 */
    private Boolean enabled;

    /** 排序：留空自动排到末尾 */
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}

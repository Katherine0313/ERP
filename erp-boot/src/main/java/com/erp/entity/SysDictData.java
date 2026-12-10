package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 字典项，对应 sys_dict_data。 */
@Data
public class SysDictData {

    private Long id;

    /** 所属字典类型 */
    private String dictType;

    /** 显示文本 */
    private String dictLabel;

    /** 实际值 */
    private String dictValue;

    private Integer dictSort;

    private String cssClass;

    /** 列表回显色，如 success/warning */
    private String listClass;

    /** 是否默认选中：1 是 0 否 */
    private Integer isDefault;

    /** 状态：1 正常 0 停用 */
    private Integer status;

    private String remark;

    private String deleteFlag;

    private String deletedToken;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

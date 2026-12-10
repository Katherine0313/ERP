package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 字典项视图。 */
@Data
public class SysDictDataVO {

    private Long id;

    private String dictType;

    private String dictLabel;

    private String dictValue;

    private Integer dictSort;

    private String cssClass;

    private String listClass;

    private Integer isDefault;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;
}

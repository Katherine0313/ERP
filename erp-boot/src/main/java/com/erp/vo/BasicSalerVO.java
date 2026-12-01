package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 销售员列表行与下拉选项。 */
@Data
public class BasicSalerVO {

    private Long id;
    private String name;
    private String mobile;
    private String email;
    private Boolean enabled;
    private Integer sort;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

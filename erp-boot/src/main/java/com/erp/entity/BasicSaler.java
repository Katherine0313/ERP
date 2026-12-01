package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 销售员，对应 basic_saler 表。
 */
@Data
public class BasicSaler {

    private Long id;
    private String name;
    private String mobile;
    private String email;
    private Boolean enabled;
    private Integer sort;
    private String remark;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/** 销售退货详情。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SaleReturnDetailVO extends SaleReturnListVO {

    private Long auditBy;
    private LocalDateTime auditTime;
    private List<SaleReturnItemVO> items;
    private List<SaleReturnFeeVO> fees;
}

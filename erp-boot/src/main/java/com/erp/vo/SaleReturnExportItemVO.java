package com.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** 导出用退货明细行，附带退货单号。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SaleReturnExportItemVO extends SaleReturnItemVO {

    private String returnNo;
}

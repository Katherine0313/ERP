package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.StockBillQueryDTO;
import com.erp.dto.StockBillSaveDTO;
import com.erp.vo.StockBillDetailVO;
import com.erp.vo.StockBillListVO;

/** 库存单据服务：入库单 / 出库单。 */
public interface StockBillService {

    PageResult<StockBillListVO> page(StockBillQueryDTO query);

    StockBillDetailVO detail(Long id);

    Long create(StockBillSaveDTO dto);

    void update(Long id, StockBillSaveDTO dto);

    void delete(Long id);

    /** 审核：入库加库存、出库减库存，写流水并回填成本。 */
    void audit(Long id);

    /** 反审核：写反向流水冲销，恢复草稿状态。 */
    void unaudit(Long id);

    /** 作废：仅草稿。 */
    void voidBill(Long id);
}

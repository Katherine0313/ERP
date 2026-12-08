package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.FinanceBillAuditDTO;
import com.erp.dto.FinanceBillQueryDTO;
import com.erp.dto.FinanceBillSaveDTO;
import com.erp.vo.FinanceBillDetailVO;
import com.erp.vo.FinanceBillListVO;

public interface FinanceBillService {

    PageResult<FinanceBillListVO> page(FinanceBillQueryDTO query);

    FinanceBillDetailVO detail(Long id);

    Long create(FinanceBillSaveDTO dto);

    void update(Long id, FinanceBillSaveDTO dto);

    void delete(Long id);

    void audit(Long id, FinanceBillAuditDTO dto);

    void reverse(Long id);

    void voidBill(Long id);
}

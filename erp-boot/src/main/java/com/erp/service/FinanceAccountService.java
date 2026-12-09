package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.FinanceAccountQueryDTO;
import com.erp.dto.FinanceAccountSaveDTO;
import com.erp.vo.FinanceAccountListVO;

import java.util.List;

/** 财务账户服务。 */
public interface FinanceAccountService {

    PageResult<FinanceAccountListVO> page(FinanceAccountQueryDTO query);

    List<FinanceAccountListVO> list(String accountType, String status);

    FinanceAccountListVO detail(Long id);

    Long create(FinanceAccountSaveDTO dto);

    void update(Long id, FinanceAccountSaveDTO dto);

    void updateStatus(Long id, String status);

    void delete(Long id);
}

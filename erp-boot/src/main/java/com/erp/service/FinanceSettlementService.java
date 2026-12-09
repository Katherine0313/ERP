package com.erp.service;

import com.erp.dto.FinanceSettlementApplyDTO;
import com.erp.dto.SettlementItemDTO;

import java.time.LocalDateTime;
import java.util.List;

/** 应收核销服务。 */
public interface FinanceSettlementService {

    void apply(Long billId, List<SettlementItemDTO> items, LocalDateTime bizDate, String remark);

    void apply(FinanceSettlementApplyDTO dto);

    void reverse(Long settlementId);
}

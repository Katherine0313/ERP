package com.erp.service;

import com.erp.common.exception.BusinessException;
import com.erp.dto.FinanceBillEntryDTO;
import com.erp.dto.FinanceBillSaveDTO;
import com.erp.entity.FinanceAccount;
import com.erp.entity.FinanceBill;
import com.erp.mapper.CustomerMapper;
import com.erp.mapper.FinanceAccountFlowMapper;
import com.erp.mapper.FinanceAccountMapper;
import com.erp.mapper.FinanceBillEntryMapper;
import com.erp.mapper.FinanceBillMapper;
import com.erp.mapper.FinanceInoutItemMapper;
import com.erp.mapper.FinanceSettlementMapper;
import com.erp.service.impl.FinanceBillServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceBillServiceTest {

    @Mock
    private FinanceBillMapper financeBillMapper;
    @Mock
    private FinanceBillEntryMapper financeBillEntryMapper;
    @Mock
    private FinanceAccountFlowMapper financeAccountFlowMapper;
    @Mock
    private FinanceAccountMapper financeAccountMapper;
    @Mock
    private FinanceInoutItemMapper financeInoutItemMapper;
    @Mock
    private FinanceSettlementMapper financeSettlementMapper;
    @Mock
    private CustomerMapper customerMapper;
    @Mock
    private FinanceLedgerService financeLedgerService;
    @Mock
    private FinanceSettlementService financeSettlementService;
    @Mock
    private FinanceNumberService financeNumberService;
    @InjectMocks
    private FinanceBillServiceImpl financeBillService;

    @Test
    void duplicateClientRequestIdShouldReturnOriginalBill() {
        FinanceBill existing = new FinanceBill();
        existing.setId(9L);
        existing.setDeleteFlag("0");
        when(financeBillMapper.selectByClientRequestId("request-1")).thenReturn(existing);

        FinanceBillSaveDTO dto = new FinanceBillSaveDTO();
        dto.setClientRequestId("request-1");

        assertEquals(9L, financeBillService.create(dto));
        verify(financeBillMapper, never()).insert(any());
    }

    @Test
    void transferShouldRejectSameAccountOnBothSides() {
        FinanceAccount account = new FinanceAccount();
        account.setId(1L);
        account.setStatus("1");
        when(financeAccountMapper.selectById(1L)).thenReturn(account);
        FinanceBillSaveDTO dto = new FinanceBillSaveDTO();
        dto.setClientRequestId("request-transfer");
        dto.setBillType("TRANSFER");
        dto.setBizDate(LocalDateTime.of(2026, 1, 2, 3, 4));
        dto.setEntries(List.of(entry(1L, "OUT"), entry(1L, "IN")));

        BusinessException error = assertThrows(BusinessException.class,
                () -> financeBillService.create(dto));

        assertEquals("转出账户与转入账户不能相同", error.getMessage());
        verify(financeBillMapper, never()).insert(any());
    }

    @Test
    void refundAuditShouldRequireSettlements() {
        FinanceBill bill = new FinanceBill();
        bill.setId(8L);
        bill.setStatus("0");
        bill.setBillType("REFUND");
        when(financeBillMapper.selectByIdForUpdate(8L)).thenReturn(bill);

        BusinessException error = assertThrows(BusinessException.class,
                () -> financeBillService.audit(8L, null));

        assertEquals("销售退款必须全部核销待退应收", error.getMessage());
        verify(financeLedgerService, never()).post(any());
    }

    @Test
    void reverseShouldRejectBillWithEffectiveSettlement() {
        FinanceBill bill = new FinanceBill();
        bill.setId(8L);
        bill.setStatus("1");
        when(financeBillMapper.selectByIdForUpdate(8L)).thenReturn(bill);
        when(financeSettlementMapper.countEffectiveByBill(8L)).thenReturn(1);

        BusinessException error = assertThrows(BusinessException.class,
                () -> financeBillService.reverse(8L));

        assertEquals("资金单存在有效核销，请先取消核销", error.getMessage());
        verify(financeLedgerService, never()).reverse(any());
    }

    private FinanceBillEntryDTO entry(Long accountId, String direction) {
        FinanceBillEntryDTO entry = new FinanceBillEntryDTO();
        entry.setAccountId(accountId);
        entry.setDirection(direction);
        entry.setAmount(new BigDecimal("100.00"));
        return entry;
    }
}

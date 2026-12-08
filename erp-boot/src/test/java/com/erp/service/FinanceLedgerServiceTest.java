package com.erp.service;

import com.erp.common.exception.BusinessException;
import com.erp.dto.FinancePostCmd;
import com.erp.dto.FinanceReverseCmd;
import com.erp.entity.FinanceAccount;
import com.erp.entity.FinanceAccountFlow;
import com.erp.mapper.FinanceAccountFlowMapper;
import com.erp.mapper.FinanceAccountMapper;
import com.erp.service.impl.FinanceLedgerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceLedgerServiceTest {

    @Mock
    private FinanceAccountMapper financeAccountMapper;
    @Mock
    private FinanceAccountFlowMapper financeAccountFlowMapper;
    @InjectMocks
    private FinanceLedgerServiceImpl financeLedgerService;

    private FinanceAccount account;

    @BeforeEach
    void setUp() {
        account = new FinanceAccount();
        account.setId(1L);
        account.setAccountName("测试现金");
        account.setBalance(new BigDecimal("10.00"));
        account.setStatus("1");
    }

    @Test
    void postShouldWriteBalanceBeforeAndAfter() {
        when(financeAccountMapper.selectByIdForUpdate(1L)).thenReturn(account);
        when(financeAccountMapper.changeBalance(anyLong(), anyString(), any(), any(), any()))
                .thenReturn(1);

        FinanceAccountFlow flow = financeLedgerService.post(postCmd("IN", "100.005"));

        assertEquals(new BigDecimal("100.01"), flow.getAmount());
        assertEquals(new BigDecimal("10.00"), flow.getBalanceBefore());
        assertEquals(new BigDecimal("110.01"), flow.getBalanceAfter());
        assertEquals("NORMAL", flow.getFlowKind());
        verify(financeAccountFlowMapper).insert(flow);
    }

    @Test
    void postShouldRejectNegativeBalanceBeforeUpdatingAccount() {
        when(financeAccountMapper.selectByIdForUpdate(1L)).thenReturn(account);

        BusinessException error = assertThrows(BusinessException.class,
                () -> financeLedgerService.post(postCmd("OUT", "10.01")));

        assertEquals("账户余额不足：测试现金", error.getMessage());
        verify(financeAccountMapper, never()).changeBalance(anyLong(), anyString(), any(), any(), any());
        verify(financeAccountFlowMapper, never()).insert(any());
    }

    @Test
    void reversingIncomeShouldAlsoRejectNegativeBalance() {
        FinanceAccountFlow original = new FinanceAccountFlow();
        original.setId(9L);
        original.setAccountId(1L);
        original.setBillEntryId(8L);
        original.setSourceType("FINANCE_BILL");
        original.setSourceId(7L);
        original.setSourceNo("SK20260101000001");
        original.setDirection("IN");
        original.setAmount(new BigDecimal("20.00"));
        original.setFlowKind("NORMAL");
        when(financeAccountFlowMapper.selectById(9L)).thenReturn(original);
        when(financeAccountMapper.selectByIdForUpdate(1L)).thenReturn(account);

        FinanceReverseCmd cmd = new FinanceReverseCmd();
        cmd.setOriginalFlowId(9L);
        cmd.setOccurredAt(LocalDateTime.of(2026, 1, 2, 3, 4));
        BusinessException error = assertThrows(BusinessException.class,
                () -> financeLedgerService.reverse(cmd));

        assertEquals("账户余额不足：测试现金", error.getMessage());
        verify(financeAccountFlowMapper, never()).insert(any());
    }

    private FinancePostCmd postCmd(String direction, String amount) {
        FinancePostCmd cmd = new FinancePostCmd();
        cmd.setAccountId(1L);
        cmd.setBillEntryId(8L);
        cmd.setSourceType("FINANCE_BILL");
        cmd.setSourceId(7L);
        cmd.setSourceNo("SK20260101000001");
        cmd.setDirection(direction);
        cmd.setAmount(new BigDecimal(amount));
        cmd.setOccurredAt(LocalDateTime.of(2026, 1, 2, 3, 4));
        return cmd;
    }
}

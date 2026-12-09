package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.FinanceAccountQueryDTO;
import com.erp.dto.FinanceBillQueryDTO;
import com.erp.dto.FinanceInoutItemQueryDTO;
import com.erp.dto.FinanceReceivableQueryDTO;
import com.erp.dto.FinanceAccountSaveDTO;
import com.erp.dto.FinanceInoutItemSaveDTO;
import com.erp.vo.CustomerFinanceStatementVO;
import com.erp.vo.FinanceAccountListVO;
import com.erp.vo.FinanceBillListVO;
import com.erp.vo.FinanceInoutItemListVO;
import com.erp.vo.FinanceReceivableReconciliationVO;
import com.erp.vo.FinanceReceivableVO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 财务查询集成测试。事务内执行并回滚，验证账户、类别、应收、核销、对账 SQL 可执行。
 */
@SpringBootTest
@Transactional
class FinanceQueryIntegrationTest {

    @Resource
    private FinanceAccountService financeAccountService;
    @Resource
    private FinanceInoutItemService financeInoutItemService;
    @Resource
    private FinanceReceivableService financeReceivableService;
    @Resource
    private FinanceBillService financeBillService;
    @Resource
    private FinanceReconciliationService financeReconciliationService;
    @Resource
    private JdbcTemplate jdbcTemplate;

    @Test
    void accountAndInoutItemPagesShouldExecute() {
        FinanceAccountSaveDTO account = new FinanceAccountSaveDTO();
        account.setAccountName("测试账户-" + UUID.randomUUID());
        account.setAccountType("BANK");
        account.setOpeningAmount(BigDecimal.ZERO);
        Long accountId = financeAccountService.create(account);

        FinanceInoutItemSaveDTO item = new FinanceInoutItemSaveDTO();
        item.setItemName("测试费用-" + UUID.randomUUID());
        item.setDirection("OUT");
        Long itemId = financeInoutItemService.create(item);

        PageResult<FinanceAccountListVO> accounts = financeAccountService.page(new FinanceAccountQueryDTO());
        PageResult<FinanceInoutItemListVO> items = financeInoutItemService.page(new FinanceInoutItemQueryDTO());
        assertTrue(accounts.getTotal() >= 1);
        assertTrue(items.getTotal() >= 1);
        assertNotNull(financeAccountService.detail(accountId));
        assertNotNull(financeInoutItemService.detail(itemId));
    }

    @Test
    void emptyReceivableBillAndReconciliationQueriesShouldExecute() {
        PageResult<FinanceReceivableVO> receivables = financeReceivableService.page(new FinanceReceivableQueryDTO());
        PageResult<FinanceBillListVO> bills = financeBillService.page(new FinanceBillQueryDTO());
        List<FinanceReceivableReconciliationVO> diffs = financeReceivableService.reconcile();

        assertNotNull(receivables);
        assertNotNull(bills);
        assertNotNull(diffs);
    }

    @Test
    void customerStatementShouldBuildRunningBalanceFromEvents() {
        Long customerId = jdbcTemplate.queryForObject(
                "SELECT id FROM basic_customer WHERE is_deleted = '0' ORDER BY id LIMIT 1", Long.class);
        String customerName = jdbcTemplate.queryForObject(
                "SELECT name FROM basic_customer WHERE id = ?", String.class, customerId);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        long sourceId = 900000000L + System.nanoTime() % 1000000L;
        String sourceNo = "TEST-ORDER-" + suffix;

        jdbcTemplate.update(
                "INSERT INTO finance_receivable (customer_id, source_type, source_id, source_no, data_origin, "
                        + "order_amount, return_amount, received_amount, refund_amount, receivable_status, version) "
                        + "VALUES (?, 'SALES_ORDER', ?, ?, 'NORMAL', 100, 0, 0, 0, 'ACTIVE', 0)",
                customerId, sourceId, sourceNo);
        jdbcTemplate.update(
                "INSERT INTO sales_return (return_no, source_order_id, source_order_no, customer_id, customer_name, "
                        + "saler_id, saler_name, biz_date, status, total_qty, total_amount, tax_amount, total_tax_amount, "
                        + "discount_amount, fee_amount, final_amount, is_deleted, deleted_token, audit_time) "
                        + "VALUES (?, ?, ?, ?, ?, 0, '测试', NOW(), '1', 0, 20, 0, 0, 0, 0, 20, '0', '0', NOW())",
                "TEST-RETURN-" + suffix, sourceId, sourceNo, customerId, customerName);

        CustomerFinanceStatementVO statement = financeReceivableService.customerStatement(
                customerId, LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));
        assertNotNull(statement.getSummary());
        assertTrue(statement.getRecords().size() >= 2);

        CustomerFinanceStatementVO full = financeReceivableService.customerStatement(customerId, null, null);
        BigDecimal lastBalance = full.getRecords().get(full.getRecords().size() - 1).getBalance();
        assertEquals(0, new BigDecimal("80.00").compareTo(lastBalance));
    }
}

package com.erp.service;

import com.erp.common.exception.BusinessException;
import com.erp.dto.FinanceAccountSaveDTO;
import com.erp.dto.FinanceBillAuditDTO;
import com.erp.dto.FinanceBillEntryDTO;
import com.erp.dto.FinanceBillSaveDTO;
import com.erp.dto.FinanceInoutItemSaveDTO;
import com.erp.dto.SettlementItemDTO;
import com.erp.entity.SaleOrder;
import com.erp.entity.SaleReturn;
import com.erp.vo.FinanceReceivableDetailVO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 财务全链路集成测试。
 *
 * <p>事务内执行并回滚，覆盖：开户 → 销售审核生成应收 → 收款核销 → 退货/作废退货 →
 * 迁移贷方余额退款 → 取消核销 → 资金单冲销 → 转账与其他收支，并校验账户台账与应收核销不变量。
 */
@SpringBootTest
@Transactional
class FinanceFullFlowIntegrationTest {

    @Resource
    private FinanceAccountService accountService;
    @Resource
    private FinanceInoutItemService inoutItemService;
    @Resource
    private FinanceReceivableService receivableService;
    @Resource
    private FinanceBillService billService;
    @Resource
    private FinanceSettlementService settlementService;
    @Resource
    private FinanceReconciliationService reconciliationService;
    @Resource
    private JdbcTemplate jdbc;

    private Long customerId;

    @BeforeEach
    void setUp() {
        customerId = jdbc.queryForObject(
                "SELECT id FROM basic_customer WHERE tenant_id = 0 AND is_deleted = '0' AND enabled = b'1' "
                        + "ORDER BY id LIMIT 1", Long.class);
        assertNotNull(customerId, "测试库缺少启用客户（tenant_id=0）");
    }

    @Test
    void salesReceiptReturnFlowShouldKeepLedgerConsistent() {
        Long accountId = accountService.create(account("测试收款户", "BANK", "0"));

        // 销售审核 → 生成应收 100
        SaleOrder order = saleOrder(customerId, money("100.00"));
        receivableService.onSalesOrderAudit(order);
        Long receivableId = receivableIdBySource(order.getId());
        assertReceivable(receivableId, "100.00", "0.00", "0.00", "0.00", "100.00");

        // 收款单审核并核销 60
        Long receiptId = billService.create(receipt(customerId, accountId, "60.00"));
        billService.audit(receiptId, audit(receivableId, "60.00"));
        assertEquals("1", billStatus(receiptId));
        assertAccountBalance(accountId, "60.00");
        assertReceivable(receivableId, "100.00", "0.00", "60.00", "0.00", "40.00");
        assertEquals(1L, countFlowByBill(receiptId, null));
        assertEquals(1L, countSettlement(receiptId, "APPLY"));

        // 退货审核 40（已收 60 后最多可退 40）→ 余额归零
        SaleReturn ret = saleReturn(order.getId(), money("40.00"));
        receivableService.onSalesReturnAudit(ret);
        assertReceivable(receivableId, "100.00", "40.00", "60.00", "0.00", "0.00");

        // 超过可退金额的退货应被拒绝
        SaleReturn over = saleReturn(order.getId(), money("0.01"));
        BusinessException error = assertThrows(BusinessException.class,
                () -> receivableService.onSalesReturnAudit(over));
        assertTrue(error.getMessage().contains("退货金额超过可退金额"));
        assertReceivable(receivableId, "100.00", "40.00", "60.00", "0.00", "0.00");

        // 作废退货 → 退货累计回退，余额恢复 40
        receivableService.onSalesReturnVoid(ret);
        assertReceivable(receivableId, "100.00", "0.00", "60.00", "0.00", "40.00");

        // 对账不变量
        assertAccountLedgerConsistent(accountId);
        assertReceivableSettlementConsistent(receivableId);
        assertTrue(reconciliationService.accounts().stream()
                .noneMatch(d -> accountId.equals(d.getAccountId())));
    }

    @Test
    void refundAgainstMigratedCreditBalanceShouldSettle() {
        Long accountId = accountService.create(account("退款账户", "BANK", "100.00"));
        Long sourceId = 920000000L + Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1000000L;
        // 迁移导入的贷方余额：已收 110，订单 100 → 应退 10。
        // 先建一张已审核收款单承载迁移资金（不核销），再补一条迁移核销记录使台账一致。
        Long migrationReceipt = billService.create(receipt(customerId, accountId, "110.00"));
        billService.audit(migrationReceipt, null);
        assertAccountBalance(accountId, "210.00");

        jdbc.update(
                "INSERT INTO finance_receivable (customer_id, source_type, source_id, source_no, data_origin, "
                        + "order_amount, return_amount, received_amount, refund_amount, receivable_status, version) "
                        + "VALUES (?, 'SALES_ORDER', ?, ?, 'MIGRATION', 100, 0, 110, 0, 'ACTIVE', 0)",
                customerId, sourceId, "MIGRATE-" + sourceId);
        Long receivableId = receivableIdBySource(sourceId);
        jdbc.update(
                "INSERT INTO finance_settlement (settlement_no, bill_id, receivable_id, customer_id, "
                        + "settle_type, action, amount, biz_date, create_time) "
                        + "VALUES (?, ?, ?, ?, 'RECEIPT', 'APPLY', 110, NOW(), NOW())",
                "MIG-HX-" + sourceId, migrationReceipt, receivableId, customerId);
        assertReceivable(receivableId, "100.00", "0.00", "110.00", "0.00", "-10.00");
        assertReceivableSettlementConsistent(receivableId);

        // 退款单审核并核销退款 10 → 应退清零，账户扣减 10
        Long refundId = billService.create(refund(customerId, accountId, "10.00"));
        billService.audit(refundId, audit(receivableId, "10.00"));
        assertAccountBalance(accountId, "200.00");
        assertReceivable(receivableId, "100.00", "0.00", "110.00", "10.00", "0.00");
        assertEquals(1L, countFlowByBill(refundId, null));
        assertEquals(1L, countSettlement(refundId, "APPLY"));

        assertAccountLedgerConsistent(accountId);
        assertReceivableSettlementConsistent(receivableId);
    }

    @Test
    void cancelSettlementAndBillReverseShouldRestoreBalances() {
        Long accountId = accountService.create(account("测试冲销户", "CASH", "0"));
        SaleOrder order = saleOrder(customerId, money("200.00"));
        receivableService.onSalesOrderAudit(order);
        Long receivableId = receivableIdBySource(order.getId());

        Long receiptId = billService.create(receipt(customerId, accountId, "200.00"));
        billService.audit(receiptId, audit(receivableId, "200.00"));
        assertAccountBalance(accountId, "200.00");
        assertReceivable(receivableId, "200.00", "0.00", "200.00", "0.00", "0.00");

        Long settlementId = jdbc.queryForObject(
                "SELECT id FROM finance_settlement WHERE bill_id = ? AND action = 'APPLY' LIMIT 1",
                Long.class, receiptId);

        // 取消核销：应收恢复未收，账户流水不变
        settlementService.reverse(settlementId);
        assertReceivable(receivableId, "200.00", "0.00", "0.00", "0.00", "200.00");
        assertEquals(1L, countSettlement(receiptId, "APPLY"));
        assertEquals(1L, countSettlement(receiptId, "REVERSE"));
        assertAccountBalance(accountId, "200.00");

        // 冲销资金单：账户余额回到 0，生成反向流水
        billService.reverse(receiptId);
        assertEquals("3", billStatus(receiptId));
        assertAccountBalance(accountId, "0.00");
        assertEquals(1L, countFlowByBill(receiptId, "NORMAL"));
        assertEquals(1L, countFlowByBill(receiptId, "REVERSE"));

        assertAccountLedgerConsistent(accountId);
        assertReceivableSettlementConsistent(receivableId);
    }

    @Test
    void transferAndOtherInoutShouldUpdateBalances() {
        Long from = accountService.create(account("转出户", "BANK", "100.00"));
        Long to = accountService.create(account("转入户", "BANK", "0.00"));
        Long outItem = inoutItemService.create(inoutItem("测试支出", "OUT"));
        Long inItem = inoutItemService.create(inoutItem("测试收入", "IN"));

        Long transfer = billService.create(transfer(from, to, "40.00"));
        billService.audit(transfer, null);
        assertAccountBalance(from, "60.00");
        assertAccountBalance(to, "40.00");
        assertEquals(2L, countFlowByBill(transfer, null));

        Long otherOut = billService.create(otherBill("OTHER_OUT", from, outItem, "20.00"));
        billService.audit(otherOut, null);
        assertAccountBalance(from, "40.00");

        Long otherIn = billService.create(otherBill("OTHER_IN", from, inItem, "10.00"));
        billService.audit(otherIn, null);
        assertAccountBalance(from, "50.00");

        assertAccountLedgerConsistent(from);
        assertAccountLedgerConsistent(to);
    }

    // ------------------------------------------------------------------
    // 构造器
    // ------------------------------------------------------------------

    private FinanceAccountSaveDTO account(String name, String type, String opening) {
        FinanceAccountSaveDTO dto = new FinanceAccountSaveDTO();
        dto.setAccountName(name + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 6));
        dto.setAccountType(type);
        dto.setOpeningAmount(money(opening));
        return dto;
    }

    private FinanceInoutItemSaveDTO inoutItem(String name, String direction) {
        FinanceInoutItemSaveDTO dto = new FinanceInoutItemSaveDTO();
        dto.setItemName(name + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 6));
        dto.setDirection(direction);
        return dto;
    }

    private SaleOrder saleOrder(Long custId, BigDecimal finalAmount) {
        SaleOrder order = new SaleOrder();
        order.setId(910000000L + Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1000000L);
        order.setCustomerId(custId);
        order.setOrderNo("TEST-SO-" + order.getId());
        order.setFinalAmount(finalAmount);
        return order;
    }

    private SaleReturn saleReturn(Long sourceOrderId, BigDecimal finalAmount) {
        SaleReturn ret = new SaleReturn();
        ret.setSourceOrderId(sourceOrderId);
        ret.setFinalAmount(finalAmount);
        return ret;
    }

    private FinanceBillSaveDTO receipt(Long custId, Long accountId, String amount) {
        return customerBill("RECEIPT", custId, List.of(entry(accountId, "IN", amount)));
    }

    private FinanceBillSaveDTO refund(Long custId, Long accountId, String amount) {
        return customerBill("REFUND", custId, List.of(entry(accountId, "OUT", amount)));
    }

    private FinanceBillSaveDTO transfer(Long from, Long to, String amount) {
        FinanceBillSaveDTO dto = baseBill("TRANSFER");
        dto.setEntries(List.of(entry(from, "OUT", amount), entry(to, "IN", amount)));
        return dto;
    }

    private FinanceBillSaveDTO otherBill(String type, Long accountId, Long inoutItemId, String amount) {
        FinanceBillSaveDTO dto = baseBill(type);
        dto.setInoutItemId(inoutItemId);
        String direction = "OTHER_IN".equals(type) ? "IN" : "OUT";
        dto.setEntries(List.of(entry(accountId, direction, amount)));
        return dto;
    }

    private FinanceBillSaveDTO customerBill(String type, Long custId, List<FinanceBillEntryDTO> entries) {
        FinanceBillSaveDTO dto = baseBill(type);
        dto.setCustomerId(custId);
        dto.setEntries(entries);
        return dto;
    }

    private FinanceBillSaveDTO baseBill(String type) {
        FinanceBillSaveDTO dto = new FinanceBillSaveDTO();
        dto.setBillType(type);
        dto.setBizDate(LocalDateTime.now());
        dto.setClientRequestId(type + "-" + UUID.randomUUID());
        return dto;
    }

    private FinanceBillEntryDTO entry(Long accountId, String direction, String amount) {
        FinanceBillEntryDTO e = new FinanceBillEntryDTO();
        e.setAccountId(accountId);
        e.setDirection(direction);
        e.setAmount(money(amount));
        return e;
    }

    private FinanceBillAuditDTO audit(Long receivableId, String amount) {
        SettlementItemDTO item = new SettlementItemDTO();
        item.setReceivableId(receivableId);
        item.setAmount(money(amount));
        FinanceBillAuditDTO dto = new FinanceBillAuditDTO();
        dto.setSettlements(List.of(item));
        return dto;
    }

    // ------------------------------------------------------------------
    // 断言辅助
    // ------------------------------------------------------------------

    private void assertReceivable(Long id, String order, String ret, String received,
                                  String refund, String balance) {
        FinanceReceivableDetailVO detail = receivableService.detail(id);
        assertEquals(0, money(order).compareTo(detail.getOrderAmount()), "orderAmount");
        assertEquals(0, money(ret).compareTo(detail.getReturnAmount()), "returnAmount");
        assertEquals(0, money(received).compareTo(detail.getReceivedAmount()), "receivedAmount");
        assertEquals(0, money(refund).compareTo(detail.getRefundAmount()), "refundAmount");
        assertEquals(0, money(balance).compareTo(detail.getBalance()), "balance");
    }

    private void assertAccountBalance(Long id, String expected) {
        BigDecimal balance = jdbc.queryForObject(
                "SELECT balance FROM finance_account WHERE id = ?", BigDecimal.class, id);
        assertEquals(0, money(expected).compareTo(balance), "account balance");
    }

    /** 校验账户余额 = 期初 + 流水合计，且每笔流水前后余额衔接。 */
    private void assertAccountLedgerConsistent(Long accountId) {
        Long balanceDiff = jdbc.queryForObject(
                "SELECT COUNT(*) FROM ("
                        + "SELECT a.id FROM finance_account a "
                        + "LEFT JOIN finance_account_flow f ON f.account_id = a.id "
                        + "WHERE a.id = ? GROUP BY a.id, a.balance, a.opening_amount "
                        + "HAVING a.balance <> a.opening_amount + COALESCE(SUM("
                        + "CASE WHEN f.direction = 'IN' THEN f.amount ELSE -f.amount END), 0) "
                        + "OR a.balance < 0) t",
                Long.class, accountId);
        assertEquals(0L, balanceDiff, "账户余额与期初加流水合计不一致");

        Long flowDiff = jdbc.queryForObject(
                "SELECT COUNT(*) FROM finance_account_flow f WHERE f.account_id = ? "
                        + "AND (f.amount <= 0 OR f.direction NOT IN ('IN','OUT') "
                        + "OR f.balance_after <> f.balance_before + CASE "
                        + "WHEN f.direction = 'IN' THEN f.amount ELSE -f.amount END)",
                Long.class, accountId);
        assertEquals(0L, flowDiff, "账户流水前后余额不衔接");
    }

    /** 校验 ACTIVE 应收的已收/已退与有效核销合计一致。 */
    private void assertReceivableSettlementConsistent(Long receivableId) {
        Long diff = jdbc.queryForObject(
                "SELECT COUNT(*) FROM ("
                        + "SELECT r.id FROM finance_receivable r "
                        + "LEFT JOIN (SELECT receivable_id, "
                        + "COALESCE(SUM(CASE WHEN settle_type='RECEIPT' AND action='APPLY' THEN amount "
                        + "WHEN settle_type='RECEIPT' AND action='REVERSE' THEN -amount ELSE 0 END),0) AS received_amount, "
                        + "COALESCE(SUM(CASE WHEN settle_type='REFUND' AND action='APPLY' THEN amount "
                        + "WHEN settle_type='REFUND' AND action='REVERSE' THEN -amount ELSE 0 END),0) AS refund_amount "
                        + "FROM finance_settlement GROUP BY receivable_id) s ON s.receivable_id = r.id "
                        + "WHERE r.id = ? AND r.receivable_status = 'ACTIVE' "
                        + "AND (r.received_amount <> COALESCE(s.received_amount,0) "
                        + "OR r.refund_amount <> COALESCE(s.refund_amount,0))) t",
                Long.class, receivableId);
        assertEquals(0L, diff, "应收已收/已退与核销合计不一致");
    }

    private Long receivableIdBySource(Long sourceId) {
        return jdbc.queryForObject(
                "SELECT id FROM finance_receivable WHERE source_type = 'SALES_ORDER' AND source_id = ? LIMIT 1",
                Long.class, sourceId);
    }

    private String billStatus(Long billId) {
        return jdbc.queryForObject("SELECT status FROM finance_bill WHERE id = ?", String.class, billId);
    }

    private long countFlowByBill(Long billId, String flowKind) {
        String sql = "SELECT COUNT(*) FROM finance_account_flow WHERE source_type = 'FINANCE_BILL' AND source_id = ?";
        Long count;
        if (flowKind == null) {
            count = jdbc.queryForObject(sql, Long.class, billId);
        } else {
            count = jdbc.queryForObject(sql + " AND flow_kind = ?", Long.class, billId, flowKind);
        }
        return count == null ? 0 : count;
    }

    private long countSettlement(Long billId, String action) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM finance_settlement WHERE bill_id = ? AND action = ?",
                Long.class, billId, action);
        return count == null ? 0 : count;
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}

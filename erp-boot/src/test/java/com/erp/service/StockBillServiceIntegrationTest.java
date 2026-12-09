package com.erp.service;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.StockBillItemDTO;
import com.erp.dto.StockBillQueryDTO;
import com.erp.dto.StockBillSaveDTO;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.RetailStock;
import com.erp.mapper.StockMapper;
import com.erp.vo.StockBillDetailVO;
import com.erp.vo.StockBillItemVO;
import com.erp.vo.StockBillListVO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 库存单据集成测试。
 *
 * <p>事务内执行并回滚，校验单据状态机、库存增减、成本回填与反向流水。
 */
@SpringBootTest
@Transactional
class StockBillServiceIntegrationTest {

    @Resource
    private StockBillService stockBillService;
    @Resource
    private StockService stockService;
    @Resource
    private StockMapper stockMapper;
    @Resource
    private JdbcTemplate jdbcTemplate;

    private Long depotId;
    private Long skuId;
    private Long productId;
    private Long unitId;
    private BigDecimal ratio;

    @BeforeEach
    void setUp() {
        depotId = jdbcTemplate.queryForObject(
                "SELECT id FROM basic_depot WHERE is_default = b'1' AND is_deleted = '0' LIMIT 1",
                Long.class);
        Object[] row = jdbcTemplate.queryForObject(
                "SELECT sku.id AS sku_id, sku.product_id, psu.unit_id, pu.ratio "
                        + "FROM product_sku sku "
                        + "JOIN product p ON p.id = sku.product_id "
                        + "JOIN product_sku_unit psu ON psu.sku_id = sku.id AND psu.is_deleted = '0' "
                        + "JOIN product_unit pu ON pu.id = psu.unit_id "
                        + "WHERE sku.enabled = b'1' AND p.status = '1' "
                        + "ORDER BY sku.id LIMIT 1",
                (rs, n) -> new Object[]{
                        rs.getLong("sku_id"), rs.getLong("product_id"),
                        rs.getLong("unit_id"), rs.getBigDecimal("ratio")});
        skuId = (Long) row[0];
        productId = (Long) row[1];
        unitId = (Long) row[2];
        ratio = (BigDecimal) row[3];
    }

    @Test
    void inboundAuditShouldIncreaseStockAndBackfillCost() {
        stockService.adjustTo(adjust(0, 0));

        Long id = stockBillService.create(save("PURCHASE_IN", "2", "30"));
        StockBillDetailVO draft = stockBillService.detail(id);
        assertTrue(draft.getBillNo().startsWith("RK"));
        assertEquals("0", draft.getStatus());

        stockBillService.audit(id);

        BigDecimal baseQty = baseQty("2");
        assertEquals(0, stockQty().compareTo(baseQty));
        assertEquals(0, stockAmount().compareTo(new BigDecimal("60")));

        StockBillDetailVO audited = stockBillService.detail(id);
        assertEquals("1", audited.getStatus());
        assertEquals(0, audited.getTotalCostAmount().compareTo(new BigDecimal("60")));
        StockBillItemVO item = audited.getItems().get(0);
        assertEquals(0, item.getCostAmount().compareTo(new BigDecimal("60")));
        assertEquals(0, item.getCostPrice().compareTo(
                new BigDecimal("30").divide(ratio, 4, RoundingMode.HALF_UP)));
        assertEquals(1, countFlow("PURCHASE_IN", id));

        stockBillService.unaudit(id);

        assertEquals(0, stockQty().signum());
        assertEquals(0, stockAmount().signum());
        assertEquals("0", stockBillService.detail(id).getStatus());
        assertEquals(1, countFlow("PURCHASE_IN_REVERSE", id));
        assertEquals(1, countFlow("PURCHASE_IN", id));
    }

    @Test
    void outboundBeyondStockShouldBeRejected() {
        stockService.adjustTo(adjust(1, 10));

        Long id = stockBillService.create(save("OTHER_OUT", "999999", "0"));
        BusinessException error = assertThrows(BusinessException.class,
                () -> stockBillService.audit(id));

        assertTrue(error.getMessage().contains("库存不足"));
        assertEquals("0", stockBillService.detail(id).getStatus());
        assertEquals(0, stockQty().compareTo(new BigDecimal("1")));
        assertEquals(0, countFlow("OTHER_OUT", id));
    }

    @Test
    void outboundAuditShouldCarryAverageCostAndReverseExactly() {
        stockService.adjustTo(adjust(10, 100));

        Long id = stockBillService.create(save("OTHER_OUT", "2", "50"));
        stockBillService.audit(id);

        BigDecimal baseQty = baseQty("2");
        assertEquals(0, stockQty().compareTo(new BigDecimal("10").subtract(baseQty)));
        assertEquals(0, stockAmount().compareTo(
                new BigDecimal("100").subtract(baseQty.multiply(new BigDecimal("10")))));

        StockBillDetailVO audited = stockBillService.detail(id);
        StockBillItemVO item = audited.getItems().get(0);
        assertEquals(0, item.getCostPrice().compareTo(new BigDecimal("10")));
        assertEquals(0, item.getCostAmount().compareTo(baseQty.multiply(new BigDecimal("10"))));
        assertEquals(0, audited.getTotalCostAmount().compareTo(
                baseQty.multiply(new BigDecimal("10"))));

        stockBillService.unaudit(id);
        assertEquals(0, stockQty().compareTo(new BigDecimal("10")));
        assertEquals(0, stockAmount().compareTo(new BigDecimal("100")));
        assertEquals(1, countFlow("OTHER_OUT_REVERSE", id));
    }

    @Test
    void duplicateClientRequestIdShouldReturnSameBill() {
        StockBillSaveDTO dto = save("OTHER_IN", "1", "5");
        String requestId = "test-" + UUID.randomUUID().toString().replace("-", "");
        dto.setClientRequestId(requestId);

        Long first = stockBillService.create(dto);
        Long second = stockBillService.create(dto);

        assertEquals(first, second);
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM stock_bill WHERE client_request_id = ?",
                Long.class, requestId);
        assertEquals(1L, count);
    }

    @Test
    void draftStateMachineShouldBeEnforced() {
        Long id = stockBillService.create(save("OTHER_IN", "1", "5"));

        StockBillSaveDTO changed = save("OTHER_IN", "3", "6");
        changed.setRemark("改过");
        stockBillService.update(id, changed);
        assertEquals("改过", stockBillService.detail(id).getRemark());

        StockBillQueryDTO query = new StockBillQueryDTO();
        query.setBillType("OTHER_IN");
        PageResult<StockBillListVO> page = stockBillService.page(query);
        assertTrue(page.getRecords().stream().anyMatch(row -> row.getId().equals(id)));

        stockBillService.voidBill(id);
        assertEquals("2", stockBillService.detail(id).getStatus());
        assertThrows(BusinessException.class, () -> stockBillService.audit(id));
        assertThrows(BusinessException.class, () -> stockBillService.update(id, changed));

        stockBillService.delete(id);
        assertThrows(BusinessException.class, () -> stockBillService.detail(id));
    }

    private StockBillSaveDTO save(String billType, String qty, String price) {
        StockBillSaveDTO dto = new StockBillSaveDTO();
        dto.setBillType(billType);
        dto.setBizDate(LocalDateTime.now());
        StockBillItemDTO item = new StockBillItemDTO();
        item.setSkuId(skuId);
        item.setUnitId(unitId);
        item.setQty(Long.valueOf(qty));
        item.setPrice(new BigDecimal(price));
        dto.setItems(List.of(item));
        return dto;
    }

    private StockChangeCmd adjust(int qty, int amount) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setProductId(productId);
        cmd.setSkuId(skuId);
        cmd.setTargetQty((long) qty);
        cmd.setTargetAmount(new BigDecimal(amount));
        cmd.setBizType("ADJUST");
        cmd.setBizId(0L);
        cmd.setBizNo("TEST-ADJUST");
        return cmd;
    }

    private BigDecimal baseQty(String qty) {
        return new BigDecimal(qty).multiply(ratio).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal stockQty() {
        RetailStock stock = stockMapper.selectByDepotAndSku(depotId, skuId);
        return stock == null ? BigDecimal.ZERO : BigDecimal.valueOf(stock.getQty());
    }

    private BigDecimal stockAmount() {
        RetailStock stock = stockMapper.selectByDepotAndSku(depotId, skuId);
        return stock == null ? BigDecimal.ZERO : stock.getAmount();
    }

    private long countFlow(String bizType, Long billId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM stock_flow WHERE biz_type = ? AND biz_id = ?",
                Long.class, bizType, billId);
        return count == null ? 0 : count;
    }
}

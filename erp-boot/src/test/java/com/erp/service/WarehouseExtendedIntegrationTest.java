package com.erp.service;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.StockBillItemDTO;
import com.erp.dto.StockBillSaveDTO;
import com.erp.dto.StockChangeCmd;
import com.erp.dto.WarehouseStockFlowQueryDTO;
import com.erp.dto.WarehouseStockPolicyDTO;
import com.erp.dto.WarehouseStockQueryDTO;
import com.erp.entity.RetailStock;
import com.erp.mapper.StockMapper;
import com.erp.vo.StockBillDetailVO;
import com.erp.vo.WarehouseStockVO;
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
 * 仓储批次④/⑤/⑥/⑦集成测试：调拨、盘点、库存查询与销售出库。
 * 事务内执行并回滚，不污染本地库。
 */
@SpringBootTest
@Transactional
class WarehouseExtendedIntegrationTest {

    @Resource
    private StockBillService stockBillService;
    @Resource
    private StockService stockService;
    @Resource
    private WarehouseStockService warehouseStockService;
    @Resource
    private StockMapper stockMapper;
    @Resource
    private JdbcTemplate jdbcTemplate;

    private Long depotId;
    private Long toDepotId;
    private Long skuId;
    private Long productId;
    private Long unitId;

    @BeforeEach
    void setUp() {
        depotId = jdbcTemplate.queryForObject(
                "SELECT id FROM basic_depot WHERE is_default = b'1' AND is_deleted = '0' LIMIT 1",
                Long.class);
        String code = "TEST-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        jdbcTemplate.update("INSERT INTO basic_depot (depot_code, depot_name, enabled, is_deleted, deleted_token) "
                + "VALUES (?, ?, b'1', '0', '0')", code, "测试调入仓");
        toDepotId = jdbcTemplate.queryForObject(
                "SELECT id FROM basic_depot WHERE depot_code = ?", Long.class, code);

        Object[] row = jdbcTemplate.queryForObject(
                "SELECT sku.id, sku.product_id, psu.unit_id FROM product_sku sku "
                        + "JOIN product p ON p.id = sku.product_id "
                        + "JOIN product_sku_unit psu ON psu.sku_id = sku.id AND psu.is_deleted = '0' "
                        + "WHERE sku.enabled = b'1' AND p.status = '1' ORDER BY sku.id LIMIT 1",
                (rs, n) -> new Object[]{rs.getLong(1), rs.getLong(2), rs.getLong(3)});
        skuId = (Long) row[0];
        productId = (Long) row[1];
        unitId = (Long) row[2];
    }

    @Test
    void transferShouldConserveTotalStockAndReverse() {
        adjust(depotId, 10, 100);

        StockBillSaveDTO dto = save("TRANSFER", "2");
        dto.setToDepotId(toDepotId);
        Long id = stockBillService.create(dto);
        assertTrue(stockBillService.detail(id).getBillNo().startsWith("DB"));
        assertThrows(BusinessException.class, () -> {
            StockBillSaveDTO same = save("TRANSFER", "1");
            same.setToDepotId(depotId);
            stockBillService.create(same);
        });

        stockBillService.audit(id);
        assertEquals(0, qty(depotId).compareTo(new BigDecimal("8")));
        assertEquals(0, qty(toDepotId).compareTo(new BigDecimal("2")));
        assertEquals(0, qty(depotId).add(qty(toDepotId)).compareTo(new BigDecimal("10")));
        assertEquals(1, countFlow("TRANSFER_OUT", id));
        assertEquals(1, countFlow("TRANSFER_IN", id));

        stockBillService.unaudit(id);
        assertEquals(0, qty(depotId).compareTo(new BigDecimal("10")));
        assertEquals(0, qty(toDepotId).signum());
        assertEquals(1, countFlow("TRANSFER_OUT_REVERSE", id));
        assertEquals(1, countFlow("TRANSFER_IN_REVERSE", id));
    }

    @Test
    void transferWithoutEnoughSourceStockShouldRollback() {
        adjust(depotId, 1, 10);
        StockBillSaveDTO dto = save("TRANSFER", "5");
        dto.setToDepotId(toDepotId);
        Long id = stockBillService.create(dto);
        BusinessException error = assertThrows(BusinessException.class,
                () -> stockBillService.audit(id));
        assertTrue(error.getMessage().contains("库存不足"));
        assertEquals(0, qty(depotId).compareTo(BigDecimal.ONE));
        assertEquals(0, qty(toDepotId).signum());
        assertEquals("0", stockBillService.detail(id).getStatus());
    }

    @Test
    void checkShouldUseCurrentStockAndReverseExactly() {
        adjust(depotId, 10, 100);

        Long gain = stockBillService.create(saveCheck("12"));
        assertTrue(stockBillService.detail(gain).getBillNo().startsWith("PD"));
        stockBillService.audit(gain);
        assertEquals(0, qty(depotId).compareTo(new BigDecimal("12")));
        assertEquals(1, countFlow("CHECK", gain));
        stockBillService.unaudit(gain);
        assertEquals(0, qty(depotId).compareTo(new BigDecimal("10")));
        assertEquals(1, countFlow("CHECK_REVERSE", gain));

        Long loss = stockBillService.create(saveCheck("7"));
        stockBillService.audit(loss);
        assertEquals(0, qty(depotId).compareTo(new BigDecimal("7")));
        stockBillService.unaudit(loss);
        assertEquals(0, qty(depotId).compareTo(new BigDecimal("10")));
    }

    @Test
    void salesOutShouldUpdateOrderOutStatusAndReverse() {
        adjust(depotId, 20, 200);
        String orderNo = "TEST-SO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        jdbcTemplate.update("INSERT INTO sales_order (order_no, customer_id, saler_id, saler_name, biz_date, "
                        + "status, execute_status, out_status, total_qty, total_amount, is_deleted, deleted_token) "
                        + "VALUES (?, 1, 1, '测试', NOW(), '1', '0', '0', 20, 0, '0', '0')", orderNo);
        Long orderId = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order WHERE order_no = ?", Long.class, orderNo);

        StockBillSaveDTO first = save("SALES_OUT", "8");
        first.setSourceType("SALES_ORDER");
        first.setSourceId(orderId);
        first.setSourceNo(orderNo);
        Long firstId = stockBillService.create(first);
        stockBillService.audit(firstId);
        assertEquals("3", orderStatus(orderId));
        assertEquals(1, countFlow("SALES_OUT", firstId));

        StockBillSaveDTO second = save("SALES_OUT", "12");
        second.setSourceType("SALES_ORDER");
        second.setSourceId(orderId);
        second.setSourceNo(orderNo);
        Long secondId = stockBillService.create(second);
        stockBillService.audit(secondId);
        assertEquals("2", orderStatus(orderId));

        stockBillService.unaudit(secondId);
        assertEquals("3", orderStatus(orderId));
        assertEquals(1, countFlow("SALES_OUT_REVERSE", secondId));
    }

    @Test
    void warehouseStockQueriesShouldWork() {
        adjust(depotId, 8, 80);

        WarehouseStockQueryDTO query = new WarehouseStockQueryDTO();
        query.setDepotId(depotId);
        PageResult<WarehouseStockVO> page = warehouseStockService.page(query);
        assertNotNull(page);
        assertTrue(page.getTotal() > 0);
        assertTrue(!page.getRecords().isEmpty());

        assertNotNull(warehouseStockService.summary());
        assertNotNull(warehouseStockService.snapshot(depotId));
        assertNotNull(warehouseStockService.warning());
        assertNotNull(warehouseStockService.inOutReport(depotId, null, null, null));

        WarehouseStockFlowQueryDTO flowQuery = new WarehouseStockFlowQueryDTO();
        flowQuery.setDepotId(depotId);
        PageResult<?> flows = warehouseStockService.flowPage(flowQuery);
        assertNotNull(flows);

        WarehouseStockPolicyDTO policy = new WarehouseStockPolicyDTO();
        policy.setDepotId(depotId);
        policy.setSkuId(skuId);
        policy.setLowQty(new BigDecimal("10"));
        policy.setHighQty(new BigDecimal("100"));
        warehouseStockService.setPolicy(policy);
        RetailStock stock = stockMapper.selectByDepotAndSku(depotId, skuId);
        assertEquals(0, stock.getLowQty().compareTo(new BigDecimal("10")));
        assertTrue(warehouseStockService.warning().stream()
                .anyMatch(row -> skuId.equals(row.getSkuId())));
    }

    private StockBillSaveDTO save(String billType, String qty) {
        StockBillSaveDTO dto = new StockBillSaveDTO();
        dto.setBillType(billType);
        dto.setBizDate(LocalDateTime.now());
        StockBillItemDTO item = new StockBillItemDTO();
        item.setSkuId(skuId);
        item.setUnitId(unitId);
        item.setQty(new BigDecimal(qty));
        item.setPrice(BigDecimal.ZERO);
        dto.setItems(List.of(item));
        return dto;
    }

    private StockBillSaveDTO saveCheck(String actualQty) {
        StockBillSaveDTO dto = new StockBillSaveDTO();
        dto.setBillType("CHECK");
        dto.setBizDate(LocalDateTime.now());
        StockBillItemDTO item = new StockBillItemDTO();
        item.setSkuId(skuId);
        item.setUnitId(unitId);
        item.setActualQty(new BigDecimal(actualQty));
        dto.setItems(List.of(item));
        return dto;
    }

    private void adjust(Long depotId, int qty, int amount) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setProductId(productId);
        cmd.setSkuId(skuId);
        cmd.setTargetQty(new BigDecimal(qty));
        cmd.setTargetAmount(new BigDecimal(amount));
        cmd.setBizType("ADJUST");
        cmd.setBizId(0L);
        cmd.setBizNo("TEST-ADJUST");
        stockService.adjustTo(cmd);
    }

    private BigDecimal qty(Long depotId) {
        RetailStock stock = stockMapper.selectByDepotAndSku(depotId, skuId);
        return stock == null ? BigDecimal.ZERO : stock.getQty();
    }

    private String orderStatus(Long orderId) {
        return jdbcTemplate.queryForObject(
                "SELECT out_status FROM sales_order WHERE id = ?", String.class, orderId);
    }

    private long countFlow(String bizType, Long billId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM stock_flow WHERE biz_type = ? AND biz_id = ?",
                Long.class, bizType, billId);
        return count == null ? 0 : count;
    }
}

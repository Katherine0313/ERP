package com.erp.service;

import com.erp.common.exception.BusinessException;
import com.erp.dto.StockChangeCmd;
import com.erp.entity.RetailStock;
import com.erp.mapper.StockMapper;
import com.erp.vo.StockChangeResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 库存入口集成测试。
 *
 * <p>全程在事务里跑并回滚，不污染开发库；校验结存、均价与流水三者一致。
 */
@SpringBootTest
@Transactional
class StockServiceIntegrationTest {

    @Resource
    private StockService stockService;
    @Resource
    private StockMapper stockMapper;
    @Resource
    private JdbcTemplate jdbcTemplate;

    private Long depotId;
    private Long skuId;
    private Long productId;
    private String productName;

    @BeforeEach
    void setUp() {
        depotId = jdbcTemplate.queryForObject(
                "SELECT id FROM basic_depot WHERE is_default = b'1' AND is_deleted = '0' LIMIT 1",
                Long.class);
        Long[] sku = jdbcTemplate.queryForObject(
                "SELECT sk.id, sk.product_id FROM product_sku sk ORDER BY sk.id LIMIT 1",
                (rs, rowNum) -> new Long[]{rs.getLong(1), rs.getLong(2)});
        skuId = sku[0];
        productId = sku[1];
        productName = jdbcTemplate.queryForObject(
                "SELECT name FROM product WHERE id = ?", String.class, productId);
        // 统一从 0 结存开始，避免受库里现有数据影响
        stockService.adjustTo(adjust(0, 0));
    }

    @Test
    void increaseShouldRecomputeWeightedAverageCost() {
        stockService.adjustTo(adjust(10, 100));
        StockChangeResult result = stockService.increase(increase(5, new BigDecimal("20")));

        assertEquals(0, result.getQtyAfter().compareTo(new BigDecimal("15")));
        assertEquals(0, result.getAmountAfter().compareTo(new BigDecimal("200")));
        assertEquals(0, result.getAvgCost().compareTo(new BigDecimal("13.3333")));
        assertEquals(0, result.getCostAmount().compareTo(new BigDecimal("100")));
    }

    @Test
    void decreaseShouldCarryCostByCurrentAverage() {
        stockService.adjustTo(adjust(10, 100));
        StockChangeResult result = stockService.decrease(decrease(4, null));

        assertEquals(0, result.getQtyAfter().compareTo(new BigDecimal("6")));
        assertEquals(0, result.getAmountAfter().compareTo(new BigDecimal("60")));
        assertEquals(0, result.getCostPrice().compareTo(new BigDecimal("10")));
        assertEquals(0, result.getCostAmount().compareTo(new BigDecimal("40")));
    }

    @Test
    void decreaseToZeroShouldClearAmountAndAverage() {
        stockService.adjustTo(adjust(3, 10));
        stockService.decrease(decrease(3, null));

        RetailStock stock = stockMapper.selectByDepotAndSku(depotId, skuId);
        assertEquals(0, stock.getQty().signum());
        assertEquals(0, stock.getAmount().signum());
        assertEquals(0, stock.getAvgCost().signum());
    }

    @Test
    void decreaseBeyondStockShouldFail() {
        stockService.adjustTo(adjust(2, 20));
        BusinessException error = assertThrows(BusinessException.class,
                () -> stockService.decrease(decrease(3, null)));
        assertTrue(error.getMessage().contains("库存不足"));

        RetailStock stock = stockMapper.selectByDepotAndSku(depotId, skuId);
        assertEquals(0, stock.getQty().compareTo(new BigDecimal("2")));
    }

    @Test
    void everyChangeShouldWriteOneFlow() {
        long before = flowCount();
        stockService.adjustTo(adjust(1, 5));
        stockService.increase(increase(1, new BigDecimal("5")));
        stockService.decrease(decrease(1, null));
        assertEquals(before + 3, flowCount());
    }

    @Test
    void adjustShouldKeepAverageFromAmountAndQty() {
        StockChangeResult result = stockService.adjustTo(adjust(4, 10));
        assertEquals(0, result.getQtyAfter().compareTo(new BigDecimal("4")));
        assertEquals(0, result.getAvgCost().compareTo(new BigDecimal("2.5")));
    }

    private StockChangeCmd adjust(int qty, int amount) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setProductId(productId);
        cmd.setSkuId(skuId);
        cmd.setProductName(productName);
        cmd.setTargetQty(new BigDecimal(qty));
        cmd.setTargetAmount(new BigDecimal(amount));
        cmd.setBizType("ADJUST");
        cmd.setBizId(0L);
        cmd.setBizNo("TEST-ADJUST");
        return cmd;
    }

    private StockChangeCmd increase(int qty, BigDecimal unitPrice) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setProductId(productId);
        cmd.setSkuId(skuId);
        cmd.setProductName(productName);
        cmd.setBaseQty(new BigDecimal(qty));
        cmd.setUnitPrice(unitPrice);
        cmd.setBizType("OTHER_IN");
        cmd.setBizId(0L);
        cmd.setBizNo("TEST-IN");
        return cmd;
    }

    private StockChangeCmd decrease(int qty, BigDecimal costAmount) {
        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setProductId(productId);
        cmd.setSkuId(skuId);
        cmd.setProductName(productName);
        cmd.setBaseQty(new BigDecimal(qty));
        cmd.setCostAmount(costAmount);
        cmd.setBizType("OTHER_OUT");
        cmd.setBizId(0L);
        cmd.setBizNo("TEST-OUT");
        return cmd;
    }

    private long flowCount() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM stock_flow WHERE depot_id = ? AND sku_id = ?",
                Long.class, depotId, skuId);
        return count == null ? 0 : count;
    }
}

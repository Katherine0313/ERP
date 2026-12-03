package com.erp.integration.ecommerce.service;

import com.erp.dto.SaleOrderFeeDTO;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceOrderItem;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.integration.ecommerce.mapper.SalesExternalEntityMapMapper;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import com.erp.mapper.CustomerChannelMapper;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.SaleOrderMapper;
import com.erp.service.CustomerService;
import com.erp.service.SaleOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class ExternalOrderSyncServiceTest {

    @Mock
    private SalesExternalOrderMapper externalOrderMapper;
    @Mock
    private SalesExternalEntityMapMapper entityMapMapper;
    @Mock
    private ProductSkuMapper productSkuMapper;
    @Mock
    private ProductMapper productMapper;
    @Mock
    private SaleOrderService saleOrderService;
    @Mock
    private SaleOrderMapper saleOrderMapper;
    @Mock
    private CustomerChannelMapper customerChannelMapper;
    @Mock
    private CustomerService customerService;

    private EcommerceIntegrationProperties properties;
    private ExternalOrderSyncService syncService;

    @BeforeEach
    void setUp() {
        properties = new EcommerceIntegrationProperties();
        properties.setSourceSystem("ECOMMERCE");
        properties.setDefaultCustomerId(10L);
        properties.setSalerId(20L);
        properties.setDefaultTaxRate(BigDecimal.ZERO);
        syncService = new ExternalOrderSyncService(properties, externalOrderMapper, entityMapMapper,
                productSkuMapper, productMapper, saleOrderService, saleOrderMapper, customerChannelMapper,
                customerService);
    }

    @Test
    void convertsTaxIncludedOriginalPriceToSixDecimalUntaxedPrice() {
        BigDecimal price = EcommerceOrderAmounts.toUntaxedPrice(
                new BigDecimal("113"), new BigDecimal("13"));
        assertEquals(new BigDecimal("100.000000"), price);
    }

    @Test
    void aggregatesItemInsuranceIntoOrderFee() {
        EcommerceOrder order = paidOrder();
        order.getItems().get(0).setInsuranceFee(new BigDecimal("0.50"));
        order.getItems().get(0).setQuantity(new BigDecimal("2"));

        List<SaleOrderFeeDTO> fees = ExternalOrderSyncService.buildFees(order);

        assertEquals(1, fees.size());
        assertEquals("INSURANCE", fees.get(0).getFeeType());
        assertEquals(0, new BigDecimal("1.00").compareTo(fees.get(0).getAmount()));
        assertEquals("ECOMMERCE", fees.get(0).getSource());
    }

    @Test
    void returnsEmptyFeesWithoutInsurance() {
        assertEquals(0, ExternalOrderSyncService.buildFees(paidOrder()).size());
    }

    @Test
    void skipsSuccessfulDuplicateWithoutTouchingErpOrder() {
        EcommerceOrder order = paidOrder();
        SalesExternalOrder current = currentOrder(EcommerceSyncStatus.SUCCESS);
        current.setErpOrderId(99L);
        when(externalOrderMapper.selectBySourceOrderNoForUpdate("ECOMMERCE", "EC-1"))
                .thenReturn(current);

        EcommerceSyncResult result = syncService.sync(order, "{}", "hash", "biz-hash");

        assertEquals(EcommerceSyncStatus.SUCCESS, result.getSyncStatus());
        assertEquals(99L, result.getErpOrderId());
        verify(saleOrderService, never()).create(any());
        verify(saleOrderMapper, never()).selectById(any());
    }

    private EcommerceOrder paidOrder() {
        EcommerceOrderItem item = new EcommerceOrderItem();
        item.setProductId(100L);
        item.setSkuCode("SKU-1");
        item.setOriginalPrice(new BigDecimal("10"));
        item.setQuantity(BigDecimal.ONE);

        EcommerceOrder order = new EcommerceOrder();
        order.setId(1L);
        order.setOrderNo("EC-1");
        order.setUserId(200L);
        order.setOrderStatus(3);
        order.setPayAt(LocalDateTime.of(2026, 1, 2, 3, 4));
        order.setPayAmount(new BigDecimal("10"));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setItems(List.of(item));
        return order;
    }

    private SalesExternalOrder currentOrder(String status) {
        SalesExternalOrder current = new SalesExternalOrder();
        current.setId(8L);
        current.setSourceOrderNo("EC-1");
        current.setSyncStatus(status);
        return current;
    }
}

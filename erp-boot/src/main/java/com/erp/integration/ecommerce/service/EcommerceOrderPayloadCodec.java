package com.erp.integration.ecommerce.service;

import com.erp.integration.ecommerce.client.EcommerceIntegrationException;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceOrderItem;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class EcommerceOrderPayloadCodec {

    private final ObjectMapper objectMapper;

    public EcommerceOrderPayloadCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String serialize(EcommerceOrder order) {
        try {
            return objectMapper.writeValueAsString(order);
        } catch (Exception e) {
            throw new EcommerceIntegrationException("电商订单报文序列化失败", e);
        }
    }

    public EcommerceOrder deserialize(String rawPayload) {
        try {
            return objectMapper.readValue(rawPayload, EcommerceOrder.class);
        } catch (Exception e) {
            throw new EcommerceIntegrationException("电商订单重试报文解析失败", e);
        }
    }

    public String hash(String rawPayload) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256不可用", e);
        }
    }

    /**
     * 业务哈希：只包含会影响 ERP 销售订单的字段，忽略收货地址、备注等变化。
     */
    public String businessHash(EcommerceOrder order) {
        try {
            Map<String, Object> canonical = new LinkedHashMap<>();
            canonical.put("orderNo", order.getOrderNo() == null ? null : order.getOrderNo().trim());
            canonical.put("status", order.getOrderStatus());
            canonical.put("payAmount", normalize(order.getPayAmount()));
            canonical.put("discountAmount", normalize(order.getDiscountAmount()));
            List<Map<String, Object>> items = new ArrayList<>();
            if (order.getItems() != null) {
                for (EcommerceOrderItem item : order.getItems()) {
                    Map<String, Object> value = new LinkedHashMap<>();
                    value.put("productId", item.getProductId());
                    value.put("skuCode", item.getSkuCode());
                    value.put("quantity", normalize(item.getQuantity()));
                    value.put("originalPrice", normalize(item.getOriginalPrice()));
                    value.put("insuranceFee", normalize(item.getInsuranceFee()));
                    value.put("afterSaleStatus", item.getAfterSaleStatus());
                    items.add(value);
                }
            }
            canonical.put("items", items);
            return hash(objectMapper.writeValueAsString(canonical));
        } catch (Exception e) {
            throw new EcommerceIntegrationException("电商订单业务哈希计算失败", e);
        }
    }

    private static String normalize(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}

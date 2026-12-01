package com.erp.integration.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class EcommerceOrderAmounts {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private EcommerceOrderAmounts() {
    }

    public static BigDecimal toUntaxedPrice(BigDecimal originalPrice, BigDecimal taxRate) {
        BigDecimal divisor = BigDecimal.ONE.add(taxRate.divide(HUNDRED, 8, RoundingMode.HALF_UP));
        return originalPrice.divide(divisor, 6, RoundingMode.HALF_UP);
    }
}

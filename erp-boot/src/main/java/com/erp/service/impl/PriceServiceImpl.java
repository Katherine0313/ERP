package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.entity.Customer;
import com.erp.entity.Product;
import com.erp.entity.ProductPrice;
import com.erp.entity.ProductSku;
import com.erp.mapper.CustomerMapper;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductPriceMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.service.PriceService;
import com.erp.vo.SalePriceVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PriceServiceImpl implements PriceService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Resource
    private CustomerMapper customerMapper;
    @Resource
    private ProductMapper productMapper;
    @Resource
    private ProductSkuMapper productSkuMapper;
    @Resource
    private ProductPriceMapper productPriceMapper;

    @Override
    public SalePriceVO suggestPrice(Long customerId, Long skuId, Long unitId) {
        return resolvePrice(customerId, skuId, unitId, null, null);
    }

    @Override
    public SalePriceVO resolvePrice(Long customerId, Long skuId, Long unitId,
                                    BigDecimal price, BigDecimal taxRate) {
        Customer customer = getCustomer(customerId);
        ProductSku sku = getSku(skuId);
        Product product = productMapper.selectById(sku.getProductId());
        if (product == null) {
            throw badRequest("商品不存在或已删除");
        }
        if (!"1".equals(product.getStatus())) {
            throw badRequest("商品未启用：" + product.getName());
        }
        if (Boolean.FALSE.equals(sku.getEnabled())) {
            throw badRequest("SKU 已停用");
        }

        Long effectiveUnitId = unitId;
        if (effectiveUnitId == null || effectiveUnitId == 0L) {
            effectiveUnitId = product.getUnitId() == null ? 0L : product.getUnitId();
        }

        BigDecimal effectiveTaxRate = taxRate;
        if (effectiveTaxRate == null) {
            effectiveTaxRate = customer.getTaxRate();
        }
        if (effectiveTaxRate == null) {
            effectiveTaxRate = BigDecimal.ZERO;
        }
        checkTaxRate(effectiveTaxRate);

        SalePriceVO vo = new SalePriceVO();
        vo.setSkuId(skuId);
        vo.setUnitId(effectiveUnitId);

        if (price != null) {
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest("单价不能为负数");
            }
            vo.setPrice(price.setScale(6, RoundingMode.HALF_UP));
            vo.setTaxRate(effectiveTaxRate);
            vo.setIncludeTax("0");
            vo.setPriceType("manual");
            return vo;
        }

        ProductPrice productPrice = productPriceMapper.selectSalePrice(
                skuId, effectiveUnitId, customerId, customer.getCustomerLevel());
        if (productPrice == null) {
            throw badRequest("未找到商品售价，请手工输入单价");
        }

        if (taxRate != null) {
            effectiveTaxRate = taxRate;
        } else if (productPrice.getTaxRate() != null) {
            effectiveTaxRate = productPrice.getTaxRate();
        }
        checkTaxRate(effectiveTaxRate);

        String includeTax = productPrice.getIncludeTax() == null ? "0" : productPrice.getIncludeTax();
        BigDecimal noTaxPrice = productPrice.getPrice();
        if ("1".equals(includeTax)) {
            BigDecimal divisor = BigDecimal.ONE.add(effectiveTaxRate.divide(HUNDRED, 8, RoundingMode.HALF_UP));
            noTaxPrice = noTaxPrice.divide(divisor, 6, RoundingMode.HALF_UP);
        } else {
            noTaxPrice = noTaxPrice.setScale(6, RoundingMode.HALF_UP);
        }

        vo.setPrice(noTaxPrice);
        vo.setTaxRate(effectiveTaxRate);
        vo.setIncludeTax(includeTax);
        vo.setPriceType(productPrice.getPriceType());
        return vo;
    }

    private Customer getCustomer(Long customerId) {
        if (customerId == null) {
            throw badRequest("客户不能为空");
        }
        Customer customer = customerMapper.selectById(0L, customerId);
        if (customer == null) {
            throw badRequest("客户不存在或已删除");
        }
        if (Boolean.FALSE.equals(customer.getEnabled())) {
            throw badRequest("客户已停用");
        }
        return customer;
    }

    private ProductSku getSku(Long skuId) {
        if (skuId == null) {
            throw badRequest("SKU 不能为空");
        }
        ProductSku sku = productSkuMapper.selectById(skuId);
        if (sku == null) {
            throw badRequest("SKU 不存在或已删除");
        }
        return sku;
    }

    private void checkTaxRate(BigDecimal taxRate) {
        if (taxRate.compareTo(BigDecimal.ZERO) < 0 || taxRate.compareTo(HUNDRED) > 0) {
            throw badRequest("税率必须在 0 到 100 之间");
        }
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }
}

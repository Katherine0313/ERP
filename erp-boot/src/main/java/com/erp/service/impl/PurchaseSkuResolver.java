package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.entity.Product;
import com.erp.entity.ProductSku;
import com.erp.entity.ProductUnit;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductSkuAttributeRelMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.ProductSkuUnitMapper;
import com.erp.mapper.ProductUnitMapper;
import com.erp.vo.ProductSkuAttributeVO;
import com.erp.vo.ProductSkuUnitVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 采购单据的商品快照解析。
 *
 * <p>请购单、采购订单、采购入库、采购退货四张单据的明细快照字段完全一致，
 * 统一在这里校验 SKU/商品状态与单位换算，避免四份复制逻辑。
 */
@Component
public class PurchaseSkuResolver {

    @Resource
    private ProductMapper productMapper;
    @Resource
    private ProductSkuMapper productSkuMapper;
    @Resource
    private ProductSkuUnitMapper productSkuUnitMapper;
    @Resource
    private ProductUnitMapper productUnitMapper;
    @Resource
    private ProductSkuAttributeRelMapper productSkuAttributeRelMapper;

    public SkuSnapshot resolve(Long skuId, Long unitId) {
        if (skuId == null) {
            throw badRequest("商品不能为空");
        }
        if (unitId == null) {
            throw badRequest("单位不能为空");
        }
        ProductSku sku = productSkuMapper.selectById(skuId);
        if (sku == null) {
            throw badRequest("SKU 不存在或已删除");
        }
        if (Boolean.FALSE.equals(sku.getEnabled())) {
            throw badRequest("SKU 已停用：" + sku.getSkuCode());
        }
        Product product = productMapper.selectById(sku.getProductId());
        if (product == null) {
            throw badRequest("商品不存在或已删除");
        }
        if (!"1".equals(product.getStatus())) {
            throw badRequest("商品 " + product.getName() + " 已停售");
        }
        UnitInfo unit = resolveUnit(product, sku, unitId);
        return new SkuSnapshot(product.getId(), sku.getId(), sku.getSkuCode(), sku.getBarCode(),
                product.getName(), buildSpecText(sku.getId()), unitId, unit.name, unit.ratio);
    }

    private UnitInfo resolveUnit(Product product, ProductSku sku, Long unitId) {
        List<ProductSkuUnitVO> units = productSkuUnitMapper.selectBySkuId(sku.getId());
        for (ProductSkuUnitVO unit : units) {
            if (Objects.equals(unit.getUnitId(), unitId)) {
                if (unit.getRatio() == null || unit.getRatio() <= 0) {
                    throw badRequest("单位换算比例无效：" + unit.getUnitName());
                }
                return new UnitInfo(unit.getUnitName(), unit.getRatio());
            }
        }
        if (Objects.equals(product.getUnitId(), unitId)) {
            ProductUnit unit = productUnitMapper.selectById(unitId);
            if (unit == null) {
                throw badRequest("单位不存在或已删除");
            }
            if (unit.getRatio() == null || unit.getRatio() <= 0) {
                throw badRequest("单位换算比例无效：" + unit.getName());
            }
            return new UnitInfo(unit.getName(), unit.getRatio());
        }
        throw badRequest("商品 " + product.getName() + " 不支持该单位");
    }

    private String buildSpecText(Long skuId) {
        List<ProductSkuAttributeVO> attributes = productSkuAttributeRelMapper.selectBySkuId(skuId);
        if (attributes == null || attributes.isEmpty()) {
            return null;
        }
        String text = attributes.stream()
                .map(ProductSkuAttributeVO::getValueName)
                .filter(Objects::nonNull)
                .reduce((a, b) -> a + "/" + b)
                .orElse("");
        return text.isEmpty() ? null : text;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    /** 商品与单位换算快照，供各单据明细复制。 */
    public record SkuSnapshot(Long productId, Long skuId, String skuCode, String barCode,
                              String productName, String specText,
                              Long unitId, String unitName, int ratio) {
    }

    private record UnitInfo(String name, int ratio) {
    }
}

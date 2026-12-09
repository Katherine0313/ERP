package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.RetailOrderItemDTO;
import com.erp.dto.RetailOrderQueryDTO;
import com.erp.dto.RetailOrderSaveDTO;
import com.erp.entity.Admin;
import com.erp.entity.BasicSaler;
import com.erp.entity.Customer;
import com.erp.entity.Product;
import com.erp.entity.ProductSku;
import com.erp.entity.ProductUnit;
import com.erp.entity.RetailOperationLog;
import com.erp.entity.RetailOrder;
import com.erp.entity.RetailOrderItem;
import com.erp.mapper.AdminMapper;
import com.erp.mapper.BasicSalerMapper;
import com.erp.mapper.CustomerMapper;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductSkuAttributeRelMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.ProductSkuUnitMapper;
import com.erp.mapper.ProductUnitMapper;
import com.erp.mapper.RetailOperationLogMapper;
import com.erp.mapper.RetailOrderItemMapper;
import com.erp.mapper.RetailOrderMapper;
import com.erp.service.DepotService;
import com.erp.service.RetailOrderService;
import com.erp.service.RetailStockService;
import com.erp.vo.ProductSkuAttributeVO;
import com.erp.vo.ProductSkuUnitVO;
import com.erp.vo.RetailOrderDetailVO;
import com.erp.vo.RetailOrderItemVO;
import com.erp.vo.RetailOrderListVO;
import com.erp.vo.RetailSkuOptionVO;
import com.erp.vo.RetailStockVO;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class RetailOrderServiceImpl implements RetailOrderService {

    private static final String BIZ_TYPE = "retail_order";
    private static final String ORDER_PREFIX = "LSXS";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Resource
    private RetailOrderMapper retailOrderMapper;
    @Resource
    private RetailOrderItemMapper retailOrderItemMapper;
    @Resource
    private RetailStockService retailStockService;
    @Resource
    private DepotService depotService;
    @Resource
    private BasicSalerMapper basicSalerMapper;
    @Resource
    private CustomerMapper customerMapper;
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
    @Resource
    private AdminMapper adminMapper;
    @Resource
    private RetailOperationLogMapper retailOperationLogMapper;

    @Override
    public PageResult<RetailOrderListVO> page(RetailOrderQueryDTO query) {
        RetailOrderQueryDTO q = query == null ? new RetailOrderQueryDTO() : query;
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        if (q.getBizDateStart() != null && q.getBizDateEnd() != null
                && q.getBizDateStart().isAfter(q.getBizDateEnd())) {
            throw badRequest("开始日期不能晚于结束日期");
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1
                ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);

        long total = retailOrderMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<RetailOrderListVO> records = retailOrderMapper.selectPage(
                q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public RetailOrderDetailVO detail(Long id) {
        RetailOrder order = getExisting(id);
        RetailOrderDetailVO vo = new RetailOrderDetailVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setBizDate(order.getBizDate());
        vo.setDepotId(order.getDepotId());
        vo.setSalerId(order.getSalerId());
        vo.setSalerName(order.getSalerName());
        vo.setCustomerId(order.getCustomerId());
        vo.setCustomerName(order.getCustomerName());
        vo.setChannel(order.getChannel());
        vo.setPayMethod(order.getPayMethod());
        vo.setTransactionNo(order.getTransactionNo());
        vo.setTotalQty(order.getTotalQty());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setReceivableAmount(order.getReceivableAmount());
        vo.setPaidAmount(order.getPaidAmount());
        vo.setChangeAmount(order.getChangeAmount());
        vo.setStatus(order.getStatus());
        vo.setAuditBy(order.getAuditBy());
        vo.setAuditTime(order.getAuditTime());
        vo.setRemark(order.getRemark());
        vo.setClientRequestId(order.getClientRequestId());
        vo.setCreateTime(order.getCreateTime());
        vo.setItems(retailOrderItemMapper.selectByOrderId(id));
        vo.setPriceChangeLogs(retailOperationLogMapper.selectPriceChanges(id));
        return vo;
    }

    @Override
    @Transactional
    public Long create(RetailOrderSaveDTO dto) {
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            RetailOrder existing = retailOrderMapper.selectByClientRequestId(requestId);
            if (existing != null) {
                return existing.getId();
            }
        }
        BasicSaler saler = getSaler(dto.getSalerId());
        LocalDateTime now = LocalDateTime.now();
        List<RetailOperationLog> priceLogs = new ArrayList<>();
        List<RetailOrderItem> items = buildItems(dto.getItems(), now, priceLogs);
        RetailOrder order = buildOrder(dto, saler, items, now);
        order.setOrderNo(nextOrderNo());
        order.setStatus("0");
        order.setDepotId(depotService.resolveDepotId(null));
        order.setClientRequestId(requestId);
        order.setCreatedBy(currentUserId());
        order.setUpdatedBy(currentUserId());
        order.setCreateTime(now);
        order.setUpdateTime(now);

        try {
            retailOrderMapper.insert(order);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                RetailOrder existing = retailOrderMapper.selectByClientRequestId(requestId);
                if (existing != null) {
                    return existing.getId();
                }
            }
            throw ex;
        }

        for (RetailOrderItem item : items) {
            item.setOrderId(order.getId());
        }
        retailOrderItemMapper.batchInsert(items);
        savePriceLogs(order.getId(), priceLogs, now);

        return order.getId();
    }

    @Override
    @Transactional
    public void update(Long id, RetailOrderSaveDTO dto) {
        RetailOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿单据可以修改");
        }
        BasicSaler saler = getSaler(dto.getSalerId());
        LocalDateTime now = LocalDateTime.now();
        List<RetailOperationLog> priceLogs = new ArrayList<>();
        List<RetailOrderItem> items = buildItems(dto.getItems(), now, priceLogs);
        RetailOrder order = buildOrder(dto, saler, items, now);
        order.setId(id);
        order.setOrderNo(existing.getOrderNo());
        order.setDepotId(existing.getDepotId());
        if (retailOrderMapper.update(order) == 0) {
            throw conflict("单据已审核或已作废，请刷新后重试");
        }
        retailOrderItemMapper.markDeletedByOrderId(id, currentUserId(), now);
        for (RetailOrderItem item : items) {
            item.setOrderId(id);
        }
        retailOrderItemMapper.batchInsert(items);
        retailOperationLogMapper.deleteByOrderId(id);
        savePriceLogs(id, priceLogs, now);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        RetailOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿单据可以删除");
        }
        LocalDateTime now = LocalDateTime.now();
        String token = java.util.UUID.randomUUID().toString().replace("-", "");
        if (retailOrderMapper.softDelete(id, token, currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
        retailOrderItemMapper.markDeletedByOrderId(id, currentUserId(), now);
    }

    @Override
    @Transactional
    public void audit(Long id) {
        RetailOrder order = retailOrderMapper.selectByIdForUpdate(id);
        if (order == null || !"0".equals(order.getStatus())) {
            throw badRequest("单据已审核，请勿重复操作");
        }
        List<RetailOrderItem> items = retailOrderItemMapper.selectEntitiesByOrderId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        LocalDateTime now = LocalDateTime.now();
        retailStockService.deduct(order, items, now);
        if (retailOrderMapper.updateStatus(id, "0", "1", currentUserId(), now,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void unaudit(Long id) {
        RetailOrder order = retailOrderMapper.selectByIdForUpdate(id);
        if (order == null || !"1".equals(order.getStatus())) {
            throw badRequest("只有已审核单据可以反审核");
        }
        List<RetailOrderItem> items = retailOrderItemMapper.selectEntitiesByOrderId(id);
        if (items.isEmpty()) {
            throw badRequest("单据没有商品明细");
        }
        LocalDateTime now = LocalDateTime.now();
        retailStockService.restore(order, items, now);
        if (retailOrderMapper.updateStatus(id, "1", "0", null, null,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void voidBill(Long id) {
        RetailOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿单据可以作废");
        }
        LocalDateTime now = LocalDateTime.now();
        if (retailOrderMapper.updateStatus(id, "0", "2", null, null,
                currentUserId(), now) == 0) {
            throw conflict("单据状态已变更，请刷新后重试");
        }
    }

    @Override
    public List<RetailSkuOptionVO> searchSkuOptions(String keyword) {
        String kw = trimToNull(keyword);
        if (kw == null) {
            return List.of();
        }
        List<RetailSkuOptionVO> options = retailOrderMapper.searchSkuOptions(kw, depotService.resolveDepotId(null), 20);
        for (RetailSkuOptionVO option : options) {
            option.setSpecText(buildSpecText(option.getSkuId()));
            List<ProductSkuUnitVO> units = productSkuUnitMapper.selectBySkuId(option.getSkuId());
            option.setUnits(units);
            ProductSkuUnitVO picked = null;
            for (ProductSkuUnitVO unit : units) {
                if (picked == null || "1".equals(unit.getDefaultFlag())) {
                    picked = unit;
                }
                if ("1".equals(unit.getDefaultFlag())) {
                    break;
                }
            }
            if (picked != null) {
                option.setUnitId(picked.getUnitId());
                option.setUnitName(picked.getUnitName());
                option.setRatio(picked.getRatio());
            } else {
                fillDefaultUnit(option);
            }
        }
        return options;
    }

    @Override
    public RetailStockVO getStock(Long skuId, Long depotId) {
        if (skuId == null) {
            throw badRequest("SKU 不能为空");
        }
        return retailStockService.getStock(depotService.resolveDepotId(depotId), skuId);
    }

    private void fillDefaultUnit(RetailSkuOptionVO option) {
        Product product = productMapper.selectById(option.getProductId());
        if (product == null || product.getUnitId() == null) {
            return;
        }
        ProductUnit unit = productUnitMapper.selectById(product.getUnitId());
        if (unit == null) {
            return;
        }
        option.setUnitId(unit.getId());
        option.setUnitName(unit.getName());
        option.setRatio(unit.getRatio() == null ? 1 : unit.getRatio());
    }

    private List<RetailOrderItem> buildItems(List<RetailOrderItemDTO> dtos, LocalDateTime now,
                                             List<RetailOperationLog> priceLogs) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加商品");
        }
        List<RetailOrderItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (RetailOrderItemDTO dto : dtos) {
            if (dto.getSkuId() == null) {
                throw badRequest("商品不能为空");
            }
            ProductSku sku = productSkuMapper.selectById(dto.getSkuId());
            if (sku == null) {
                throw badRequest("商品不存在或已删除");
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
            if (dto.getUnitId() == null) {
                throw badRequest("单位不能为空");
            }
            UnitInfo unit = resolveUnit(product, sku, dto.getUnitId());

            BigDecimal qty = toBigDecimal(dto.getQty());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest(product.getName() + " 数量必须大于 0");
            }
            qty = qty.setScale(4, RoundingMode.HALF_UP);

            BigDecimal systemPrice = retailOrderMapper.selectRetailPrice(sku.getId(), dto.getUnitId());
            BigDecimal price = dto.getPrice();
            if (price == null) {
                price = systemPrice;
            }
            if (price == null) {
                throw badRequest(product.getName() + " 未设置零售价，请填写单价");
            }
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest(product.getName() + " 单价不能为负");
            }
            price = price.setScale(6, RoundingMode.HALF_UP);

            // 改价：与系统零售价不一致时必须具备改价权限，并留痕
            if (systemPrice != null) {
                BigDecimal originPrice = systemPrice.setScale(6, RoundingMode.HALF_UP);
                if (price.compareTo(originPrice) != 0) {
                    requirePricePermission(product.getName());
                    priceLogs.add(buildPriceLog(sku.getId(), originPrice, price, now));
                }
            }

            BigDecimal discount = dto.getDiscountAmount() == null
                    ? BigDecimal.ZERO : dto.getDiscountAmount();
            if (discount.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest(product.getName() + " 优惠金额不能为负数");
            }
            discount = discount.setScale(6, RoundingMode.HALF_UP);

            BigDecimal gross = qty.multiply(price).setScale(6, RoundingMode.HALF_UP);
            if (discount.compareTo(gross) > 0) {
                throw badRequest(product.getName() + " 优惠金额不能超过行金额");
            }
            BigDecimal amount = gross.subtract(discount).setScale(6, RoundingMode.HALF_UP);
            BigDecimal baseQty = qty.multiply(unit.ratio).setScale(4, RoundingMode.HALF_UP);

            RetailOrderItem item = new RetailOrderItem();
            item.setLineNo(lineNo++);
            item.setProductId(product.getId());
            item.setSkuId(sku.getId());
            item.setSkuCode(sku.getSkuCode());
            item.setBarCode(sku.getBarCode());
            item.setProductName(product.getName());
            item.setSpecText(buildSpecText(sku.getId()));
            item.setUnitId(dto.getUnitId());
            item.setUnitName(unit.name);
            item.setRatio(unit.ratio.intValueExact());
            item.setQty(qty.longValueExact());
            item.setBaseQty(baseQty.longValueExact());
            item.setPrice(price);
            item.setAmount(amount);
            item.setDiscountAmount(discount);
            item.setRemark(trimToNull(dto.getRemark()));
            item.setDeleteFlag("0");
            item.setCreatedBy(currentUserId());
            item.setUpdatedBy(currentUserId());
            item.setCreateTime(now);
            item.setUpdateTime(now);
            items.add(item);
        }
        return items;
    }

    /** 客户选填：散客不建档，选了就把客户名快照到单据上。 */
    private void applyCustomer(RetailOrder order, Long customerId) {
        if (customerId == null) {
            order.setCustomerId(null);
            order.setCustomerName(null);
            return;
        }
        Customer customer = customerMapper.selectById(0L, customerId);
        if (customer == null) {
            throw badRequest("客户不存在或已删除");
        }
        order.setCustomerId(customer.getId());
        order.setCustomerName(customer.getName());
    }

    private RetailOrder buildOrder(RetailOrderSaveDTO dto, BasicSaler saler,
                                   List<RetailOrderItem> items, LocalDateTime now) {
        RetailOrder order = new RetailOrder();
        order.setBizDate(dto.getBizDate());
        order.setSalerId(saler.getId());
        order.setSalerName(saler.getName());
        applyCustomer(order, dto.getCustomerId());
        order.setChannel("POS");
        order.setRemark(trimToNull(dto.getRemark()));
        order.setCreatedBy(currentUserId());
        order.setUpdatedBy(currentUserId());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        applyTotals(order, dto, items);
        return order;
    }

    private void applyTotals(RetailOrder order, RetailOrderSaveDTO dto,
                             List<RetailOrderItem> items) {
        long totalQty = 0L;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (RetailOrderItem item : items) {
            totalQty += zeroIfNull(item.getBaseQty());
            totalAmount = totalAmount.add(item.getAmount());
        }
        totalAmount = totalAmount.setScale(6, RoundingMode.HALF_UP);

        BigDecimal discount = dto.getDiscountAmount() == null
                ? BigDecimal.ZERO : dto.getDiscountAmount();
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            throw badRequest("优惠金额不能为负数");
        }
        discount = discount.setScale(6, RoundingMode.HALF_UP);
        if (discount.compareTo(totalAmount) > 0) {
            throw badRequest("优惠金额不能超过商品金额");
        }

        String payMethod = normalizePayMethod(dto.getPayMethod());
        String transactionNo = trimToNull(dto.getTransactionNo());
        if (("WECHAT".equals(payMethod) || "ALIPAY".equals(payMethod)) && transactionNo == null) {
            throw badRequest("非现金支付必须填写第三方流水号");
        }

        BigDecimal receivable = totalAmount.subtract(discount).setScale(6, RoundingMode.HALF_UP);
        BigDecimal paid;
        BigDecimal change;
        if ("CASH".equals(payMethod)) {
            paid = dto.getPaidAmount() == null
                    ? receivable : dto.getPaidAmount().setScale(6, RoundingMode.HALF_UP);
            if (paid.compareTo(receivable) < 0) {
                throw badRequest("实收金额不能小于应收金额");
            }
            change = paid.subtract(receivable).setScale(6, RoundingMode.HALF_UP);
        } else {
            if (dto.getPaidAmount() != null
                    && dto.getPaidAmount().compareTo(receivable) != 0) {
                throw badRequest("非现金支付必须全额实收");
            }
            paid = receivable;
            change = BigDecimal.ZERO.setScale(6, RoundingMode.HALF_UP);
        }

        order.setPayMethod(payMethod);
        order.setTransactionNo(transactionNo);
        order.setTotalQty(totalQty);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discount);
        order.setReceivableAmount(receivable);
        order.setPaidAmount(paid);
        order.setChangeAmount(change);
    }

    private String normalizePayMethod(String payMethod) {
        if (payMethod == null || payMethod.trim().isEmpty()) {
            return "CASH";
        }
        String value = payMethod.trim().toUpperCase();
        if (!"CASH".equals(value) && !"WECHAT".equals(value)
                && !"ALIPAY".equals(value) && !"CARD".equals(value)) {
            throw badRequest("收款方式只能是 CASH/WECHAT/ALIPAY/CARD");
        }
        return value;
    }

    private UnitInfo resolveUnit(Product product, ProductSku sku, Long unitId) {
        List<ProductSkuUnitVO> units = productSkuUnitMapper.selectBySkuId(sku.getId());
        for (ProductSkuUnitVO unit : units) {
            if (Objects.equals(unit.getUnitId(), unitId)) {
                BigDecimal ratio = toRatio(unit.getRatio());
                if (ratio.compareTo(BigDecimal.ZERO) <= 0) {
                    throw badRequest("单位换算比例无效：" + unit.getUnitName());
                }
                return new UnitInfo(unit.getUnitName(), ratio);
            }
        }
        if (Objects.equals(product.getUnitId(), unitId)) {
            ProductUnit unit = productUnitMapper.selectById(unitId);
            if (unit == null) {
                throw badRequest("单位不存在或已删除");
            }
            BigDecimal ratio = toRatio(unit.getRatio());
            if (ratio.compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest("单位换算比例无效：" + unit.getName());
            }
            return new UnitInfo(unit.getName(), ratio);
        }
        throw badRequest("商品 " + product.getName() + " 不支持该单位");
    }

    private String nextOrderNo() {
        LocalDateTime now = LocalDateTime.now();
        retailOrderMapper.increaseSequence(BIZ_TYPE, now);
        Long sequence = retailOrderMapper.selectSequence(BIZ_TYPE);
        if (sequence == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "零售单号生成失败");
        }
        return ORDER_PREFIX + DATE_FORMAT.format(now) + String.format("%06d", sequence);
    }

    private BasicSaler getSaler(Long salerId) {
        if (salerId == null) {
            throw badRequest("收银员不能为空");
        }
        BasicSaler saler = basicSalerMapper.selectById(salerId);
        if (saler == null || Boolean.FALSE.equals(saler.getEnabled())) {
            throw badRequest("收银员不存在或已停用");
        }
        return saler;
    }

    private RetailOrder getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        RetailOrder order = retailOrderMapper.selectById(id);
        if (order == null) {
            throw notFound();
        }
        return order;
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

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Long currentUserId() {
        return AdminContext.getAdminId();
    }

    /** 改价校验：以数据库中的 can_modify_price 为准（token 里的可能已过期）。 */
    private void requirePricePermission(String productName) {
        Long adminId = AdminContext.getAdminId();
        if (adminId == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "未登录或登录已失效，无法改价");
        }
        Admin admin = adminMapper.selectById(adminId);
        if (admin == null || admin.getCanModifyPrice() == null || admin.getCanModifyPrice() != 1) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "无改价权限：" + productName + " 只能按系统零售价销售");
        }
    }

    private RetailOperationLog buildPriceLog(Long skuId, BigDecimal originPrice,
                                             BigDecimal newPrice, LocalDateTime now) {
        RetailOperationLog log = new RetailOperationLog();
        log.setOpType("PRICE_CHANGE");
        log.setSkuId(skuId);
        log.setOriginPrice(originPrice);
        log.setNewPrice(newPrice);
        log.setOperatorId(AdminContext.getAdminId());
        log.setOperatorName(AdminContext.getUsername());
        log.setOpTime(now);
        return log;
    }

    private void savePriceLogs(Long orderId, List<RetailOperationLog> logs, LocalDateTime now) {
        if (logs == null || logs.isEmpty()) {
            return;
        }
        for (RetailOperationLog log : logs) {
            log.setOrderId(orderId);
            log.setOpTime(now);
        }
        retailOperationLogMapper.batchInsert(logs);
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "零售单不存在");
    }

    private static Long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private static BigDecimal toBigDecimal(Long value) {
        return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
    }

    private static BigDecimal toRatio(Integer value) {
        return value == null ? BigDecimal.ONE : BigDecimal.valueOf(value);
    }

    private static class UnitInfo {
        private final String name;
        private final BigDecimal ratio;

        private UnitInfo(String name, BigDecimal ratio) {
            this.name = name;
            this.ratio = ratio;
        }
    }
}

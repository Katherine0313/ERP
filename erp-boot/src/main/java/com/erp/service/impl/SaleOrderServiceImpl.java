package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SaleOrderFeeDTO;
import com.erp.dto.SaleOrderItemDTO;
import com.erp.dto.SaleOrderQueryDTO;
import com.erp.dto.SaleOrderSaveDTO;
import com.erp.entity.BasicSaler;
import com.erp.entity.Customer;
import com.erp.entity.Product;
import com.erp.entity.ProductSku;
import com.erp.entity.ProductUnit;
import com.erp.entity.SaleOrder;
import com.erp.entity.SaleOrderFee;
import com.erp.entity.SaleOrderItem;
import com.erp.entity.FinanceReceivable;
import com.erp.mapper.BasicSalerMapper;
import com.erp.mapper.CustomerMapper;
import com.erp.mapper.ProductMapper;
import com.erp.mapper.ProductSkuAttributeRelMapper;
import com.erp.mapper.ProductSkuMapper;
import com.erp.mapper.ProductUnitMapper;
import com.erp.mapper.SaleOrderFeeMapper;
import com.erp.mapper.SaleOrderItemMapper;
import com.erp.mapper.SaleOrderMapper;
import com.erp.mapper.SaleReturnMapper;
import com.erp.mapper.StockBillItemMapper;
import com.erp.mapper.FinanceReceivableMapper;
import com.erp.service.FinanceReceivableService;
import com.erp.service.PriceService;
import com.erp.service.SaleOrderService;
import com.erp.vo.ProductSkuAttributeVO;
import com.erp.vo.SaleOrderDetailVO;
import com.erp.vo.SaleOrderFinanceVO;
import com.erp.vo.SaleOrderListVO;
import com.erp.vo.SalePriceVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class SaleOrderServiceImpl implements SaleOrderService {

    private static final String BIZ_TYPE = "sales_order";
    private static final String ORDER_PREFIX = "XSDD";
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    /** 订单渠道：手工开单默认 MANUAL，门店与电商按来源写入 */
    private static final Set<String> CHANNELS = Set.of("MANUAL", "POS", "ECOMMERCE");

    @Resource
    private SaleOrderMapper saleOrderMapper;
    @Resource
    private SaleOrderItemMapper saleOrderItemMapper;
    @Resource
    private SaleOrderFeeMapper saleOrderFeeMapper;
    @Resource
    private SaleReturnMapper saleReturnMapper;
    @Resource
    private CustomerMapper customerMapper;
    @Resource
    private BasicSalerMapper basicSalerMapper;
    @Resource
    private ProductMapper productMapper;
    @Resource
    private ProductSkuMapper productSkuMapper;
    @Resource
    private ProductUnitMapper productUnitMapper;
    @Resource
    private ProductSkuAttributeRelMapper productSkuAttributeRelMapper;
    @Resource
    private StockBillItemMapper stockBillItemMapper;
    @Resource
    private PriceService priceService;
    @Resource
    private FinanceReceivableService financeReceivableService;
    @Resource
    private FinanceReceivableMapper financeReceivableMapper;

    @Override
    public PageResult<SaleOrderListVO> page(SaleOrderQueryDTO query) {
        SaleOrderQueryDTO q = query == null ? new SaleOrderQueryDTO() : query;
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        if (q.getBizDateStart() != null && q.getBizDateEnd() != null
                && q.getBizDateStart().isAfter(q.getBizDateEnd())) {
            throw badRequest("开始日期不能晚于结束日期");
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);

        long total = saleOrderMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<SaleOrderListVO> records = saleOrderMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize);
        fillFinanceSummary(records);
        return PageResult.of(total, records);
    }

    private void fillFinanceSummary(List<SaleOrderListVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> orderIds = records.stream()
                .map(SaleOrderListVO::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, FinanceReceivable> receivableMap = orderIds.isEmpty() ? Map.of()
                : financeReceivableMapper.selectBySourceIds("SALES_ORDER", orderIds).stream()
                .collect(Collectors.toMap(FinanceReceivable::getSourceId, Function.identity(), (a, b) -> a));
        for (SaleOrderListVO record : records) {
            FinanceReceivable receivable = receivableMap.get(record.getId());
            if (receivable == null) {
                record.setReceivedAmount(BigDecimal.ZERO);
                BigDecimal finalAmount = record.getFinalAmount() == null ? BigDecimal.ZERO : record.getFinalAmount();
                record.setDebtAmount(finalAmount.max(BigDecimal.ZERO));
                continue;
            }
            BigDecimal balance = receivable.getOrderAmount()
                    .subtract(receivable.getReturnAmount())
                    .subtract(receivable.getReceivedAmount())
                    .add(receivable.getRefundAmount());
            record.setReceivedAmount(receivable.getReceivedAmount());
            record.setDebtAmount(balance.max(BigDecimal.ZERO));
        }
    }

    @Override
    public SaleOrderDetailVO detail(Long id) {
        SaleOrder order = getExisting(id);
        SaleOrderDetailVO vo = new SaleOrderDetailVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setCustomerId(order.getCustomerId());
        vo.setCustomerName(order.getCustomerName());
        vo.setSalerId(order.getSalerId());
        vo.setSalerName(order.getSalerName());
        vo.setBizDate(order.getBizDate());
        vo.setStatus(order.getStatus());
        vo.setExecuteStatus(order.getExecuteStatus());
        vo.setOutStatus(order.getOutStatus());
        Long outQty = stockBillItemMapper.sumOutQtyBySource(id);
        vo.setOutQty(outQty == null ? 0L : outQty);
        vo.setTotalQty(order.getTotalQty());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setTaxAmount(order.getTaxAmount());
        vo.setTotalTaxAmount(order.getTotalTaxAmount());
        vo.setFinalAmount(order.getFinalAmount());
        SaleOrderFinanceVO finance = financeReceivableService.salesOrderFinance(id);
        vo.setReceivedAmount(finance == null ? BigDecimal.ZERO : finance.getReceivedAmount());
        vo.setDebtAmount(finance == null ? BigDecimal.ZERO : finance.getDebtAmount());
        vo.setRemark(order.getRemark());
        vo.setCreateTime(order.getCreateTime());
        vo.setDiscountRate(order.getDiscountRate());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setDepositAmount(finance == null ? BigDecimal.ZERO : finance.getDepositAmount());
        vo.setPayType(finance == null ? null : finance.getPayType());
        vo.setRefundDueAmount(finance == null ? BigDecimal.ZERO : finance.getRefundDueAmount());
        vo.setPayments(finance == null ? List.of() : finance.getPayments());
        vo.setItems(saleOrderItemMapper.selectByOrderId(id));
        vo.setFees(saleOrderFeeMapper.selectByOrderId(id));
        vo.setReturns(saleReturnMapper.selectBySourceOrderId(id));
        Long returnedQty = saleReturnMapper.selectAuditedTotalQty(id);
        BigDecimal returnedAmount = saleReturnMapper.selectAuditedTotalAmount(id);
        vo.setReturnedQty(returnedQty == null ? 0L : returnedQty);
        vo.setReturnedAmount(returnedAmount == null ? BigDecimal.ZERO : returnedAmount);
        vo.setUnreturnedAmount(order.getFinalAmount() == null
                ? BigDecimal.ZERO : order.getFinalAmount().subtract(vo.getReturnedAmount()));
        return vo;
    }

    @Override
    @Transactional
    public Long create(SaleOrderSaveDTO dto) {
        Customer customer = getCustomer(dto.getCustomerId());
        BasicSaler saler = getSaler(dto.getSalerId());
        LocalDateTime now = LocalDateTime.now();
        List<SaleOrderItem> items = buildItems(customer, dto.getItems(), now);
        SaleOrder order = buildOrder(dto, customer, saler, items, now);
        order.setOrderNo(nextOrderNo());
        order.setStatus("0");
        order.setExecuteStatus("0");
        order.setCreatedBy(currentUserId());
        order.setUpdatedBy(currentUserId());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        saleOrderMapper.insert(order);

        for (SaleOrderItem item : items) {
            item.setOrderId(order.getId());
        }
        saleOrderItemMapper.batchInsert(items);
        saveFees(order.getId(), dto, now);
        return order.getId();
    }

    @Override
    @Transactional
    public void update(Long id, SaleOrderSaveDTO dto) {
        SaleOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿订单可以修改");
        }
        Customer customer = getCustomer(dto.getCustomerId());
        BasicSaler saler = getSaler(dto.getSalerId());
        LocalDateTime now = LocalDateTime.now();
        List<SaleOrderItem> items = buildItems(customer, dto.getItems(), now);
        SaleOrder order = buildOrder(dto, customer, saler, items, now);
        order.setId(id);
        order.setOrderNo(existing.getOrderNo());
        if (saleOrderMapper.update(order) == 0) {
            throw conflict("订单已审核或已作废，请刷新后重试");
        }
        saleOrderItemMapper.deleteByOrderId(id);
        for (SaleOrderItem item : items) {
            item.setOrderId(id);
        }
        saleOrderItemMapper.batchInsert(items);
        saveFees(id, dto, now);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SaleOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿订单可以删除");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        if (saleOrderMapper.softDelete(id, token, currentUserId(), now) == 0) {
            throw conflict("订单状态已变更，请刷新后重试");
        }
        saleOrderItemMapper.markDeletedByOrderId(id, currentUserId(), now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        SaleOrder existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿订单可以审核");
        }
        if (saleOrderMapper.updateStatus(id, "0", "1", currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("订单状态已变更，请刷新后重试");
        }
        financeReceivableService.onSalesOrderAudit(getExisting(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        SaleOrder existing = getExisting(id);
        if (!"1".equals(existing.getStatus())) {
            throw badRequest("只有已审核订单可以反审核");
        }
        if (!"0".equals(existing.getExecuteStatus())) {
            throw badRequest("订单已执行，不能反审核");
        }
        if (existing.getOutStatus() != null && !"0".equals(existing.getOutStatus())) {
            throw badRequest("订单已出库，请先反审核销售出库单");
        }
        if (saleOrderMapper.updateStatus(id, "1", "0", currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("订单状态已变更，请刷新后重试");
        }
        financeReceivableService.onSalesOrderUnaudit(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        SaleOrder existing = getExisting(id);
        if ("2".equals(existing.getStatus())) {
            throw badRequest("订单已作废");
        }
        boolean audited = "1".equals(existing.getStatus());
        if (audited && !"0".equals(existing.getExecuteStatus())) {
            throw badRequest("订单已执行，不能作废");
        }
        if (existing.getOutStatus() != null && !"0".equals(existing.getOutStatus())) {
            throw badRequest("订单已出库，不能作废");
        }
        if (saleOrderMapper.updateStatus(id, existing.getStatus(), "2",
                currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("订单状态已变更，请刷新后重试");
        }
        if (audited) {
            financeReceivableService.onSalesOrderUnaudit(id);
        }
    }

    @Override
    public SalePriceVO price(Long customerId, Long skuId, Long unitId) {
        return priceService.suggestPrice(customerId, skuId, unitId);
    }

    private List<SaleOrderItem> buildItems(Customer customer, List<SaleOrderItemDTO> dtos, LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("订单明细不能为空");
        }
        List<SaleOrderItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (SaleOrderItemDTO dto : dtos) {
            Product product = productMapper.selectById(dto.getProductId());
            if (product == null) {
                throw badRequest("商品不存在或已删除");
            }
            if (!"1".equals(product.getStatus())) {
                throw badRequest("商品未启用：" + product.getName());
            }

            ProductSku sku;
            if (dto.getSkuId() == null) {
                sku = productSkuMapper.selectDefaultByProductId(product.getId());
            } else {
                sku = productSkuMapper.selectById(dto.getSkuId());
            }
            if (sku == null) {
                throw badRequest("商品没有可用 SKU：" + product.getName());
            }
            if (!Objects.equals(product.getId(), sku.getProductId())) {
                throw badRequest("SKU 不属于该商品：" + product.getName());
            }
            if (Boolean.FALSE.equals(sku.getEnabled())) {
                throw badRequest("SKU 已停用：" + product.getName());
            }

            ProductUnit unit = productUnitMapper.selectById(dto.getUnitId());
            if (unit == null) {
                throw badRequest("单位不存在或已删除");
            }
            if (product.getUnitId() != null) {
                boolean belongs = unit.getId().equals(product.getUnitId())
                        || (unit.getGroupId() != null && unit.getGroupId().equals(product.getUnitId()));
                if (!belongs) {
                    throw badRequest("单位不属于该商品：" + product.getName());
                }
            }
            BigDecimal ratio = toBigDecimal(unit.getRatio());
            if (ratio == null || ratio.compareTo(BigDecimal.ZERO) <= 0) {
                if (unit.getId().equals(product.getUnitId())) {
                    ratio = BigDecimal.ONE;
                } else {
                    throw badRequest("单位换算比例无效：" + unit.getName());
                }
            }

            SalePriceVO price = priceService.resolvePrice(
                    customer.getId(), sku.getId(), unit.getId(), dto.getPrice(), dto.getTaxRate());
            BigDecimal qty = BigDecimal.valueOf(dto.getQty());
            BigDecimal baseQty = qty.multiply(ratio).setScale(4, RoundingMode.HALF_UP);
            BigDecimal amount = price.getPrice().multiply(qty).setScale(6, RoundingMode.HALF_UP);
            BigDecimal taxRate = price.getTaxRate() == null ? BigDecimal.ZERO : price.getTaxRate();
            BigDecimal taxAmount = amount.multiply(taxRate)
                    .divide(HUNDRED, 6, RoundingMode.HALF_UP);
            BigDecimal taxTotalAmount = amount.add(taxAmount).setScale(6, RoundingMode.HALF_UP);

            SaleOrderItem item = new SaleOrderItem();
            item.setLineNo(lineNo++);
            item.setProductId(product.getId());
            item.setSkuId(sku.getId());
            item.setExternalItemId(dto.getExternalItemId());
            item.setUnitId(unit.getId());
            item.setUnitName(unit.getName());
            item.setProductName(product.getName());
            item.setSpecText(buildSpecText(sku.getId()));
            item.setQty(qty.longValueExact());
            item.setBaseQty(baseQty.longValueExact());
            item.setPrice(price.getPrice().setScale(6, RoundingMode.HALF_UP));
            item.setAmount(amount);
            item.setTaxRate(taxRate.setScale(4, RoundingMode.HALF_UP));
            item.setIncludeTax(price.getIncludeTax() == null ? "0" : price.getIncludeTax());
            item.setTaxAmount(taxAmount);
            item.setTaxTotalAmount(taxTotalAmount);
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

    private SaleOrder buildOrder(SaleOrderSaveDTO dto, Customer customer, BasicSaler saler,                                 List<SaleOrderItem> items, LocalDateTime now) {
        SaleOrder order = new SaleOrder();
        order.setCustomerId(customer.getId());
        order.setCustomerName(customer.getName());
        order.setChannel(normalizeChannel(dto.getChannel()));
        order.setChannelOrderNo(trimToNull(dto.getChannelOrderNo()));
        order.setSalerId(saler.getId());
        order.setSalerName(saler.getName());
        order.setBizDate(dto.getBizDate().atStartOfDay());
        order.setRemark(trimToNull(dto.getRemark()));
        order.setCreatedBy(currentUserId());
        order.setUpdatedBy(currentUserId());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        applyTotals(order, dto, items);
        return order;
    }

    /** 手工开单不传渠道，默认 MANUAL；取值限定手工 / 门店 / 电商。 */
    private String normalizeChannel(String channel) {
        String value = trimToNull(channel);
        if (value == null) {
            return "MANUAL";
        }
        String upper = value.toUpperCase(Locale.ROOT);
        if (!CHANNELS.contains(upper)) {
            throw badRequest("渠道只能是手工、门店或电商");
        }
        return upper;
    }

    /** 费用合计并校验类型与金额；运费、保险费计入应收，优惠仍走 discountAmount 不重复计费。 */
    private BigDecimal feeTotal(List<SaleOrderFeeDTO> fees) {
        if (fees == null || fees.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (SaleOrderFeeDTO fee : fees) {
            if (fee == null || fee.getFeeType() == null) {
                throw badRequest("费用类型不能为空");
            }
            String feeType = fee.getFeeType().trim().toUpperCase();
            if (!"FREIGHT".equals(feeType) && !"INSURANCE".equals(feeType)) {
                throw badRequest("不支持的费用类型：" + fee.getFeeType());
            }
            BigDecimal amount = fee.getAmount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
                throw badRequest("费用金额不能为空或负数");
            }
            total = total.add(amount);
        }
        return total.setScale(6, RoundingMode.HALF_UP);
    }

    private void saveFees(Long orderId, SaleOrderSaveDTO dto, LocalDateTime now) {
        saleOrderFeeMapper.deleteByOrderId(orderId);
        if (dto.getFees() == null || dto.getFees().isEmpty()) {
            return;
        }
        List<SaleOrderFee> fees = new ArrayList<>(dto.getFees().size());
        for (SaleOrderFeeDTO item : dto.getFees()) {
            SaleOrderFee fee = new SaleOrderFee();
            fee.setOrderId(orderId);
            fee.setFeeType(item.getFeeType().trim().toUpperCase());
            fee.setAmount(item.getAmount().setScale(6, RoundingMode.HALF_UP));
            fee.setSource(trimToNull(item.getSource()));
            fee.setCreateTime(now);
            fees.add(fee);
        }
        saleOrderFeeMapper.batchInsert(fees);
    }

    private void applyTotals(SaleOrder order, SaleOrderSaveDTO dto, List<SaleOrderItem> items) {
        long totalQty = 0L;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal taxAmount = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        for (SaleOrderItem item : items) {
            totalQty += item.getQty() == null ? 0L : item.getQty();
            totalAmount = totalAmount.add(item.getAmount());
            taxAmount = taxAmount.add(item.getTaxAmount());
            totalTaxAmount = totalTaxAmount.add(item.getTaxTotalAmount());
        }
        totalAmount = totalAmount.setScale(6, RoundingMode.HALF_UP);
        taxAmount = taxAmount.setScale(6, RoundingMode.HALF_UP);
        totalTaxAmount = totalTaxAmount.setScale(6, RoundingMode.HALF_UP);

        BigDecimal discountRate = dto.getDiscountRate();
        if (discountRate != null) {
            if (discountRate.compareTo(BigDecimal.ZERO) < 0
                    || discountRate.compareTo(HUNDRED) > 0) {
                throw badRequest("优惠率必须在 0 到 100 之间");
            }
            discountRate = discountRate.setScale(4, RoundingMode.HALF_UP);
        }

        BigDecimal discountAmount = dto.getDiscountAmount();
        if (discountAmount == null) {
            if (discountRate != null) {
                discountAmount = totalTaxAmount.multiply(discountRate)
                        .divide(HUNDRED, 6, RoundingMode.HALF_UP);
            } else {
                discountAmount = BigDecimal.ZERO;
            }
        } else {
            discountAmount = discountAmount.setScale(6, RoundingMode.HALF_UP);
        }
        if (discountAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw badRequest("优惠金额不能为负数");
        }
        if (discountAmount.compareTo(totalTaxAmount) > 0) {
            throw badRequest("优惠金额不能大于价税合计");
        }

        BigDecimal feeTotal = feeTotal(dto.getFees());
        BigDecimal finalAmount = totalTaxAmount.subtract(discountAmount).add(feeTotal)
                .setScale(6, RoundingMode.HALF_UP);
        order.setTotalQty(totalQty);
        order.setTotalAmount(totalAmount);
        order.setDiscountRate(discountRate);
        order.setDiscountAmount(discountAmount);
        order.setTaxAmount(taxAmount);
        order.setTotalTaxAmount(totalTaxAmount);
        order.setFinalAmount(finalAmount);
    }

    private String nextOrderNo() {
        LocalDateTime now = LocalDateTime.now();
        saleOrderMapper.increaseSequence(BIZ_TYPE, now);
        Long sequence = saleOrderMapper.selectSequence(BIZ_TYPE);
        if (sequence == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "订单号生成失败");
        }
        return ORDER_PREFIX + DATE_FORMAT.format(now) + String.format("%06d", sequence);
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

    private BasicSaler getSaler(Long salerId) {
        if (salerId == null) {
            throw badRequest("销售员不能为空");
        }
        BasicSaler saler = basicSalerMapper.selectById(salerId);
        if (saler == null) {
            throw badRequest("销售员不存在或已删除");
        }
        if (Boolean.FALSE.equals(saler.getEnabled())) {
            throw badRequest("销售员已停用");
        }
        return saler;
    }

    private SaleOrder getExisting(Long id) {
        if (id == null) {
            throw notFound();
        }
        SaleOrder order = saleOrderMapper.selectById(id);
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
        return null;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "销售订单不存在");
    }

    private BigDecimal toBigDecimal(Integer value) {
        return value == null ? BigDecimal.ONE : BigDecimal.valueOf(value);
    }
}

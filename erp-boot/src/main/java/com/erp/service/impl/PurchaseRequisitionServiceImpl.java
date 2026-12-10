package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.PurchaseBillQueryDTO;
import com.erp.dto.PurchaseItemDTO;
import com.erp.dto.PurchaseRequisitionSaveDTO;
import com.erp.dto.RequisitionToOrderDTO;
import com.erp.entity.PurchaseRequisition;
import com.erp.entity.PurchaseRequisitionItem;
import com.erp.mapper.PurchaseRequisitionItemMapper;
import com.erp.helper.BillAuditPolicy;
import com.erp.mapper.PurchaseRequisitionMapper;
import com.erp.service.PurchaseNumberService;
import com.erp.service.PurchaseOrderService;
import com.erp.service.PurchaseRequisitionService;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseRequisitionServiceImpl implements PurchaseRequisitionService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final Set<String> STATUSES = Set.of("0", "1", "2");
    private static final String BIZ_TYPE = "purchase_requisition";
    private static final String PREFIX = "QGD";

    @Resource
    private PurchaseRequisitionMapper requisitionMapper;
    @Resource
    private PurchaseRequisitionItemMapper requisitionItemMapper;
    @Resource
    private PurchaseNumberService purchaseNumberService;
    @Resource
    private PurchaseOrderService purchaseOrderService;
    @Resource
    private PurchaseSkuResolver skuResolver;

    @Override
    public PageResult<PurchaseRequisition> page(PurchaseBillQueryDTO query) {
        PurchaseBillQueryDTO q = normalize(query);
        long total = requisitionMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<PurchaseRequisition> records = requisitionMapper.selectPage(
                q, (q.getPageNum() - 1) * q.getPageSize(), q.getPageSize());
        return PageResult.of(total, records);
    }

    @Override
    public PurchaseRequisition detail(Long id) {
        PurchaseRequisition requisition = getExisting(id);
        requisition.setItems(requisitionItemMapper.selectByRequisitionId(id));
        return requisition;
    }

    @Resource
    private BillAuditPolicy billAuditPolicy;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PurchaseRequisitionSaveDTO dto) {
        String requestId = trimToNull(dto.getClientRequestId());
        if (requestId != null) {
            PurchaseRequisition existing = requisitionMapper.selectByClientRequestId(requestId);
            if (existing != null) {
                return existing.getId();
            }
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        Long adminId = currentUserId();
        List<PurchaseRequisitionItem> items = buildItems(dto.getItems(), now);

        PurchaseRequisition requisition = new PurchaseRequisition();
        requisition.setRequisitionNo(purchaseNumberService.next(BIZ_TYPE, PREFIX, now));
        requisition.setDeptName(trimToNull(dto.getDeptName()));
        requisition.setApplyBy(adminId);
        requisition.setApplyName(trimToNull(dto.getApplyName()));
        requisition.setBizDate(dto.getBizDate());
        requisition.setExpectDate(dto.getExpectDate());
        requisition.setStatus("0");
        requisition.setTransferStatus("0");
        requisition.setTotalQty(sumBaseQty(items));
        requisition.setTotalAmount(sumAmount(items));
        requisition.setRemark(trimToNull(dto.getRemark()));
        requisition.setClientRequestId(requestId);
        requisition.setCreatedBy(adminId);
        requisition.setUpdatedBy(adminId);
        requisition.setCreateTime(now);
        requisition.setUpdateTime(now);
        try {
            requisitionMapper.insert(requisition);
        } catch (DuplicateKeyException ex) {
            if (requestId != null) {
                PurchaseRequisition existing = requisitionMapper.selectByClientRequestId(requestId);
                if (existing != null) {
                    return existing.getId();
                }
            }
            throw ex;
        }
        for (PurchaseRequisitionItem item : items) {
            item.setRequisitionId(requisition.getId());
        }
        requisitionItemMapper.batchInsert(items);
        // 单据强制审核关闭时，保存后立即审核
        if (!billAuditPolicy.isForceAudit()) {
            audit(requisition.getId());
        }
        return requisition.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PurchaseRequisitionSaveDTO dto) {
        PurchaseRequisition existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿请购单可以修改");
        }
        if (dto.getBizDate() == null) {
            throw badRequest("业务日期不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        List<PurchaseRequisitionItem> items = buildItems(dto.getItems(), now);

        PurchaseRequisition requisition = new PurchaseRequisition();
        requisition.setId(id);
        requisition.setDeptName(trimToNull(dto.getDeptName()));
        requisition.setApplyName(trimToNull(dto.getApplyName()));
        requisition.setBizDate(dto.getBizDate());
        requisition.setExpectDate(dto.getExpectDate());
        requisition.setTotalQty(sumBaseQty(items));
        requisition.setTotalAmount(sumAmount(items));
        requisition.setRemark(trimToNull(dto.getRemark()));
        requisition.setUpdatedBy(currentUserId());
        requisition.setUpdateTime(now);
        if (requisitionMapper.update(requisition) == 0) {
            throw conflict("请购单状态已变更，请刷新后重试");
        }
        requisitionItemMapper.physicalDeleteByRequisitionId(id);
        for (PurchaseRequisitionItem item : items) {
            item.setRequisitionId(id);
        }
        requisitionItemMapper.batchInsert(items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PurchaseRequisition existing = getExisting(id);
        if (!"0".equals(existing.getStatus()) && !"2".equals(existing.getStatus())) {
            throw badRequest("只有草稿或已作废请购单可以删除");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        if (requisitionMapper.softDelete(id, token, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("请购单状态已变更，请刷新后重试");
        }
        requisitionItemMapper.physicalDeleteByRequisitionId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        PurchaseRequisition existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿请购单可以审核");
        }
        LocalDateTime now = LocalDateTime.now();
        if (requisitionMapper.audit(id, currentUserId(), now, currentUserId(), now) == 0) {
            throw conflict("请购单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unaudit(Long id) {
        PurchaseRequisition existing = getExisting(id);
        if (!"1".equals(existing.getStatus())) {
            throw badRequest("只有已审核请购单可以反审核");
        }
        if (!"0".equals(existing.getTransferStatus())) {
            throw badRequest("请购单已转采购订单，不能反审核");
        }
        LocalDateTime now = LocalDateTime.now();
        if (requisitionMapper.unaudit(id, currentUserId(), now) == 0) {
            throw conflict("请购单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long id) {
        PurchaseRequisition existing = getExisting(id);
        if (!"0".equals(existing.getStatus())) {
            throw badRequest("只有草稿请购单可以作废");
        }
        if (requisitionMapper.voidBill(id, currentUserId(), LocalDateTime.now()) == 0) {
            throw conflict("请购单状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long toOrder(Long id, RequisitionToOrderDTO dto) {
        if (dto == null) {
            throw badRequest("请求体不能为空");
        }
        PurchaseRequisition requisition = getExisting(id);
        if (!"1".equals(requisition.getStatus())) {
            throw badRequest("只有已审核请购单可以转采购订单");
        }
        if ("2".equals(requisition.getTransferStatus())) {
            throw badRequest("请购单已全部转单");
        }
        List<PurchaseRequisitionItem> items = requisitionItemMapper.selectByRequisitionId(id);
        if (items.isEmpty()) {
            throw badRequest("请购单没有商品明细");
        }
        Long orderId = purchaseOrderService.createFromRequisition(requisition, items, dto);
        LocalDateTime now = LocalDateTime.now();
        for (PurchaseRequisitionItem item : items) {
            requisitionItemMapper.increaseOrderedQty(item.getId(), zeroIfNull(item.getBaseQty()));
        }
        requisitionMapper.updateTransferStatus(id, "2", currentUserId(), now);
        return orderId;
    }

    private List<PurchaseRequisitionItem> buildItems(List<PurchaseItemDTO> dtos, LocalDateTime now) {
        if (dtos == null || dtos.isEmpty()) {
            throw badRequest("请添加商品");
        }
        List<PurchaseRequisitionItem> items = new ArrayList<>(dtos.size());
        int lineNo = 1;
        for (PurchaseItemDTO dto : dtos) {
            PurchaseSkuResolver.SkuSnapshot sku = skuResolver.resolve(dto.getSkuId(), dto.getUnitId());
            BigDecimal qty = BigDecimal.valueOf(dto.getQty());
            BigDecimal price = dto.getPrice() == null ? ZERO : scale6(dto.getPrice());
            if (price.signum() < 0) {
                throw badRequest(sku.productName() + " 单价不能为负");
            }
            PurchaseRequisitionItem item = new PurchaseRequisitionItem();
            item.setLineNo(lineNo++);
            item.setProductId(sku.productId());
            item.setSkuId(sku.skuId());
            item.setSkuCode(sku.skuCode());
            item.setBarCode(sku.barCode());
            item.setProductName(sku.productName());
            item.setSpecText(sku.specText());
            item.setUnitId(sku.unitId());
            item.setUnitName(sku.unitName());
            item.setRatio(sku.ratio());
            item.setQty(dto.getQty());
            item.setBaseQty(qty.multiply(BigDecimal.valueOf(sku.ratio())).longValueExact());
            item.setSuggestPrice(price);
            item.setAmount(scale6(qty.multiply(price)));
            item.setOrderedQty(0L);
            item.setRemark(trimToNull(dto.getRemark()));
            item.setCreateTime(now);
            items.add(item);
        }
        return items;
    }

    private PurchaseRequisition getExisting(Long id) {
        if (id == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "请购单不存在");
        }
        PurchaseRequisition existing = requisitionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "请购单不存在");
        }
        return existing;
    }

    private PurchaseBillQueryDTO normalize(PurchaseBillQueryDTO query) {
        PurchaseBillQueryDTO q = query == null ? new PurchaseBillQueryDTO() : query;
        q.setKeyword(trimToNull(q.getKeyword()));
        if (q.getStatus() != null && !q.getStatus().isBlank()) {
            String status = q.getStatus().trim();
            if (!STATUSES.contains(status)) {
                throw badRequest("单据状态只能是 0/1/2");
            }
            q.setStatus(status);
        } else {
            q.setStatus(null);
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
        return q;
    }

    private Long sumBaseQty(List<PurchaseRequisitionItem> items) {
        long total = 0L;
        for (PurchaseRequisitionItem item : items) {
            total += zeroIfNull(item.getBaseQty());
        }
        return total;
    }

    private BigDecimal sumAmount(List<PurchaseRequisitionItem> items) {
        BigDecimal total = ZERO;
        for (PurchaseRequisitionItem item : items) {
            total = total.add(item.getAmount());
        }
        return scale6(total);
    }

    private long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal scale6(BigDecimal value) {
        return value.setScale(6, RoundingMode.HALF_UP);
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

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    private BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }
}

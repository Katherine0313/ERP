package com.erp.integration.ecommerce.service;

import com.erp.entity.SaleOrder;
import com.erp.integration.ecommerce.client.EcommerceOrderClient;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceOrderDigest;
import com.erp.integration.ecommerce.dto.EcommerceOrderDigestPage;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.integration.ecommerce.entity.SalesSyncReconcile;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import com.erp.integration.ecommerce.mapper.SalesSyncReconcileMapper;
import com.erp.mapper.SaleOrderMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import tools.jackson.databind.ObjectMapper;

@Service
public class EcommerceReconcileService {

    private static final int PAGE_SIZE = 200;
    private static final int MAX_PAGES = 500;
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");

    private static final String TYPE_MISSING = "MISSING";
    private static final String TYPE_NOT_SYNCED = "NOT_SYNCED";
    private static final String TYPE_STATUS_DIFF = "STATUS_DIFF";
    private static final String TYPE_AMOUNT_DIFF = "AMOUNT_DIFF";
    private static final String TYPE_ORPHAN = "ORPHAN";
    private static final String TYPE_ERROR = "ERROR";

    private final EcommerceIntegrationProperties properties;
    private final EcommerceOrderClient orderClient;
    private final SalesExternalOrderMapper externalOrderMapper;
    private final SaleOrderMapper saleOrderMapper;
    private final SalesSyncReconcileMapper reconcileMapper;
    private final ObjectMapper objectMapper;

    public EcommerceReconcileService(EcommerceIntegrationProperties properties,
                                     EcommerceOrderClient orderClient,
                                     SalesExternalOrderMapper externalOrderMapper,
                                     SaleOrderMapper saleOrderMapper,
                                     SalesSyncReconcileMapper reconcileMapper,
                                     ObjectMapper objectMapper) {
        this.properties = properties;
        this.orderClient = orderClient;
        this.externalOrderMapper = externalOrderMapper;
        this.saleOrderMapper = saleOrderMapper;
        this.reconcileMapper = reconcileMapper;
        this.objectMapper = objectMapper;
    }

    public SalesSyncReconcile reconcile(LocalDate businessDate) {
        if (businessDate == null) {
            throw new IllegalArgumentException("对账日期不能为空");
        }
        String sourceSystem = properties.getSourceSystem();
        LocalDateTime start = businessDate.atStartOfDay();
        LocalDateTime end = businessDate.plusDays(1).atStartOfDay();
        LocalDateTime runStart = LocalDateTime.now();
        List<Map<String, Object>> mismatches = new ArrayList<>();
        Set<String> sourceOrderNos = new HashSet<>();
        int expected = 0;
        int actual = 0;
        String status;

        try {
            long afterId = 0L;
            for (int pageNo = 0; pageNo < MAX_PAGES; pageNo++) {
                EcommerceOrderDigestPage page = orderClient.fetchCreatedBetween(start, end, afterId, PAGE_SIZE);
                List<EcommerceOrderDigest> digests = page.getList() == null ? List.of() : page.getList();
                if (digests.isEmpty()) {
                    break;
                }
                expected += digests.size();
                Map<String, SalesExternalOrder> snapshots = loadSnapshots(sourceSystem, digests);
                for (EcommerceOrderDigest digest : digests) {
                    sourceOrderNos.add(digest.getOrderNo());
                    actual += compare(digest, snapshots.get(digest.getOrderNo()), mismatches);
                }
                if (!Boolean.TRUE.equals(page.getHasMore()) || page.getNextId() == null) {
                    break;
                }
                afterId = page.getNextId();
            }
            appendOrphans(sourceSystem, start, end, sourceOrderNos, mismatches);
            status = mismatches.isEmpty() ? "SUCCESS" : "MISMATCH";
        } catch (Exception e) {
            status = "FAILED";
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("type", TYPE_ERROR);
            error.put("message", e.getMessage());
            mismatches.add(error);
        }

        SalesSyncReconcile record = new SalesSyncReconcile();
        record.setSourceSystem(sourceSystem);
        record.setBusinessDate(businessDate);
        record.setExpectedCount(expected);
        record.setActualCount(actual);
        record.setMismatchCount(mismatches.size());
        record.setDetailJson(writeJson(mismatches));
        record.setStatus(status);
        record.setStartTime(runStart);
        record.setEndTime(LocalDateTime.now());
        record.setCreateTime(LocalDateTime.now());
        reconcileMapper.upsert(record);
        return record;
    }

    private Map<String, SalesExternalOrder> loadSnapshots(String sourceSystem,
                                                          List<EcommerceOrderDigest> digests) {
        List<String> orderNos = digests.stream()
                .map(EcommerceOrderDigest::getOrderNo)
                .filter(no -> no != null && !no.isBlank())
                .toList();
        if (orderNos.isEmpty()) {
            return Map.of();
        }
        return externalOrderMapper.selectBySourceOrderNos(sourceSystem, orderNos).stream()
                .collect(Collectors.toMap(SalesExternalOrder::getSourceOrderNo, Function.identity(),
                        (left, right) -> left));
    }

    private int compare(EcommerceOrderDigest digest, SalesExternalOrder snapshot,
                        List<Map<String, Object>> mismatches) {
        if (snapshot == null) {
            addMismatch(mismatches, digest.getOrderNo(), TYPE_MISSING,
                    "电商订单在ERP无登记", "已登记", "未登记");
            return 0;
        }
        Integer sourceStatus = digest.getOrderStatus();
        if (snapshot.getSourceStatus() != null && !snapshot.getSourceStatus().equals(sourceStatus)) {
            addMismatch(mismatches, digest.getOrderNo(), TYPE_STATUS_DIFF,
                    "状态与ERP快照不一致", sourceStatus, snapshot.getSourceStatus());
        }
        boolean paid = sourceStatus != null && (sourceStatus == 3 || sourceStatus == 4 || sourceStatus == 5);
        if (paid && (!EcommerceSyncStatus.SUCCESS.equals(snapshot.getSyncStatus())
                || snapshot.getErpOrderId() == null)) {
            addMismatch(mismatches, digest.getOrderNo(), TYPE_NOT_SYNCED,
                    "已支付订单未成功落单", "SUCCESS", snapshot.getSyncStatus());
            return 1;
        }
        if (paid && snapshot.getErpOrderId() != null) {
            SaleOrder erpOrder = saleOrderMapper.selectById(snapshot.getErpOrderId());
            if (erpOrder == null) {
                addMismatch(mismatches, digest.getOrderNo(), TYPE_AMOUNT_DIFF,
                        "ERP订单不存在", null, snapshot.getErpOrderId());
            } else {
                BigDecimal expectedAmount = nvl(digest.getPayAmount()).subtract(nvl(digest.getInsuranceTotal()));
                BigDecimal actualAmount = erpOrder.getFinalAmount();
                if (actualAmount == null
                        || actualAmount.subtract(expectedAmount).abs().compareTo(AMOUNT_TOLERANCE) > 0) {
                    addMismatch(mismatches, digest.getOrderNo(), TYPE_AMOUNT_DIFF,
                            "商品实付金额不一致", expectedAmount, actualAmount);
                }
            }
        }
        return 1;
    }

    private void appendOrphans(String sourceSystem, LocalDateTime start, LocalDateTime end,
                               Set<String> sourceOrderNos, List<Map<String, Object>> mismatches) {
        List<SalesExternalOrder> erpRows = externalOrderMapper.selectCreatedBetween(sourceSystem, start, end);
        for (SalesExternalOrder row : erpRows) {
            if (!sourceOrderNos.contains(row.getSourceOrderNo())) {
                addMismatch(mismatches, row.getSourceOrderNo(), TYPE_ORPHAN,
                        "ERP有登记但电商当天查不到", null, row.getSyncStatus());
            }
        }
    }

    private void addMismatch(List<Map<String, Object>> mismatches, String orderNo, String type,
                             String message, Object expected, Object actual) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("orderNo", orderNo);
        item.put("type", type);
        item.put("message", message);
        item.put("expected", expected);
        item.put("actual", actual);
        mismatches.add(item);
    }

    private String writeJson(List<Map<String, Object>> mismatches) {
        try {
            return objectMapper.writeValueAsString(mismatches);
        } catch (Exception e) {
            return "[]";
        }
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}

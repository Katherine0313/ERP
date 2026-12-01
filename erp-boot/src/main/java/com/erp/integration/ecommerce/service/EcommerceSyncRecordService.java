package com.erp.integration.ecommerce.service;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceSyncOverviewVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncRecordVO;
import com.erp.integration.ecommerce.dto.EcommerceSyncStatusCount;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.integration.ecommerce.entity.SalesSyncCursor;
import com.erp.integration.ecommerce.entity.SalesSyncReconcile;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import com.erp.integration.ecommerce.mapper.SalesSyncCursorMapper;
import com.erp.integration.ecommerce.mapper.SalesSyncReconcileMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EcommerceSyncRecordService {

    private final EcommerceIntegrationProperties properties;
    private final SalesExternalOrderMapper externalOrderMapper;
    private final SalesSyncCursorMapper cursorMapper;
    private final SalesSyncReconcileMapper reconcileMapper;

    public EcommerceSyncRecordService(EcommerceIntegrationProperties properties,
                                      SalesExternalOrderMapper externalOrderMapper,
                                      SalesSyncCursorMapper cursorMapper,
                                      SalesSyncReconcileMapper reconcileMapper) {
        this.properties = properties;
        this.externalOrderMapper = externalOrderMapper;
        this.cursorMapper = cursorMapper;
        this.reconcileMapper = reconcileMapper;
    }

    public PageResult<EcommerceSyncRecordVO> page(String syncStatus, String sourceOrderNo,
                                                  LocalDateTime startTime, LocalDateTime endTime,
                                                  int pageNum, int pageSize) {
        int page = Math.max(1, pageNum);
        int size = Math.max(1, Math.min(pageSize, 200));
        String sourceSystem = properties.getSourceSystem();
        long total = externalOrderMapper.countPage(sourceSystem, syncStatus, sourceOrderNo,
                startTime, endTime);
        List<EcommerceSyncRecordVO> records = total == 0
                ? List.of()
                : externalOrderMapper.selectPage(sourceSystem, syncStatus, sourceOrderNo,
                        startTime, endTime, (page - 1) * size, size).stream()
                  .map(record -> toVO(record, false))
                  .toList();
        return PageResult.of(total, records);
    }

    public EcommerceSyncRecordVO detail(Long id) {
        SalesExternalOrder record = externalOrderMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "同步记录不存在");
        }
        return toVO(record, true);
    }

    public EcommerceSyncOverviewVO overview() {
        String sourceSystem = properties.getSourceSystem();
        EcommerceSyncOverviewVO overview = new EcommerceSyncOverviewVO();
        List<EcommerceSyncStatusCount> counts = externalOrderMapper.countByStatus(sourceSystem);
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        long total = 0L;
        for (EcommerceSyncStatusCount count : counts) {
            statusCounts.put(count.getSyncStatus(), count.getTotal());
            total += count.getTotal();
        }
        overview.setTotal(total);
        overview.setStatusCounts(statusCounts);

        SalesSyncCursor cursor = cursorMapper.selectBySourceSystem(sourceSystem);
        if (cursor != null) {
            overview.setLastCursorUpdatedAt(cursor.getCursorUpdatedAt());
            overview.setLastCursorId(cursor.getCursorId());
        }
        SalesSyncReconcile latest = reconcileMapper.selectLatest(sourceSystem);
        if (latest != null) {
            overview.setLastReconcileDate(latest.getBusinessDate());
            overview.setLastReconcileStatus(latest.getStatus());
            overview.setLastReconcileMismatchCount(latest.getMismatchCount());
        }
        return overview;
    }

    private EcommerceSyncRecordVO toVO(SalesExternalOrder record, boolean includeRawPayload) {
        EcommerceSyncRecordVO vo = new EcommerceSyncRecordVO();
        vo.setId(record.getId());
        vo.setSourceOrderNo(record.getSourceOrderNo());
        vo.setSourceOrderId(record.getSourceOrderId());
        vo.setSourceStatus(record.getSourceStatus());
        vo.setSyncStatus(record.getSyncStatus());
        vo.setErpOrderId(record.getErpOrderId());
        vo.setRetryCount(record.getRetryCount());
        vo.setNextRetryTime(record.getNextRetryTime());
        vo.setLastError(record.getLastError());
        vo.setLastAction(record.getLastAction());
        vo.setLastActionTime(record.getLastActionTime());
        vo.setCreateTime(record.getCreateTime());
        vo.setUpdateTime(record.getUpdateTime());
        if (includeRawPayload) {
            vo.setRawPayload(record.getRawPayload());
        }
        return vo;
    }
}

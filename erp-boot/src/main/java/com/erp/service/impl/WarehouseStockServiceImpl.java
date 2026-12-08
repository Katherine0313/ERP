package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.StockChangeCmd;
import com.erp.dto.WarehouseStockAdjustDTO;
import com.erp.dto.WarehouseStockFlowQueryDTO;
import com.erp.dto.WarehouseStockPolicyDTO;
import com.erp.dto.WarehouseStockQueryDTO;
import com.erp.entity.RetailStock;
import com.erp.mapper.StockMapper;
import com.erp.mapper.WarehouseReportMapper;
import com.erp.mapper.WarehouseStockFlowMapper;
import com.erp.mapper.WarehouseStockMapper;
import com.erp.service.DepotService;
import com.erp.service.StockService;
import com.erp.service.WarehouseStockService;
import com.erp.vo.WarehouseInOutReportVO;
import com.erp.vo.WarehouseStockFlowVO;
import com.erp.vo.WarehouseStockSummaryVO;
import com.erp.vo.WarehouseStockVO;
import com.erp.vo.WarehouseWarningVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 仓储库存查询与维护。所有库存写入仍只经 StockService。 */
@Service
public class WarehouseStockServiceImpl implements WarehouseStockService {

    private static final String BIZ_ADJUST = "ADJUST";
    private static final DateTimeFormatter BIZ_NO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Resource
    private WarehouseStockMapper warehouseStockMapper;
    @Resource
    private WarehouseStockFlowMapper warehouseStockFlowMapper;
    @Resource
    private WarehouseReportMapper warehouseReportMapper;
    @Resource
    private StockMapper stockMapper;
    @Resource
    private DepotService depotService;
    @Resource
    private StockService stockService;

    @Override
    public PageResult<WarehouseStockVO> page(WarehouseStockQueryDTO query) {
        WarehouseStockQueryDTO q = query == null ? new WarehouseStockQueryDTO() : query;
        q.setDepotId(depotService.resolveDepotId(q.getDepotId()));
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1
                ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);

        long total = warehouseStockMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, warehouseStockMapper.selectPage(
                q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    public List<WarehouseStockSummaryVO> summary() {
        return warehouseStockMapper.selectSummary();
    }

    @Override
    public PageResult<WarehouseStockFlowVO> flowPage(WarehouseStockFlowQueryDTO query) {
        WarehouseStockFlowQueryDTO q = query == null ? new WarehouseStockFlowQueryDTO() : query;
        q.setDepotId(depotService.resolveDepotId(q.getDepotId()));
        if (q.getBizType() != null) {
            String type = q.getBizType().trim().toUpperCase();
            q.setBizType(type.isEmpty() ? null : type);
        }
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        if (q.getBizDateStart() != null && q.getBizDateEnd() != null
                && q.getBizDateStart().isAfter(q.getBizDateEnd())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "开始日期不能晚于结束日期");
        }
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1
                ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);

        long total = warehouseStockFlowMapper.countFlowPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, warehouseStockFlowMapper.selectFlowPage(
                q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    public List<WarehouseStockVO> snapshot(Long depotId) {
        return warehouseStockMapper.selectSnapshot(depotService.resolveDepotId(depotId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setPolicy(WarehouseStockPolicyDTO dto) {
        if (dto == null || dto.getSkuId() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品 SKU 不能为空");
        }
        Long depotId = depotService.resolveDepotId(dto.getDepotId());
        LocalDateTime now = LocalDateTime.now();
        stockService.ensureRow(depotId, dto.getSkuId(), now);
        warehouseStockMapper.upsertPolicy(depotId, dto.getSkuId(),
                dto.getLowQty(), dto.getHighQty());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjust(WarehouseStockAdjustDTO dto) {
        if (dto == null || dto.getSkuId() == null || dto.getTargetQty() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "调整参数不完整");
        }
        if (dto.getTargetQty().signum() < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "调整后数量不能为负");
        }
        Long depotId = depotService.resolveDepotId(dto.getDepotId());
        LocalDateTime now = LocalDateTime.now();
        stockService.ensureRow(depotId, dto.getSkuId(), now);
        RetailStock before = stockMapper.selectByDepotAndSku(depotId, dto.getSkuId());
        BigDecimal avgCost = before == null || before.getAvgCost() == null
                ? BigDecimal.ZERO : before.getAvgCost();
        BigDecimal targetQty = dto.getTargetQty().setScale(4, RoundingMode.HALF_UP);
        BigDecimal targetAmount = targetQty.multiply(avgCost).setScale(6, RoundingMode.HALF_UP);

        StockChangeCmd cmd = new StockChangeCmd();
        cmd.setDepotId(depotId);
        cmd.setSkuId(dto.getSkuId());
        cmd.setBizType(BIZ_ADJUST);
        cmd.setBizNo("调整-" + now.format(BIZ_NO_FORMATTER));
        cmd.setBizTime(now);
        cmd.setTargetQty(targetQty);
        cmd.setTargetAmount(targetAmount);
        cmd.setRemark(dto.getReason());
        cmd.setNow(now);
        cmd.setOperator(AdminContext.getAdminId());
        stockService.adjustTo(cmd);
    }

    @Override
    public List<WarehouseWarningVO> warning() {
        return warehouseStockMapper.selectWarning(null);
    }

    @Override
    public List<WarehouseInOutReportVO> inOutReport(Long depotId, LocalDateTime start,
                                                    LocalDateTime end, String keyword) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "开始日期不能晚于结束日期");
        }
        return warehouseReportMapper.selectInOut(depotService.resolveDepotId(depotId),
                start, end, keyword == null ? null : keyword.trim());
    }
}

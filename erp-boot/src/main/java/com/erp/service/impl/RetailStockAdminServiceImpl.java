package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.RetailStockAdjustDTO;
import com.erp.dto.RetailStockFlowQueryDTO;
import com.erp.entity.RetailStock;
import com.erp.entity.RetailStockFlow;
import com.erp.mapper.RetailStockFlowMapper;
import com.erp.mapper.RetailStockMapper;
import com.erp.service.RetailStockAdminService;
import com.erp.vo.RetailStockFlowVO;
import com.erp.vo.RetailStockListResultVO;
import com.erp.vo.RetailStockListVO;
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

/** 零售库存期初 / 调整。 */
@Service
public class RetailStockAdminServiceImpl implements RetailStockAdminService {

    private static final String BIZ_OPENING = "OPENING";
    private static final String BIZ_ADJUST = "ADJUST";
    private static final String MODE_DELTA = "DELTA";
    private static final DateTimeFormatter BIZ_NO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Resource
    private RetailStockMapper retailStockMapper;
    @Resource
    private RetailStockFlowMapper retailStockFlowMapper;

    @Override
    public RetailStockListResultVO list(Long depotId, String skuKeyword, Integer pageNum, Integer pageSize) {
        String keyword = skuKeyword == null ? null : skuKeyword.trim();
        int num = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        boolean openingDone = retailStockFlowMapper.countByBizType(depotId, BIZ_OPENING) > 0;
        long total = retailStockMapper.countList(depotId, keyword);
        if (total == 0) {
            return RetailStockListResultVO.of(openingDone, 0L, List.of());
        }
        List<RetailStockListVO> rows = retailStockMapper.selectList(
                depotId, keyword, (num - 1) * size, size);
        return RetailStockListResultVO.of(openingDone, total, rows);
    }

    @Override
    public PageResult<RetailStockFlowVO> flowPage(RetailStockFlowQueryDTO query) {
        RetailStockFlowQueryDTO q = query == null ? new RetailStockFlowQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1
                ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);

        long total = retailStockFlowMapper.countFlowPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        List<RetailStockFlowVO> records = retailStockFlowMapper.selectFlowPage(
                q, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    @Transactional
    public void adjust(RetailStockAdjustDTO dto) {
        String bizType = dto.getBizType().trim().toUpperCase();
        if (!BIZ_OPENING.equals(bizType) && !BIZ_ADJUST.equals(bizType)) {
            throw badRequest("业务类型只能是 OPENING 或 ADJUST");
        }
        boolean delta = MODE_DELTA.equalsIgnoreCase(dto.getAdjustMode());
        LocalDateTime now = LocalDateTime.now();
        Long depotId = dto.getDepotId();

        // 期初全表只允许执行一次；校验必须在任何写操作之前
        if (BIZ_OPENING.equals(bizType)
                && retailStockFlowMapper.countByBizType(depotId, BIZ_OPENING) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "该门店已执行过期初录入，请使用库存调整");
        }

        List<RetailStockFlow> flows = new ArrayList<>();
        for (RetailStockAdjustDTO.Item it : dto.getItems()) {
            retailStockMapper.ensureRow(depotId, it.getSkuId(), now);
            RetailStock before = retailStockMapper.selectByDepotAndSku(depotId, it.getSkuId());

            BigDecimal targetQty = it.getTargetQty() == null ? BigDecimal.ZERO : it.getTargetQty();
            BigDecimal targetAmount = it.getTargetAmount();

            if (delta) {
                BigDecimal beforeQty = before == null ? BigDecimal.ZERO : zeroIfNull(before.getQty());
                BigDecimal beforeAmount = before == null ? BigDecimal.ZERO : zeroIfNull(before.getAmount());
                BigDecimal avgCost = before == null ? BigDecimal.ZERO : zeroIfNull(before.getAvgCost());
                targetQty = beforeQty.add(targetQty);
                targetAmount = targetAmount == null
                        ? beforeAmount.add(it.getTargetQty().multiply(avgCost))
                        : beforeAmount.add(targetAmount);
            } else if (targetAmount == null) {
                // 期初：没给金额就 0；调整：按当前均价 * targetQty
                if (BIZ_OPENING.equals(bizType)) {
                    targetAmount = BigDecimal.ZERO;
                } else {
                    BigDecimal avg = before == null ? BigDecimal.ZERO : zeroIfNull(before.getAvgCost());
                    targetAmount = targetQty.multiply(avg).setScale(6, RoundingMode.HALF_UP);
                }
            }

            if (targetQty.signum() < 0) {
                throw badRequest("调整后数量不能为负：skuId=" + it.getSkuId());
            }

            // 调整模式下目标值与现值一致则跳过，避免留 0 变动流水；期初必须落流水以锁定「已期初」
            if (!BIZ_OPENING.equals(bizType) && before != null
                    && sameValue(before.getQty(), targetQty)
                    && sameValue(before.getAmount(), targetAmount)) {
                continue;
            }

            int rows = retailStockMapper.adjust(depotId, it.getSkuId(), targetQty, targetAmount, now);
            if (rows == 0) {
                throw badRequest("库存行不存在：skuId=" + it.getSkuId());
            }

            RetailStockFlow flow = new RetailStockFlow();
            flow.setBizType(bizType);
            // 期初/调整没有独立单据，biz_id / biz_no 不能为空（表结构 NOT NULL）
            flow.setBizId(0L);
            flow.setBizNo((BIZ_OPENING.equals(bizType) ? "期初-" : "调整-")
                    + now.format(BIZ_NO_FORMATTER));
            flow.setDirection("ADJUST");
            flow.setDepotId(depotId);
            flow.setProductId(before == null ? null : before.getProductId());
            flow.setSkuId(it.getSkuId());
            // 流水记录调整后的数量和金额
            flow.setQty(targetQty);
            flow.setPrice(targetQty.signum() == 0 ? BigDecimal.ZERO
                    : targetAmount.divide(targetQty, 6, RoundingMode.HALF_UP));
            flow.setAmount(targetAmount);
            flow.setCostPrice(flow.getPrice());
            flow.setCostAmount(targetAmount);
            flow.setStockQtyAfter(targetQty);
            flow.setStockAmountAfter(targetAmount);
            flow.setBizTime(now);
            flow.setRemark(it.getRemark());
            flow.setCreateTime(now);
            flows.add(flow);
        }
        if (!flows.isEmpty()) {
            retailStockFlowMapper.batchInsert(flows);
        }
    }

    private static boolean sameValue(BigDecimal a, BigDecimal b) {
        BigDecimal left = zeroIfNull(a);
        BigDecimal right = zeroIfNull(b);
        return left.compareTo(right) == 0;
    }

    private static BigDecimal zeroIfNull(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private BusinessException badRequest(String msg) {
        return new BusinessException(HttpStatus.BAD_REQUEST, msg);
    }
}

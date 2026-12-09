package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.dto.ReportQueryDTO;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * 报表通用处理：日期区间默认值与校验、分页归一化、方向校验。
 *
 * <p>日期默认「近 30 天」，避免不传条件时全表扫描；区间上限一年。
 */
final class ReportSupport {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final Set<String> DIRECTIONS = Set.of("IN", "OUT");

    private ReportSupport() {
    }

    static LocalDateTime start(ReportQueryDTO query) {
        LocalDate date = query.getStartDate() == null
                ? LocalDate.now().minusDays(29) : query.getStartDate();
        return date.atStartOfDay();
    }

    /** 结束日按「次日零点」做开区间，SQL 里统一用 &lt; end */
    static LocalDateTime endExclusive(ReportQueryDTO query) {
        LocalDate date = query.getEndDate() == null ? LocalDate.now() : query.getEndDate();
        return date.plusDays(1).atStartOfDay();
    }

    static void checkRange(ReportQueryDTO query) {
        if (query.getStartDate() != null && query.getEndDate() != null) {
            if (query.getStartDate().isAfter(query.getEndDate())) {
                throw badRequest("开始日期不能晚于结束日期");
            }
            if (ChronoUnit.DAYS.between(query.getStartDate(), query.getEndDate()) > 366) {
                throw badRequest("查询区间不能超过一年，请分批查询");
            }
        }
    }

    static void requireDirection(String direction) {
        if (direction == null || !DIRECTIONS.contains(direction)) {
            throw badRequest("方向只能是 IN 或 OUT");
        }
    }

    static int pageNum(ReportQueryDTO query) {
        return query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
    }

    static int pageSize(ReportQueryDTO query) {
        return query.getPageSize() == null || query.getPageSize() < 1
                ? 20 : Math.min(query.getPageSize(), 100);
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static BigDecimal scale2(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    static BigDecimal nvl(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    static long nvl(Long value) {
        return value == null ? 0L : value;
    }

    static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }
}

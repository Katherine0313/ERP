package com.erp.service.impl;

import com.erp.common.exception.BusinessException;
import com.erp.mapper.FinanceNumberMapper;
import com.erp.service.FinanceNumberService;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class FinanceNumberServiceImpl implements FinanceNumberService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Resource
    private FinanceNumberMapper financeNumberMapper;

    @Override
    public String next(String bizType, String prefix, LocalDateTime now) {
        LocalDateTime time = now == null ? LocalDateTime.now() : now;
        String date = DATE_FORMAT.format(time);
        String sequenceKey = bizType.trim().toLowerCase(Locale.ROOT) + "_" + date;
        financeNumberMapper.increaseSequence(sequenceKey, time);
        Long sequence = financeNumberMapper.selectSequence(sequenceKey);
        if (sequence == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "财务单号生成失败");
        }
        return prefix.trim().toUpperCase(Locale.ROOT) + date + String.format("%06d", sequence);
    }
}

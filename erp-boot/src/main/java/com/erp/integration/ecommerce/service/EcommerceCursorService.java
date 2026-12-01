package com.erp.integration.ecommerce.service;

import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.entity.SalesSyncCursor;
import com.erp.integration.ecommerce.mapper.SalesSyncCursorMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class EcommerceCursorService {

    private final EcommerceIntegrationProperties properties;
    private final SalesSyncCursorMapper cursorMapper;

    public EcommerceCursorService(EcommerceIntegrationProperties properties,
                                  SalesSyncCursorMapper cursorMapper) {
        this.properties = properties;
        this.cursorMapper = cursorMapper;
    }

    @Transactional
    public SalesSyncCursor getOrCreate() {
        LocalDateTime initial = properties.getInitialCursor() == null
                ? LocalDateTime.of(2000, 1, 1, 0, 0) : properties.getInitialCursor();
        cursorMapper.insertIgnore(properties.getSourceSystem(), initial);
        SalesSyncCursor cursor = cursorMapper.selectBySourceSystem(properties.getSourceSystem());
        if (cursor == null) {
            throw new IllegalStateException("电商同步游标初始化失败");
        }
        return cursor;
    }

    @Transactional
    public void advance(LocalDateTime updatedAt, Long id) {
        cursorMapper.upsert(properties.getSourceSystem(), updatedAt, id, LocalDateTime.now());
    }
}

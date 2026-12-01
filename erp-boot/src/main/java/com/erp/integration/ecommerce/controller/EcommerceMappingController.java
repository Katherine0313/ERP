package com.erp.integration.ecommerce.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.integration.ecommerce.dto.EcommerceMappingOptionVO;
import com.erp.integration.ecommerce.dto.EcommerceMappingSaveDTO;
import com.erp.integration.ecommerce.dto.EcommerceMappingVO;
import com.erp.integration.ecommerce.service.EcommerceMappingService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/sale/integration/ecommerce/mappings")
public class EcommerceMappingController {

    private final EcommerceMappingService mappingService;

    public EcommerceMappingController(EcommerceMappingService mappingService) {
        this.mappingService = mappingService;
    }

    @GetMapping
    public Result<PageResult<EcommerceMappingVO>> page(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String sourceKey,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(mappingService.page(entityType, sourceKey, pageNum, pageSize));
    }

    @PostMapping
    public Result<Long> create(@RequestBody EcommerceMappingSaveDTO dto) {
        return Result.success(mappingService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody EcommerceMappingSaveDTO dto) {
        mappingService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        mappingService.delete(id);
        return Result.success();
    }

    @GetMapping("/options")
    public Result<List<EcommerceMappingOptionVO>> options(
            @RequestParam String entityType,
            @RequestParam(required = false) String keyword) {
        return Result.success(mappingService.options(entityType, keyword));
    }
}

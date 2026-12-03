package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.RetailStockAdjustDTO;
import com.erp.dto.RetailStockFlowQueryDTO;
import com.erp.service.RetailStockAdminService;
import com.erp.vo.RetailStockFlowVO;
import com.erp.vo.RetailStockListResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 零售库存期初与调整。 */
@Tag(name = "零售管理-库存", description = "库存期初、调整、列表与流水查询")
@RequestMapping("/api/admin/retail/stock")
@RestController
public class RetailStockAdminController {

    @Resource
    private RetailStockAdminService retailStockAdminService;

    @Operation(summary = "库存列表（分页，JOIN SKU / 商品名称），并返回期初是否已执行")
    @GetMapping("/list")
    public Result<RetailStockListResultVO> list(
            @RequestParam(defaultValue = "0") Long depotId,
            @RequestParam(required = false) String skuKeyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.success(retailStockAdminService.list(depotId, skuKeyword, pageNum, pageSize));
    }

    @Operation(summary = "库存流水分页")
    @GetMapping("/flow/page")
    public Result<PageResult<RetailStockFlowVO>> flowPage(RetailStockFlowQueryDTO query) {
        return Result.success(retailStockAdminService.flowPage(query));
    }

    @Operation(summary = "期初录入 / 调整库存")
    @PostMapping("/adjust")
    public Result<Void> adjust(@RequestBody @Valid RetailStockAdjustDTO dto) {
        retailStockAdminService.adjust(dto);
        return Result.success();
    }
}

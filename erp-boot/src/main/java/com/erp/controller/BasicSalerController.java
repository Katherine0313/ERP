package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.BasicSalerQueryDTO;
import com.erp.dto.BasicSalerSaveDTO;
import com.erp.service.BasicSalerService;
import com.erp.vo.BasicSalerVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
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

/** 销售员档案管理接口。 */
@Tag(name = "基础资料-销售员", description = "销售员档案维护")
@RequestMapping("/api/admin/saler")
@RestController
public class BasicSalerController {

    @Resource
    private BasicSalerService basicSalerService;

    @Operation(summary = "分页查询销售员")
    @GetMapping("/page")
    public Result<PageResult<BasicSalerVO>> page(BasicSalerQueryDTO query) {
        return Result.success(basicSalerService.page(query));
    }

    @Operation(summary = "启用销售员下拉")
    @GetMapping("/list")
    public Result<List<BasicSalerVO>> listOptions() {
        return Result.success(basicSalerService.listOptions());
    }

    @Operation(summary = "销售员详情")
    @GetMapping("/{id}")
    public Result<BasicSalerVO> detail(@PathVariable Long id) {
        return Result.success(basicSalerService.detail(id));
    }

    @Operation(summary = "新增销售员")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid BasicSalerSaveDTO dto) {
        basicSalerService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改销售员")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid BasicSalerSaveDTO dto) {
        basicSalerService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "启用/停用销售员")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Boolean enabled) {
        basicSalerService.updateStatus(id, enabled);
        return Result.success();
    }

    @Operation(summary = "删除销售员（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        basicSalerService.delete(id);
        return Result.success();
    }
}

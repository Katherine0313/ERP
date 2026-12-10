package com.erp.controller;

import com.erp.annotation.Log;
import com.erp.annotation.RequiresPermission;
import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.SysDictDataSaveDTO;
import com.erp.dto.SysDictTypeQueryDTO;
import com.erp.dto.SysDictTypeSaveDTO;
import com.erp.service.SysDictService;
import com.erp.vo.SysDictDataVO;
import com.erp.vo.SysDictOptionVO;
import com.erp.vo.SysDictTypeVO;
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

/** 系统管理-字典管理接口。 */
@Tag(name = "系统管理-字典", description = "字典类型与字典项")
@RequestMapping("/api/admin/system/dict")
@RestController
public class SysDictController {

    @Resource
    private SysDictService sysDictService;

    @Operation(summary = "字典类型分页")
    @RequiresPermission("system:dict:list")
    @GetMapping("/type/page")
    public Result<PageResult<SysDictTypeVO>> typePage(SysDictTypeQueryDTO query) {
        return Result.success(sysDictService.typePage(query));
    }

    @Operation(summary = "新增字典类型")
    @RequiresPermission("system:dict:add")
    @Log(module = "字典管理", action = "新增字典类型", bizType = "sys_dict_type")
    @PostMapping("/type")
    public Result<Void> createType(@RequestBody @Valid SysDictTypeSaveDTO dto) {
        sysDictService.createType(dto);
        return Result.success();
    }

    @Operation(summary = "修改字典类型")
    @RequiresPermission("system:dict:edit")
    @Log(module = "字典管理", action = "修改字典类型", bizType = "sys_dict_type")
    @PutMapping("/type/{id}")
    public Result<Void> updateType(@PathVariable Long id, @RequestBody @Valid SysDictTypeSaveDTO dto) {
        sysDictService.updateType(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除字典类型（软删除）")
    @RequiresPermission("system:dict:del")
    @Log(module = "字典管理", action = "删除字典类型", bizType = "sys_dict_type")
    @DeleteMapping("/type/{id}")
    public Result<Void> deleteType(@PathVariable Long id) {
        sysDictService.deleteType(id);
        return Result.success();
    }

    @Operation(summary = "字典项列表（管理页）")
    @RequiresPermission("system:dict:list")
    @GetMapping("/data/list")
    public Result<List<SysDictDataVO>> dataList(@RequestParam String dictType) {
        return Result.success(sysDictService.dataList(dictType));
    }

    @Operation(summary = "字典下拉项（业务页面用，登录即可）")
    @GetMapping("/options")
    public Result<List<SysDictOptionVO>> options(@RequestParam String dictType) {
        return Result.success(sysDictService.options(dictType));
    }

    @Operation(summary = "新增字典项")
    @RequiresPermission("system:dict:add")
    @Log(module = "字典管理", action = "新增字典项", bizType = "sys_dict_data")
    @PostMapping("/data")
    public Result<Void> createData(@RequestBody @Valid SysDictDataSaveDTO dto) {
        sysDictService.createData(dto);
        return Result.success();
    }

    @Operation(summary = "修改字典项")
    @RequiresPermission("system:dict:edit")
    @Log(module = "字典管理", action = "修改字典项", bizType = "sys_dict_data")
    @PutMapping("/data/{id}")
    public Result<Void> updateData(@PathVariable Long id, @RequestBody @Valid SysDictDataSaveDTO dto) {
        sysDictService.updateData(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除字典项（软删除）")
    @RequiresPermission("system:dict:del")
    @Log(module = "字典管理", action = "删除字典项", bizType = "sys_dict_data")
    @DeleteMapping("/data/{id}")
    public Result<Void> deleteData(@PathVariable Long id) {
        sysDictService.deleteData(id);
        return Result.success();
    }
}

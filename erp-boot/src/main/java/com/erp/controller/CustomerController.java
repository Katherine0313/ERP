package com.erp.controller;

import com.erp.common.result.PageResult;
import com.erp.common.result.Result;
import com.erp.dto.CustomerBatchStatusDTO;
import com.erp.dto.CustomerQueryDTO;
import com.erp.dto.CustomerSaveDTO;
import com.erp.service.CustomerService;
import com.erp.vo.CustomerDetailVO;
import com.erp.vo.CustomerImportResultVO;
import com.erp.vo.CustomerListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** 客户档案管理接口。 */
@Tag(name = "基础资料-客户信息", description = "客户档案维护")
@RequestMapping("/api/admin/customer")
@RestController
public class CustomerController {

    private static final String XLSX_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Resource
    private CustomerService customerService;

    @Operation(summary = "分页查询客户")
    @GetMapping("/page")
    public Result<PageResult<CustomerListVO>> page(CustomerQueryDTO query) {
        return Result.success(customerService.page(query));
    }

    @Operation(summary = "客户详情")
    @GetMapping("/{id}")
    public Result<CustomerDetailVO> detail(@PathVariable Long id) {
        return Result.success(customerService.detail(id));
    }

    @Operation(summary = "启用客户下拉")
    @GetMapping("/list")
    public Result<List<CustomerListVO>> listOptions(@RequestParam(required = false) String keyword) {
        return Result.success(customerService.listOptions(keyword));
    }

    @Operation(summary = "新增客户")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid CustomerSaveDTO dto) {
        customerService.create(dto);
        return Result.success();
    }

    @Operation(summary = "修改客户")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid CustomerSaveDTO dto) {
        customerService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除客户（软删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return Result.success();
    }

    @Operation(summary = "启用/停用客户")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Boolean enabled) {
        customerService.updateStatus(id, enabled);
        return Result.success();
    }

    @Operation(summary = "批量启用/停用客户")
    @PutMapping("/batch-status")
    public Result<Void> batchStatus(@RequestBody @Valid CustomerBatchStatusDTO dto) {
        customerService.batchUpdateStatus(dto.getIds(), dto.getEnabled());
        return Result.success();
    }

    @Operation(summary = "导出客户 Excel")
    @GetMapping(value = "/export", produces = XLSX_MEDIA_TYPE)
    public ResponseEntity<byte[]> export(CustomerQueryDTO query) {
        return xlsx("客户信息.xlsx", customerService.exportExcel(query));
    }

    @Operation(summary = "导入客户 Excel（只新增，不更新已有客户）")
    @PostMapping("/import")
    public Result<CustomerImportResultVO> importExcel(@RequestParam("file") MultipartFile file) {
        return Result.success(customerService.importExcel(file));
    }

    @Operation(summary = "下载客户导入模板")
    @GetMapping(value = "/import/template", produces = XLSX_MEDIA_TYPE)
    public ResponseEntity<byte[]> importTemplate() {
        return xlsx("客户导入模板.xlsx", customerService.importTemplate());
    }

    private ResponseEntity<byte[]> xlsx(String filename, byte[] bytes) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(XLSX_MEDIA_TYPE))
                .body(bytes);
    }
}

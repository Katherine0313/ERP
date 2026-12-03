package com.erp.controller;

import com.erp.common.result.Result;
import com.erp.dto.CustomerChannelSaveDTO;
import com.erp.service.CustomerChannelService;
import com.erp.vo.CustomerChannelVO;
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

/** 客户渠道账号（电商 / 门店 / 手工）。 */
@Tag(name = "基础资料-客户渠道", description = "客户在各渠道的账号绑定与解绑")
@RequestMapping("/api/admin/customer/{customerId}/channels")
@RestController
public class CustomerChannelController {

    @Resource
    private CustomerChannelService customerChannelService;

    @Operation(summary = "客户渠道账号列表")
    @GetMapping
    public Result<List<CustomerChannelVO>> list(@PathVariable Long customerId) {
        return Result.success(customerChannelService.listByCustomer(customerId));
    }

    @Operation(summary = "新增渠道账号绑定")
    @PostMapping
    public Result<Void> create(@PathVariable Long customerId,
                               @RequestBody @Valid CustomerChannelSaveDTO dto) {
        customerChannelService.create(customerId, dto);
        return Result.success();
    }

    @Operation(summary = "启用 / 停用渠道账号")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long customerId,
                                     @PathVariable Long id,
                                     @RequestParam Boolean enabled) {
        customerChannelService.updateEnabled(customerId, id, enabled);
        return Result.success();
    }

    @Operation(summary = "解绑渠道账号")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long customerId, @PathVariable Long id) {
        customerChannelService.delete(customerId, id);
        return Result.success();
    }
}

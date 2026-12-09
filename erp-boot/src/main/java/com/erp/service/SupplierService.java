package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SupplierQueryDTO;
import com.erp.dto.SupplierSaveDTO;
import com.erp.entity.Supplier;
import com.erp.vo.SupplierVO;

import java.util.List;

/** 供应商档案服务。 */
public interface SupplierService {

    PageResult<SupplierVO> page(SupplierQueryDTO query);

    /** 启用供应商下拉，按名称/编号/联系人/手机号过滤 */
    List<SupplierVO> listOptions(String keyword);

    Supplier detail(Long id);

    /** 取供应商实体供采购单据引用，不存在或停用时抛业务异常 */
    Supplier getEnabled(Long id);

    Long create(SupplierSaveDTO dto);

    void update(Long id, SupplierSaveDTO dto);

    void updateStatus(Long id, Boolean enabled);

    void delete(Long id);
}

package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.CustomerQueryDTO;
import com.erp.dto.CustomerSaveDTO;
import com.erp.vo.CustomerDetailVO;
import com.erp.vo.CustomerImportResultVO;
import com.erp.vo.CustomerListVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** 客户档案服务。 */
public interface CustomerService {

    PageResult<CustomerListVO> page(CustomerQueryDTO query);

    CustomerDetailVO detail(Long id);

    List<CustomerListVO> listOptions(String keyword);

    void create(CustomerSaveDTO dto);

    void update(Long id, CustomerSaveDTO dto);

    void delete(Long id);

    void updateStatus(Long id, Boolean enabled);

    void batchUpdateStatus(List<Long> ids, Boolean enabled);

    byte[] exportExcel(CustomerQueryDTO query);

    CustomerImportResultVO importExcel(MultipartFile file);

    byte[] importTemplate();
}

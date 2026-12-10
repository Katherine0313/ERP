package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SysDictDataSaveDTO;
import com.erp.dto.SysDictTypeQueryDTO;
import com.erp.dto.SysDictTypeSaveDTO;
import com.erp.vo.SysDictDataVO;
import com.erp.vo.SysDictOptionVO;
import com.erp.vo.SysDictTypeVO;

import java.util.List;

/** 字典管理：类型 + 字典项。 */
public interface SysDictService {

    PageResult<SysDictTypeVO> typePage(SysDictTypeQueryDTO query);

    void createType(SysDictTypeSaveDTO dto);

    void updateType(Long id, SysDictTypeSaveDTO dto);

    void deleteType(Long id);

    /** 管理页：某类型下全部字典项 */
    List<SysDictDataVO> dataList(String dictType);

    /** 业务页面下拉：某类型下启用项 */
    List<SysDictOptionVO> options(String dictType);

    void createData(SysDictDataSaveDTO dto);

    void updateData(Long id, SysDictDataSaveDTO dto);

    void deleteData(Long id);
}

package com.erp.mapper;

import com.erp.dto.CustomerQueryDTO;
import com.erp.entity.Customer;
import com.erp.vo.CustomerListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** basic_customer Mapper，SQL 位于 resources/mapper/CustomerMapper.xml。 */
@Mapper
public interface CustomerMapper {

    List<CustomerListVO> selectPage(@Param("tenantId") Long tenantId,
                                    @Param("query") CustomerQueryDTO query,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    long countPage(@Param("tenantId") Long tenantId, @Param("query") CustomerQueryDTO query);

    List<Customer> selectForExport(@Param("tenantId") Long tenantId,
                                   @Param("query") CustomerQueryDTO query);

    List<CustomerListVO> selectOptions(@Param("tenantId") Long tenantId,
                                       @Param("keyword") String keyword);

    Customer selectById(@Param("tenantId") Long tenantId, @Param("id") Long id);

    int countByName(@Param("tenantId") Long tenantId,
                    @Param("name") String name,
                    @Param("excludeId") Long excludeId);

    /** 租户内排序值是否重复（排除自身） */
    int countBySort(@Param("tenantId") Long tenantId,
                    @Param("sort") Integer sort,
                    @Param("excludeId") Long excludeId);

    /** 租户内最大排序值，用于留空时自动排到末尾 */
    int selectMaxSort(@Param("tenantId") Long tenantId);

    int countByCustomerNo(@Param("tenantId") Long tenantId,
                          @Param("customerNo") String customerNo,
                          @Param("excludeId") Long excludeId);

    int insert(Customer customer);

    int update(Customer customer);

    int updateCustomerNo(@Param("tenantId") Long tenantId,
                         @Param("id") Long id,
                         @Param("customerNo") String customerNo);

    int updateEnabled(@Param("tenantId") Long tenantId,
                      @Param("id") Long id,
                      @Param("enabled") Boolean enabled,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);

    int batchUpdateEnabled(@Param("tenantId") Long tenantId,
                           @Param("ids") List<Long> ids,
                           @Param("enabled") Boolean enabled,
                           @Param("updatedBy") Long updatedBy,
                           @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("tenantId") Long tenantId,
                   @Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);
}

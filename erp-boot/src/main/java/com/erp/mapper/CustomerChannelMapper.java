package com.erp.mapper;

import com.erp.entity.CustomerChannel;
import com.erp.vo.CustomerChannelVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** basic_customer_channel Mapper，SQL 位于 resources/mapper/CustomerChannelMapper.xml。 */
@Mapper
public interface CustomerChannelMapper {

    List<CustomerChannelVO> selectByCustomer(@Param("tenantId") Long tenantId,
                                             @Param("customerId") Long customerId);

    CustomerChannel selectById(@Param("tenantId") Long tenantId, @Param("id") Long id);

    /** 按渠道账号反查客户，供电商同步识别老客户使用；只认启用状态。 */
    Long selectCustomerIdByAccount(@Param("tenantId") Long tenantId,
                                   @Param("channel") String channel,
                                   @Param("channelAccount") String channelAccount);

    /** 唯一键占用查询，带客户名称用于提示。 */
    CustomerChannelVO selectBound(@Param("tenantId") Long tenantId,
                                  @Param("channel") String channel,
                                  @Param("channelAccount") String channelAccount);

    int insert(CustomerChannel channel);

    int updateEnabled(@Param("tenantId") Long tenantId,
                      @Param("customerId") Long customerId,
                      @Param("id") Long id,
                      @Param("enabled") Boolean enabled);

    int deleteById(@Param("tenantId") Long tenantId,
                   @Param("customerId") Long customerId,
                   @Param("id") Long id);
}

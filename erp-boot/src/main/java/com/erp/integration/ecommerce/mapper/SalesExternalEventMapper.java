package com.erp.integration.ecommerce.mapper;

import com.erp.integration.ecommerce.dto.EcommerceEventVO;
import com.erp.integration.ecommerce.entity.SalesExternalEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** sales_external_event Mapper。 */
@Mapper
public interface SalesExternalEventMapper {

    int insert(SalesExternalEvent event);

    SalesExternalEvent selectById(@Param("id") Long id);

    SalesExternalEvent selectByEventId(@Param("sourceSystem") String sourceSystem,
                                       @Param("eventId") String eventId);

    long countPage(@Param("processStatus") String processStatus,
                   @Param("sourceOrderNo") String sourceOrderNo);

    List<EcommerceEventVO> selectPage(@Param("processStatus") String processStatus,
                                      @Param("sourceOrderNo") String sourceOrderNo,
                                      @Param("offset") int offset,
                                      @Param("size") int size);

    int updateProcessResult(@Param("id") Long id,
                            @Param("processStatus") String processStatus,
                            @Param("lastError") String lastError,
                            @Param("updateTime") LocalDateTime updateTime);
}

package com.erp.mapper;

import com.erp.dto.DepotQueryDTO;
import com.erp.entity.Depot;
import com.erp.vo.DepotVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** basic_depot Mapper，SQL 位于 resources/mapper/DepotMapper.xml。 */
@Mapper
public interface DepotMapper {

    List<DepotVO> selectPage(@Param("query") DepotQueryDTO query,
                             @Param("offset") int offset,
                             @Param("size") int size);

    long countPage(@Param("query") DepotQueryDTO query);

    /** 仓库下拉，可按类型与启用状态过滤 */
    List<DepotVO> selectOptions(@Param("depotType") String depotType,
                                @Param("enabled") Boolean enabled);

    Depot selectById(@Param("id") Long id);

    /** 当前默认仓，resolveDepotId 用它兜底 */
    Depot selectDefault();

    /** 锁住默认仓行，保证切换默认仓时串行执行 */
    List<Long> lockDefaultRows();

    int countByCode(@Param("depotCode") String depotCode, @Param("excludeId") Long excludeId);

    long countActive();

    int selectMaxSort();

    int insert(Depot depot);

    int update(Depot depot);

    int updateEnabled(@Param("id") Long id,
                      @Param("enabled") Boolean enabled,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);

    int clearDefault(@Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int markDefault(@Param("id") Long id,
                    @Param("updatedBy") Long updatedBy,
                    @Param("updateTime") LocalDateTime updateTime);

    int softDelete(@Param("id") Long id,
                   @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy,
                   @Param("updateTime") LocalDateTime updateTime);

    /** 删除前引用检查：历史与软删单据一并计入，不做 is_deleted 过滤 */
    long countStockByDepot(@Param("depotId") Long depotId);

    long countStockFlowByDepot(@Param("depotId") Long depotId);

    long countRetailOrderByDepot(@Param("depotId") Long depotId);

    long countRetailReturnByDepot(@Param("depotId") Long depotId);
}

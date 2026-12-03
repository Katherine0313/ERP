package com.erp.mapper;

import com.erp.dto.RetailReportQueryDTO;
import com.erp.vo.RetailReportByPayVO;
import com.erp.vo.RetailReportBySalerVO;
import com.erp.vo.RetailReportTrendVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 零售统计查询。 */
@Mapper
public interface RetailReportMapper {

    /** 零售额（实收口径） */
    Map<String, Object> selectRetailSummary(@Param("q") RetailReportQueryDTO q);

    /** 应得零售（应收口径） */
    Map<String, Object> selectRetailExpect(@Param("q") RetailReportQueryDTO q);

    /** 退货额（实退口径） */
    Map<String, Object> selectRefundSummary(@Param("q") RetailReportQueryDTO q);

    /** 应退合计 */
    Map<String, Object> selectRefundExpect(@Param("q") RetailReportQueryDTO q);

    /** 零售额按日 */
    List<RetailReportTrendVO> selectRetailTrend(@Param("q") RetailReportQueryDTO q);

    /** 退货额按日 */
    List<RetailReportTrendVO> selectRefundTrend(@Param("q") RetailReportQueryDTO q);

    /** 零售额按收银员 */
    List<RetailReportBySalerVO> selectRetailBySaler(@Param("q") RetailReportQueryDTO q);

    /** 退货额按收银员 */
    List<RetailReportBySalerVO> selectRefundBySaler(@Param("q") RetailReportQueryDTO q);

    /** 零售额按收款方式 */
    List<RetailReportByPayVO> selectRetailByPay(@Param("q") RetailReportQueryDTO q);

    /** 退货额按退款方式 */
    List<RetailReportByPayVO> selectRefundByPay(@Param("q") RetailReportQueryDTO q);
}

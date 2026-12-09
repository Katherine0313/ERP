package com.erp.mapper;

import com.erp.dto.FinanceReceivableQueryDTO;
import com.erp.entity.FinanceReceivable;
import com.erp.vo.CustomerFinanceStatementRecordVO;
import com.erp.vo.CustomerFinanceSummaryVO;
import com.erp.vo.FinanceReceivableReconciliationVO;
import com.erp.vo.FinanceReceivableVO;
import com.erp.vo.SaleOrderPaymentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** finance_receivable Mapper。 */
@Mapper
public interface FinanceReceivableMapper {

    List<FinanceReceivableVO> selectPage(@Param("query") FinanceReceivableQueryDTO query,
                                         @Param("offset") int offset,
                                         @Param("size") int size);

    long countPage(@Param("query") FinanceReceivableQueryDTO query);

    FinanceReceivable selectBySource(@Param("sourceType") String sourceType,
                                     @Param("sourceId") Long sourceId);

    List<FinanceReceivable> selectBySourceIds(@Param("sourceType") String sourceType,
                                              @Param("ids") List<Long> ids);

    FinanceReceivable selectBySourceForUpdate(@Param("sourceType") String sourceType,
                                              @Param("sourceId") Long sourceId);

    FinanceReceivable selectById(@Param("id") Long id);

    FinanceReceivable selectByIdForUpdate(@Param("id") Long id);

    int insert(FinanceReceivable receivable);

    int activateAndSetAmounts(@Param("id") Long id,
                              @Param("orderAmount") BigDecimal orderAmount,
                              @Param("sourceNo") String sourceNo,
                              @Param("customerId") Long customerId,
                              @Param("bizDate") LocalDateTime bizDate,
                              @Param("updatedBy") Long updatedBy,
                              @Param("updateTime") LocalDateTime updateTime);

    int updateActiveAmounts(@Param("id") Long id,
                            @Param("orderAmount") BigDecimal orderAmount,
                            @Param("sourceNo") String sourceNo,
                            @Param("customerId") Long customerId,
                            @Param("bizDate") LocalDateTime bizDate,
                            @Param("updatedBy") Long updatedBy,
                            @Param("updateTime") LocalDateTime updateTime);

    int cancel(@Param("sourceType") String sourceType,
               @Param("sourceId") Long sourceId,
               @Param("updatedBy") Long updatedBy,
               @Param("updateTime") LocalDateTime updateTime);

    int applyReceipt(@Param("id") Long id,
                     @Param("amount") BigDecimal amount,
                     @Param("updatedBy") Long updatedBy,
                     @Param("updateTime") LocalDateTime updateTime);

    int applyRefund(@Param("id") Long id,
                    @Param("amount") BigDecimal amount,
                    @Param("updatedBy") Long updatedBy,
                    @Param("updateTime") LocalDateTime updateTime);

    int reverseReceipt(@Param("id") Long id,
                       @Param("amount") BigDecimal amount,
                       @Param("updatedBy") Long updatedBy,
                       @Param("updateTime") LocalDateTime updateTime);

    int reverseRefund(@Param("id") Long id,
                      @Param("amount") BigDecimal amount,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);

    int applyReturn(@Param("id") Long id,
                    @Param("amount") BigDecimal amount,
                    @Param("updatedBy") Long updatedBy,
                    @Param("updateTime") LocalDateTime updateTime);

    int reverseReturn(@Param("id") Long id,
                      @Param("amount") BigDecimal amount,
                      @Param("updatedBy") Long updatedBy,
                      @Param("updateTime") LocalDateTime updateTime);

    int countEffectiveSettlementBySource(@Param("sourceType") String sourceType,
                                         @Param("sourceId") Long sourceId);

    List<FinanceReceivableVO> selectOpenByCustomer(@Param("customerId") Long customerId,
                                                   @Param("balanceSign") String balanceSign);

    List<SaleOrderPaymentVO> selectPaymentsBySalesOrder(@Param("orderId") Long orderId);

    CustomerFinanceSummaryVO selectCustomerSummary(@Param("customerId") Long customerId);

    BigDecimal selectCustomerOpeningBalance(@Param("customerId") Long customerId,
                                            @Param("dateStart") LocalDate dateStart);

    List<CustomerFinanceStatementRecordVO> selectCustomerStatementRecords(
            @Param("customerId") Long customerId,
            @Param("dateStart") LocalDate dateStart,
            @Param("dateEnd") LocalDate dateEnd);

    List<FinanceReceivableReconciliationVO> selectReconciliationRows();
}

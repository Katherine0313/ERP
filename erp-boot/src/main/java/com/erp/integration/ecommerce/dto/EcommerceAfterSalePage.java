package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.util.List;

/** 电商售后游标分页。 */
@Data
public class EcommerceAfterSalePage {

    private List<EcommerceAfterSale> records;
    private Long nextAfterId;
}

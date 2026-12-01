package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.util.List;

@Data
public class EcommerceOrderDigestPage {

    private List<EcommerceOrderDigest> list;
    private Long nextId;
    private Boolean hasMore;
}

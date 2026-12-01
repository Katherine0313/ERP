package com.erp.integration.ecommerce.dto;

import lombok.Data;

@Data
public class EcommerceApiResponse<T> {

    private Boolean success;
    private String message;
    private String code;
    private T data;
}

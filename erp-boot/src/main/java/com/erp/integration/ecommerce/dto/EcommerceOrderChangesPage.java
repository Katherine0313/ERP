package com.erp.integration.ecommerce.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class EcommerceOrderChangesPage {

    private List<EcommerceOrder> list;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime nextUpdatedAt;
    private Long nextId;
    private Boolean hasMore;
}

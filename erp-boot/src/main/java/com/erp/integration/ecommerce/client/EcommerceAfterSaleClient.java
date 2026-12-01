package com.erp.integration.ecommerce.client;

import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceAfterSale;
import com.erp.integration.ecommerce.dto.EcommerceAfterSalePage;
import com.erp.integration.ecommerce.dto.EcommerceApiResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

/** 电商售后查询客户端（aftersale-service）。 */
@Component
public class EcommerceAfterSaleClient {

    private static final String TOKEN_HEADER = "X-Integration-Token";

    private final EcommerceIntegrationProperties properties;
    private final RestClient restClient;

    public EcommerceAfterSaleClient(RestClient.Builder builder,
                                    EcommerceIntegrationProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = builder
                .requestFactory(requestFactory)
                .baseUrl(resolveBaseUrl(properties))
                .build();
    }

    public EcommerceAfterSalePage fetchByOrderNo(String orderNo) {
        ensureConfigured();
        EcommerceApiResponse<EcommerceAfterSalePage> response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/integration/aftersales")
                            .queryParam("orderNo", orderNo)
                            .queryParam("afterId", 0)
                            .queryParam("limit", 200)
                            .build())
                    .header(TOKEN_HEADER, properties.getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (RestClientResponseException e) {
            throw new EcommerceIntegrationException("电商售后接口HTTP状态异常：" + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new EcommerceIntegrationException("电商售后接口连接或读取超时", e);
        } catch (RestClientException e) {
            throw new EcommerceIntegrationException("电商售后接口响应处理失败", e);
        }
        return requireData(response, "电商售后接口");
    }

    public EcommerceAfterSale fetchDetail(String afterSaleNo) {
        ensureConfigured();
        EcommerceApiResponse<EcommerceAfterSale> response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/integration/aftersales/{afterSaleNo}")
                            .build(afterSaleNo))
                    .header(TOKEN_HEADER, properties.getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (RestClientResponseException e) {
            throw new EcommerceIntegrationException("电商售后详情接口HTTP状态异常：" + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new EcommerceIntegrationException("电商售后详情接口连接或读取超时", e);
        } catch (RestClientException e) {
            throw new EcommerceIntegrationException("电商售后详情接口响应处理失败", e);
        }
        return requireData(response, "电商售后详情接口");
    }

    private <T> T requireData(EcommerceApiResponse<T> response, String apiName) {
        if (response == null) {
            throw new EcommerceIntegrationException(apiName + "响应为空");
        }
        if (!Boolean.TRUE.equals(response.getSuccess())) {
            String reason = response.getMessage() == null || response.getMessage().isBlank()
                    ? response.getCode() : response.getMessage();
            throw new EcommerceIntegrationException(apiName + "业务状态异常：" + reason);
        }
        if (response.getData() == null) {
            throw new EcommerceIntegrationException(apiName + "响应数据为空");
        }
        return response.getData();
    }

    private void ensureConfigured() {
        String baseUrl = resolveBaseUrl(properties);
        if (baseUrl.isBlank()) {
            throw new EcommerceIntegrationException("未配置电商售后接口地址");
        }
        if (properties.getToken() == null || properties.getToken().isBlank()) {
            throw new EcommerceIntegrationException("未配置电商集成令牌");
        }
    }

    private static String resolveBaseUrl(EcommerceIntegrationProperties properties) {
        String value = properties.getAftersaleBaseUrl();
        if (value == null || value.isBlank()) {
            value = properties.getBaseUrl();
        }
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }
}

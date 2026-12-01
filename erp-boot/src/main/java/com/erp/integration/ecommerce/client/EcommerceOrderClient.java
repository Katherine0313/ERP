package com.erp.integration.ecommerce.client;

import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceApiResponse;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceOrderChangesPage;
import com.erp.integration.ecommerce.dto.EcommerceOrderDigestPage;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class EcommerceOrderClient {

    private static final String TOKEN_HEADER = "X-Integration-Token";

    private final EcommerceIntegrationProperties properties;
    private final RestClient restClient;

    public EcommerceOrderClient(RestClient.Builder builder, EcommerceIntegrationProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = builder
                .requestFactory(requestFactory)
                .baseUrl(normalizeBaseUrl(properties.getBaseUrl()))
                .build();
    }

    public EcommerceOrderChangesPage fetchChanges(LocalDateTime updatedAfter, long afterId, int limit) {
        ensureConfigured();
        EcommerceApiResponse<EcommerceOrderChangesPage> response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/integration/orders/changes")
                            .queryParam("updatedAfter", updatedAfter)
                            .queryParam("afterId", afterId)
                            .queryParam("limit", limit)
                            .build())
                    .header(TOKEN_HEADER, properties.getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (RestClientResponseException e) {
            throw new EcommerceIntegrationException("电商增量接口HTTP状态异常：" + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new EcommerceIntegrationException("电商增量接口连接或读取超时", e);
        } catch (RestClientException e) {
            throw new EcommerceIntegrationException("电商增量接口响应处理失败", e);
        }
        return requireData(response, "电商增量接口");
    }

    public EcommerceOrderDigestPage fetchCreatedBetween(LocalDateTime start, LocalDateTime end,
                                                        long afterId, int limit) {
        ensureConfigured();
        EcommerceApiResponse<EcommerceOrderDigestPage> response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/integration/orders/by-created-at")
                            .queryParam("start", start)
                            .queryParam("end", end)
                            .queryParam("afterId", afterId)
                            .queryParam("limit", limit)
                            .build())
                    .header(TOKEN_HEADER, properties.getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (RestClientResponseException e) {
            throw new EcommerceIntegrationException("电商对账接口HTTP状态异常：" + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new EcommerceIntegrationException("电商对账接口连接或读取超时", e);
        } catch (RestClientException e) {
            throw new EcommerceIntegrationException("电商对账接口响应处理失败", e);
        }
        return requireData(response, "电商对账接口");
    }

    public EcommerceOrder fetchOrder(String orderNo) {
        ensureConfigured();
        EcommerceApiResponse<EcommerceOrder> response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/integration/orders/{orderNo}")
                            .build(orderNo))
                    .header(TOKEN_HEADER, properties.getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (RestClientResponseException e) {
            throw new EcommerceIntegrationException("电商订单接口HTTP状态异常：" + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new EcommerceIntegrationException("电商订单接口连接或读取超时", e);
        } catch (RestClientException e) {
            throw new EcommerceIntegrationException("电商订单接口响应处理失败", e);
        }
        return requireData(response, "电商订单接口");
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
        if (properties.getBaseUrl() == null || properties.getBaseUrl().isBlank()) {
            throw new EcommerceIntegrationException("未配置电商接口地址");
        }
        if (properties.getToken() == null || properties.getToken().isBlank()) {
            throw new EcommerceIntegrationException("未配置电商集成令牌");
        }
    }

    private static String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null) {
            return "";
        }
        String value = baseUrl.trim();
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}

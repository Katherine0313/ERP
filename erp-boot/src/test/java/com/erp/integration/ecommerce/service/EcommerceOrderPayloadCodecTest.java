package com.erp.integration.ecommerce.service;

import com.erp.integration.ecommerce.dto.EcommerceApiResponse;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EcommerceOrderPayloadCodecTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private final EcommerceOrderPayloadCodec payloadCodec = new EcommerceOrderPayloadCodec(objectMapper);

    @Test
    void readsActualEcommerceResponseWithoutPersistingReceiverPrivacy() throws Exception {
        String json = """
                {"success":true,"message":null,"code":null,"data":{
                  "id":1,"orderNo":"EC-1","payType":"MOCK",
                  "consignee":"张三","phone":"13800000000",
                  "region":"上海市浦东新区","detailAddress":"世纪大道100号"
                }}
                """;

        EcommerceApiResponse<EcommerceOrder> response = objectMapper.readValue(json,
                objectMapper.getTypeFactory().constructParametricType(
                        EcommerceApiResponse.class, EcommerceOrder.class));

        assertTrue(response.getSuccess());
        assertEquals("MOCK", response.getData().getPayType());
        String payload = payloadCodec.serialize(response.getData());
        assertFalse(payload.contains("13800000000"));
        assertFalse(payload.contains("世纪大道100号"));
        assertFalse(payload.contains("\"phone\""));
        assertFalse(payload.contains("\"detailAddress\""));
    }
}

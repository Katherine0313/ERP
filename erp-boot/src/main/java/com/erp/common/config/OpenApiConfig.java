package com.erp.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger 文档全局配置。
 *
 * <p>接口与字段的中文说明仍由 {@code @Tag} / {@code @Operation} / {@code @Schema} 逐处提供，
 * 这里只统一管理文档元信息与鉴权方式，避免每个接口重复声明。
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI erpOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ERP 后台管理接口")
                        .description("商品、客户、零售、销售与电商集成的后台管理接口。"
                                + "需要鉴权的接口请在 Authorize 中填写登录返回的 JWT，不要带 Bearer 前缀。")
                        .version("1.0.0"))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("管理员 JWT，Swagger 会自动补上 Bearer 前缀")));
    }
}

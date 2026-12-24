package com.xiangdian.shop.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI xiangdianOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("饷店（拾光好物）微型电商系统 API 文档")
                        .description("前后端分离微型电商系统后端 RESTful 接口文档（Spring Boot + MyBatis-Plus + MySQL）。"
                                + "调用需登录接口时，先调「01. 认证与登录 -> 账号密码登录」获取 token，再在文档管理/全局参数中设置请求头 Authorization: Bearer <token>。")
                        .version("1.0.0")
                        .contact(new Contact().name("饷店开发组")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name("Authorization")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("HMAC-SHA256")
                                .description("填入登录接口返回的 token（Knife4j 会自动加 Bearer 前缀）")));
    }
}

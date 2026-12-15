package com.growthon.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    private static final String API_PREFIX = "/api/v1";

    @Bean
    public OpenAPI openAPI() {

        SecurityScheme securityScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");

        return new OpenAPI()
                .info(new Info()
                        .title("뽀모고 API")
                        .version("v1")
                        .description("혼자 공부할 때 붙잡아 줄 무언가가 없는 사람들을 위한 교실 컨셉의 뽀모도로 타이머를 구현한 웹 서비스"))
                // 서버 주소에 /api/v1을 붙여 둠 → 실제 요청은 "현재 주소 + /api/v1 + 경로"로 나감
                .servers(List.of(new Server().url(API_PREFIX).description("뽀모고 API 서버")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", securityScheme));
    }

    // Swagger 화면의 경로에서 /api/v1 떼어내기 (표시용, 실제 API 주소는 그대로)
    @Bean
    public OpenApiCustomizer removeApiPrefix() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            Paths newPaths = new Paths();
            openApi.getPaths().forEach((path, pathItem) ->
                    newPaths.addPathItem(path.replaceFirst("^" + API_PREFIX, ""), pathItem));
            openApi.setPaths(newPaths);
        };
    }
}

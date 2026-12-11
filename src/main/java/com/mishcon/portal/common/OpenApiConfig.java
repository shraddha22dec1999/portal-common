package com.mishcon.portal.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI description for each service, served at /v3/api-docs. The BFF's Swagger UI shows every
 * service's document, so "Try it out" must call the BFF, not the service: the server is
 * {@code portal.openapi.server-url} (default "/", the page's own origin). /internal paths are
 * left out (springdoc.paths-to-exclude in each service) because the BFF blocks them.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI portalOpenApi(@Value("${spring.application.name:portal-service}") String name,
                          @Value("${portal.openapi.description:Self service portal microservice.}") String description,
                          @Value("${portal.openapi.server-url:/}") String serverUrl) {
        return new OpenAPI()
                .info(new Info().title(name).version("v1").description(description
                        + " Call it through the BFF. In local mode send X-User to say who you are."))
                .addServersItem(new Server().url(serverUrl).description("BFF"));
    }
}

package com.mishcon.portal.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Every call from one service to another goes through the BFF (self-service-portal gateway).
 * The BFF only forwards {@code /internal/**} paths when the call carries the shared
 * {@value #HEADER} token, so browsers can never reach them.
 */
@Component
public class BffClient {
    public static final String HEADER = "X-Internal-Token";

    private final RestClient http;

    public BffClient(@Value("${portal.bff.url:http://localhost:8080}") String bffUrl,
                     @Value("${portal.internal-token:}") String token) {
        this.http = RestClient.builder().baseUrl(bffUrl).defaultHeader(HEADER, token).build();
    }

    public RestClient http() {
        return http;
    }
}

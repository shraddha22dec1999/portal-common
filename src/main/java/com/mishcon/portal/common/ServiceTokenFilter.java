package com.mishcon.portal.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@ConditionalOnProperty(name = "portal.service-access.require-token", havingValue = "true")
public class ServiceTokenFilter extends OncePerRequestFilter {
    private static final String TOKEN_HEADER = "X-Internal-Token";

    private final byte[] expectedToken;

    public ServiceTokenFilter(@Value("${portal.internal-token:}") String token) {
        this.expectedToken = token.getBytes(StandardCharsets.UTF_8);
        if (expectedToken.length == 0) {
            throw new IllegalStateException("portal.internal-token must be set when service token access is enabled");
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/actuator/health") || path.startsWith("/actuator/health/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presented = request.getHeader(TOKEN_HEADER);
        if (presented == null || !MessageDigest.isEqual(expectedToken, presented.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        chain.doFilter(request, response);
    }
}

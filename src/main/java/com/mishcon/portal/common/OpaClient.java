package com.mishcon.portal.common;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Asks Open Policy Agent what is allowed. Fails closed: if OPA cannot be reached the
 * caller gets 503, never an "allow".
 */
@Component
public class OpaClient {
    private final RestClient http;

    public OpaClient(@Value("${portal.opa.url:http://localhost:8181}") String url,
                     @Value("${OPA_AUTH_USERNAME:}") String username,
                     @Value("${OPA_AUTH_PASSWORD:}") String password) {
        RestClient.Builder builder = RestClient.builder().baseUrl(url);
        if (!username.isBlank() || !password.isBlank()) {
            if (username.isBlank() || password.isBlank()) {
                throw new IllegalStateException("OPA_AUTH_USERNAME and OPA_AUTH_PASSWORD must be set together");
            }
            builder.defaultHeaders(headers -> headers.setBasicAuth(username, password));
        }
        this.http = builder.build();
    }

    public record Decision(boolean allow, List<String> reasons, List<String> approvers) {
        public String reasonText() {
            return reasons.isEmpty() ? "Not allowed by policy" : String.join("; ", reasons);
        }
    }

    /** POST /v1/data/portal/approval/decision */
    @SuppressWarnings("unchecked")
    public Decision decide(Map<String, Object> input) {
        try {
            Map<String, Object> body = http.post().uri("/v1/data/portal/approval/decision")
                    .body(Map.of("input", input)).retrieve().body(Map.class);
            Map<String, Object> r = body == null ? null : (Map<String, Object>) body.get("result");
            if (r == null) {
                return new Decision(false, List.of("policy returned no result"), List.of());
            }
            return new Decision(Boolean.TRUE.equals(r.get("allow")),
                    (List<String>) r.getOrDefault("reasons", List.of()),
                    (List<String>) r.getOrDefault("approvers", List.of()));
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    /** Throws 403 with the reasons when the decision is a no. */
    public Decision require(Map<String, Object> input) {
        Decision d = decide(input);
        if (!d.allow()) {
            throw ApiException.forbidden(d.reasonText());
        }
        return d;
    }

    /** POST /v1/data/{path} with the given input. Returns the result object, or an empty map. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> query(String path, Map<String, Object> input) {
        try {
            Map<String, Object> body = http.post().uri("/v1/data/" + path.replaceFirst("^/", ""))
                    .body(Map.of("input", input)).retrieve().body(Map.class);
            Object r = body == null ? null : body.get("result");
            return r instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    /** GET /v1/data/{path}. Returns the document at path, or null when there is none. */
    @SuppressWarnings("unchecked")
    public Object getData(String path) {
        try {
            Map<String, Object> body = http.get().uri("/v1/data/" + path.replaceFirst("^/", "")).retrieve().body(Map.class);
            return body == null ? null : body.get("result");
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    /** PUT /v1/data/{path}. Used to publish an approved OPA configuration change. */
    public void putData(String path, Object value) {
        try {
            http.put().uri("/v1/data/" + path.replaceFirst("^/", "")).body(value).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private ApiException unavailable(Exception e) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OPA_UNAVAILABLE", "Policy engine is not reachable");
    }
}

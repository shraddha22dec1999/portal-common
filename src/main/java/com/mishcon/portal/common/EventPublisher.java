package com.mishcon.portal.common;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Sends audit entries and notifications to their services through the BFF. Best effort: a failure
 * here is logged and never breaks the user's request. Swap this class for a Kafka producer when
 * you want asynchronous delivery. The callers do not change.
 */
@Component
public class EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);
    private final BffClient bff;

    public EventPublisher(BffClient bff) {
        this.bff = bff;
    }

    public void audit(String actor, String action, String requestId, String message) {
        try {
            bff.http().post().uri("/internal/audit")
                    .body(Map.of("actor", actor, "action", action,
                            "requestId", requestId == null ? "" : requestId, "message", message))
                    .retrieve().toBodilessEntity();
        } catch (Exception e) {
            log.warn("Could not write audit entry {}: {}", action, e.getMessage());
        }
    }

    public void notify(String to, String subject, String body) {
        try {
            bff.http().post().uri("/internal/notifications")
                    .body(Map.of("recipient", to, "subject", subject, "body", body))
                    .retrieve().toBodilessEntity();
        } catch (Exception e) {
            log.warn("Could not send notification to {}: {}", to, e.getMessage());
        }
    }
}

package com.mishcon.portal.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mishcon.portal.common.events.AuditEvent;
import com.mishcon.portal.common.events.NotificationEvent;
import com.mishcon.portal.common.events.NotificationResolutionEvent;
import com.mishcon.portal.common.events.Topics;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publishes portal events to Kafka as JSON (topics in {@link Topics}).
 *
 * <p>Inside a database transaction the event is sent only after the commit, so a rolled-back
 * change never produces an event. Sending is best effort: a broker failure is logged and never
 * breaks the user's request. Callers that need delivery guarantees (provisioning) re-send until
 * they see a result, and consumers drop duplicates by {@code eventId}.
 */
@Component
public class EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;
    private final String source;
    private final boolean enabled;
    private final HttpEventRelay relay;

    public EventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper json,
                          @Value("${spring.application.name:unknown}") String source,
                          @Value("${portal.kafka.enabled:true}") boolean enabled,
                          HttpEventRelay relay) {
        this.kafka = kafka;
        this.json = json;
        this.source = source;
        this.enabled = enabled;
        this.relay = relay;
    }

    public void audit(String actor, String action, String requestId, String message) {
        String rid = requestId == null ? "" : requestId;
        publish(Topics.AUDIT, rid.isEmpty() ? null : rid,
                new AuditEvent(newId(), Instant.now(), source, actor, action, rid, message));
    }

    public void notify(String to, String subject, String body) {
        publish(Topics.NOTIFICATIONS, to, new NotificationEvent(newId(), Instant.now(), source, to, subject, body));
    }

    public void notifyApproval(String to, String subject, String body, String requestId) {
        publish(Topics.NOTIFICATIONS, to, new NotificationEvent(newId(), Instant.now(), source, to, subject, body,
                requestId, NotificationEvent.Kind.APPROVAL_REQUIRED));
    }

    public void resolveApproval(String recipient, String requestId) {
        publish(Topics.NOTIFICATIONS, recipient, new NotificationResolutionEvent(
                NotificationResolutionEvent.APPROVAL_RESOLVED, newId(), Instant.now(), source, recipient, requestId));
    }

    /**
     * Sends {@code event} as JSON to {@code topic}. Messages with the same key stay in order.
     * Without Kafka the event goes over HTTP if {@link HttpEventRelay} has a URL for the topic,
     * and is dropped otherwise.
     */
    public void publish(String topic, String key, Object event) {
        if (!enabled && !relay.handles(topic)) {
            return;
        }
        String payload;
        try {
            payload = json.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Cannot serialise " + event.getClass().getSimpleName(), e);
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(topic, key, payload);
                }
            });
        } else {
            send(topic, key, payload);
        }
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    private void send(String topic, String key, String payload) {
        if (!enabled) {
            relay.send(topic, payload);
            return;
        }
        try {
            kafka.send(topic, key, payload).whenComplete((result, e) -> {
                if (e != null) {
                    log.warn("Could not publish to {} (key {}): {}", topic, key, e.getMessage());
                }
            });
        } catch (RuntimeException e) {
            log.warn("Could not publish to {} (key {}): {}", topic, key, e.getMessage());
        }
    }
}

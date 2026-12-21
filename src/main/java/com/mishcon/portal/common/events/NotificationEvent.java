package com.mishcon.portal.common.events;

import java.time.Instant;

/** A message for one person. {@code eventId} lets the consumer drop redeliveries. */
public record NotificationEvent(String eventId, Instant occurredAt, String source,
                                String recipient, String subject, String body,
                                String requestId, Kind kind) {
    public enum Kind { STANDARD, APPROVAL_REQUIRED }

    public NotificationEvent(String eventId, Instant occurredAt, String source,
                             String recipient, String subject, String body) {
        this(eventId, occurredAt, source, recipient, subject, body, null, Kind.STANDARD);
    }
}

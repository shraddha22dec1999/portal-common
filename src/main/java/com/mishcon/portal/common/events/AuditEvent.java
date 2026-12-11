package com.mishcon.portal.common.events;

import java.time.Instant;

/** One line for the audit log. {@code eventId} lets the consumer drop redeliveries. */
public record AuditEvent(String eventId, Instant occurredAt, String source,
                         String actor, String action, String requestId, String message) {}

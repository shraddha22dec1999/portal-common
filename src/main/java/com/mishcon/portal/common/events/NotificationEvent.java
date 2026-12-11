package com.mishcon.portal.common.events;

import java.time.Instant;

/** A message for one person. {@code eventId} lets the consumer drop redeliveries. */
public record NotificationEvent(String eventId, Instant occurredAt, String source,
                                String recipient, String subject, String body) {}

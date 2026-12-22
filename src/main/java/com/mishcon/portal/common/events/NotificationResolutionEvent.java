package com.mishcon.portal.common.events;

import java.time.Instant;

/** Resolves one recipient's actionable approval reminders for a request. */
public record NotificationResolutionEvent(String type, String eventId, Instant occurredAt, String source,
                                          String recipient, String requestId) {
    public static final String APPROVAL_RESOLVED = "approval_resolved";
}

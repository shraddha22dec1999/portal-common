package com.mishcon.portal.common.events;

import java.util.List;

/**
 * Kafka topics shared by the portal services. Every message is JSON (see the records in this
 * package). Failed messages go to the same name with {@value #DLT_SUFFIX} after a few retries.
 */
public final class Topics {
    /** {@link AuditEvent}. Produced by every service, consumed by audit-service. */
    public static final String AUDIT = "portal.audit";
    /** {@link NotificationEvent} and {@link NotificationResolutionEvent}; consumed by notification-service. */
    public static final String NOTIFICATIONS = "portal.notifications";
    /** {@link ProvisioningRequested}. Produced by request-service, consumed by provisioning-service. Keyed by requestId. */
    public static final String PROVISIONING_REQUESTED = "portal.provisioning.requested";
    /** {@link ProvisioningCompleted}. Produced by provisioning-service, consumed by request-service. Keyed by requestId. */
    public static final String PROVISIONING_COMPLETED = "portal.provisioning.completed";

    public static final String DLT_SUFFIX = ".DLT";

    public static final List<String> ALL = List.of(AUDIT, NOTIFICATIONS, PROVISIONING_REQUESTED, PROVISIONING_COMPLETED);

    private Topics() {}
}

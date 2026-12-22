package com.mishcon.portal.common.events;

import java.time.Instant;

/** The outcome of a provisioning job: a grant, a retry or a revocation. */
public record ProvisioningCompleted(String eventId, Instant occurredAt, String requestId, long jobId,
                                    Status status, String message, Instant expiresAt,
                                    /** For a revocation caused by another request, for example a leaver journey. */
                                    String causeRequestId) {
    /** PENDING_KT: held back until the person completes the knowledge transfers the group requires. */
    public enum Status { SUCCEEDED, FAILED, REVOKED, PENDING_KT }
}

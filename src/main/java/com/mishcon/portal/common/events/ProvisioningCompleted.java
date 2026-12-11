package com.mishcon.portal.common.events;

import java.time.Instant;

/** The outcome of a provisioning job: a grant, a retry or a revocation. */
public record ProvisioningCompleted(String eventId, Instant occurredAt, String requestId, long jobId,
                                    Status status, String message, Instant expiresAt) {
    public enum Status { SUCCEEDED, FAILED, REVOKED }
}

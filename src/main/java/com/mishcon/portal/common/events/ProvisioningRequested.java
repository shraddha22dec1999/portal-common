package com.mishcon.portal.common.events;

import java.time.Instant;

/**
 * The last approval is in: grant the access. Provisioning treats it idempotently per
 * {@code requestId}, so request-service may send it again if no result came back.
 */
public record ProvisioningRequested(
        String eventId,
        Instant occurredAt,
        String requestId,
        String catalogueId,
        String capability,
        String option,
        String requester,
        boolean permanent,
        int months,
        int days,
        /** Optional. For an approved OPA change: the data path, for example catalogs/iam_catalogue/visible_to. */
        String opaPath,
        /** Optional. The new value for opaPath: any JSON (object, array, string...). */
        Object opaValue,
        /** Optional. Set for joiner and leaver requests. */
        PersonChange person) {}

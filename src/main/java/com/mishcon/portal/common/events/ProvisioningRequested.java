package com.mishcon.portal.common.events;

import java.time.Instant;
import java.util.List;
import java.util.Map;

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
        String cmdbCiId,
        String freshserviceServiceItemId,
        /** Optional. For an approved OPA change: the data path, for example catalogs/iam_catalogue/visible_to. */
        String opaPath,
        /** Optional. The new value for opaPath: any JSON (object, array, string...). */
        Object opaValue,
        String directoryGroupName,
        String directoryGroupDescription,
        String directoryTargetUser,
        List<String> directoryRequiredKts,
        Instant expiresAt,
        /** Optional. Set for joiner and leaver requests. */
        PersonChange person,
        String targetUser,
        Map<String, String> details) {
    public ProvisioningRequested {
        details = details == null ? Map.of() : Map.copyOf(details);
    }
}

package com.mishcon.portal.common.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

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
        /** The requester's backup owner: the person a leaver hands over to. */
        String backupOwner,
        /** Joiner: the start date. Leaver: the last working day. Null for other requests. */
        LocalDate journeyDate) {}

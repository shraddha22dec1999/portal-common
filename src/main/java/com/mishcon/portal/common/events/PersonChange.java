package com.mishcon.portal.common.events;

import java.time.LocalDate;

/**
 * The person part of a joiner or leaver request, carried on {@link ProvisioningRequested}.
 *
 * @param action        JOIN adds a new person to the portal; LEAVE removes one
 * @param id            the person's portal id (generated from the name for a joiner)
 * @param name          display name (joiner)
 * @param title         job title (joiner)
 * @param team          OPA team id the joiner belongs to (joiner)
 * @param effectiveDate start date for a joiner, last working day for a leaver
 */
public record PersonChange(Action action, String id, String name, String title, String team, LocalDate effectiveDate) {
    public enum Action { JOIN, LEAVE }
}

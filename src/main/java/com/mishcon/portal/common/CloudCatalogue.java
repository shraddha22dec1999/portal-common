package com.mishcon.portal.common;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * What each Cloud &amp; Infrastructure card asks for. request-service checks a request against it and
 * provisioning-service carries it out, so both read the same rules.
 */
public final class CloudCatalogue {
    public static final String ID = "cloud_catalogue";
    public static final String PROVISION = "Provision an environment";
    public static final String RESOURCE_GROUP = "Create a resource group";
    public static final String MANAGE_ACCESS = "Manage cloud access";
    public static final String REQUEST_ROLE = "Request a cloud role";

    public static final String CREATE_DEV = "Create a dev environment";
    public static final String CREATE_TEST = "Create a test environment";
    public static final String CREATE_PROD = "Create a prod environment";
    public static final String RESIZE = "Resize or extend an environment";
    public static final String DECOMMISSION = "Decommission an environment";
    public static final String CREATE_GROUP = "Create a resource group";
    public static final String SET_TAGS = "Set tags and budget";
    public static final String DELETE_GROUP = "Delete a resource group";
    public static final String GRANT_ACCESS = "Grant access to a cloud account";
    public static final String REVOKE_ACCESS = "Revoke access";
    public static final String CHANGE_ROLE = "Change a role";
    public static final String OWNER = "Owner (time-bound)";

    /** One cloud account per stage. */
    public static final List<String> ACCOUNTS = List.of("Development", "Test", "Production");
    public static final List<String> REGIONS = List.of("UK South", "UK West");
    public static final List<String> SIZES = List.of("Small", "Medium", "Large");
    public static final List<String> ROLES = List.of("Reader", "Contributor", "Owner");
    public static final String KEEP_SIZE = "Keep the current size";
    public static final String KEEP_END = "Keep the current end date";

    /** How long a request lasts: it has no end, the requester chooses, or it must end. */
    public enum Timing { NONE, OPTIONAL, REQUIRED }

    private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9-]{1,38}[a-z0-9]");
    private static final Pattern COST_CENTRE = Pattern.compile("CC-[0-9]{4}");
    private static final Pattern BUDGET = Pattern.compile("[1-9][0-9]{0,6}");

    private CloudCatalogue() {}

    /** The details an option needs. Every one is mandatory. */
    public static List<String> fields(String capability, String option) {
        return switch (capability) {
            case PROVISION -> switch (option) {
                case RESIZE -> List.of("environmentName", "size", "extendBy");
                case DECOMMISSION -> List.of("environmentName");
                default -> List.of("environmentName", "application", "region", "size");
            };
            case RESOURCE_GROUP -> switch (option) {
                case SET_TAGS -> List.of("resourceGroupName", "application", "costCentre", "monthlyBudget");
                case DELETE_GROUP -> List.of("resourceGroupName");
                default -> List.of("resourceGroupName", "account", "region", "application", "costCentre", "monthlyBudget");
            };
            case MANAGE_ACCESS -> option.equals(REVOKE_ACCESS) ? List.of("account") : List.of("account", "role");
            case REQUEST_ROLE -> List.of("account");
            // Cards a catalogue owner adds later.
            default -> List.of("resourceName", "resourceDescription");
        };
    }

    public static Timing timing(String capability, String option) {
        return switch (capability) {
            case PROVISION -> option.equals(CREATE_DEV) || option.equals(CREATE_TEST) ? Timing.OPTIONAL : Timing.NONE;
            case RESOURCE_GROUP -> Timing.NONE;
            case MANAGE_ACCESS -> option.equals(REVOKE_ACCESS) ? Timing.NONE : Timing.OPTIONAL;
            case REQUEST_ROLE -> Timing.REQUIRED;
            default -> Timing.OPTIONAL;
        };
    }

    /** One of the cards that are carried out, rather than one a catalogue owner added later. */
    public static boolean handles(String catalogueId, String capability) {
        return ID.equals(catalogueId) && List.of(PROVISION, RESOURCE_GROUP, MANAGE_ACCESS, REQUEST_ROLE).contains(capability);
    }

    /** True when the request changes one person's access, so it can be raised for someone else. */
    public static boolean isAccess(String capability) {
        return MANAGE_ACCESS.equals(capability) || REQUEST_ROLE.equals(capability);
    }

    /** True when the request changes something once and then is done, instead of staying active. */
    public static boolean isOneOff(String catalogueId, String capability, String option) {
        return handles(catalogueId, capability)
                && List.of(RESIZE, DECOMMISSION, SET_TAGS, DELETE_GROUP, REVOKE_ACCESS).contains(option);
    }

    /** Checks and trims the details. Whether the names exist is for provisioning-service to say. */
    public static Map<String, String> details(String capability, String option, Map<String, String> supplied) {
        List<String> fields = fields(capability, option);
        Map<String, String> given = supplied == null ? Map.of() : supplied;
        if (!fields.containsAll(given.keySet())) {
            throw ApiException.badRequest("BAD_REQUEST_DETAILS", "Unknown Cloud request details");
        }
        Map<String, String> details = new LinkedHashMap<>();
        for (String field : fields) {
            String value = given.get(field) == null ? "" : given.get(field).trim();
            if (value.isEmpty()) {
                throw ApiException.badRequest("REQUEST_DETAILS_REQUIRED", "Required details: " + String.join(", ", fields));
            }
            if (value.length() > (field.equals("resourceDescription") ? 1000 : 120)) {
                throw ApiException.badRequest("BAD_REQUEST_DETAILS", field + " is too long");
            }
            check(field, value, option);
            details.put(field, value);
        }
        return Map.copyOf(details);
    }

    private static void check(String field, String value, String option) {
        switch (field) {
            case "environmentName", "resourceGroupName" -> {
                if (!NAME.matcher(value).matches()) {
                    throw ApiException.badRequest("BAD_NAME",
                            "Names have 3-40 small letters, digits or dashes, and start with a letter");
                }
            }
            case "costCentre" -> {
                if (!COST_CENTRE.matcher(value).matches()) {
                    throw ApiException.badRequest("BAD_COST_CENTRE", "A cost centre looks like CC-5120");
                }
            }
            case "monthlyBudget" -> {
                if (!BUDGET.matcher(value).matches()) {
                    throw ApiException.badRequest("BAD_BUDGET", "Monthly budget must be a whole number of euros, at least 1");
                }
            }
            case "account" -> oneOf(field, value, ACCOUNTS);
            case "region" -> oneOf(field, value, REGIONS);
            // Owner is only given for a limited time, through "Request a cloud role".
            case "role" -> oneOf(field, value, List.of("Reader", "Contributor"));
            case "extendBy" -> oneOf(field, value, List.of(KEEP_END, "30 days", "90 days"));
            case "size" -> {
                if (!option.equals(RESIZE) || !value.equals(KEEP_SIZE)) oneOf(field, value, SIZES);
            }
            default -> { }
        }
    }

    private static void oneOf(String field, String value, List<String> allowed) {
        if (!allowed.contains(value)) {
            throw ApiException.badRequest("BAD_REQUEST_DETAILS", field + " must be one of: " + String.join(", ", allowed));
        }
    }

    /** The access group a request adds the person to, for example Cloud-Account-Test-Readers. Null when it adds none. */
    public static String groupFor(String capability, String option, Map<String, String> details) {
        String role = switch (capability) {
            case REQUEST_ROLE -> option.equals(OWNER) ? "Owner" : option;
            case MANAGE_ACCESS -> option.equals(REVOKE_ACCESS) ? null : details.get("role");
            default -> null;
        };
        String account = details.get("account");
        return role == null || account == null ? null : group(account, role);
    }

    public static String group(String account, String role) {
        return "Cloud-Account-" + account + "-" + role + "s";
    }

    /**
     * What a request would create: a name, or a person's place in a group. Two open requests cannot
     * claim the same thing. Null when the request creates nothing.
     */
    public static String claim(String catalogueId, String capability, String option, Map<String, String> details,
                               String person) {
        if (!handles(catalogueId, capability) || details.isEmpty() || isOneOff(catalogueId, capability, option)) return null;
        return switch (capability) {
            case PROVISION -> "environment " + details.get("environmentName");
            case RESOURCE_GROUP -> "resource group " + details.get("resourceGroupName");
            default -> person + " in " + groupFor(capability, option, details);
        };
    }
}

package com.mishcon.portal.common;

import static com.mishcon.portal.common.CloudCatalogue.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CloudCatalogueTest {
    private static final Map<String, String> ENVIRONMENT = Map.of("environmentName", "orders-dev",
            "application", " Orders ", "region", "UK South", "size", "Small");

    @Test
    void everyDetailIsMandatoryAndTrimmed() {
        assertEquals("Orders", details(PROVISION, CREATE_DEV, ENVIRONMENT).get("application"));
        for (String field : ENVIRONMENT.keySet()) {
            Map<String, String> missing = new HashMap<>(ENVIRONMENT);
            missing.remove(field);
            assertEquals("REQUEST_DETAILS_REQUIRED", code(PROVISION, CREATE_DEV, missing));
        }
        assertEquals("REQUEST_DETAILS_REQUIRED", code(REQUEST_ROLE, "Reader", null));
    }

    @Test
    void badValuesAreRefused() {
        assertEquals("BAD_NAME", code(PROVISION, DECOMMISSION, Map.of("environmentName", "Orders Dev")));
        assertEquals("BAD_REQUEST_DETAILS", code(REQUEST_ROLE, "Reader", Map.of("account", "Somewhere")));
        assertEquals("BAD_REQUEST_DETAILS", code(REQUEST_ROLE, "Reader", Map.of("account", "Test", "role", "Owner")));
        assertEquals("BAD_REQUEST_DETAILS", code(MANAGE_ACCESS, GRANT_ACCESS, Map.of("account", "Test", "role", "Owner")));
        Map<String, String> tags = Map.of("resourceGroupName", "orders-rg", "application", "Orders");
        assertEquals("BAD_COST_CENTRE", code(RESOURCE_GROUP, SET_TAGS, with(tags, "5120", "100")));
        assertEquals("BAD_BUDGET", code(RESOURCE_GROUP, SET_TAGS, with(tags, "CC-5120", "0")));
        assertEquals("BAD_REQUEST_DETAILS", code(PROVISION, CREATE_DEV, change(ENVIRONMENT, "size", KEEP_SIZE)));
    }

    @Test
    void accessRequestsNameTheirGroup() {
        assertEquals("Cloud-Account-Test-Readers", groupFor(REQUEST_ROLE, "Reader", Map.of("account", "Test")));
        assertEquals("Cloud-Account-Production-Owners", groupFor(REQUEST_ROLE, OWNER, Map.of("account", "Production")));
        assertEquals("Cloud-Account-Test-Contributors",
                groupFor(MANAGE_ACCESS, CHANGE_ROLE, Map.of("account", "Test", "role", "Contributor")));
        assertNull(groupFor(MANAGE_ACCESS, REVOKE_ACCESS, Map.of("account", "Test")));
    }

    @Test
    void theSameRoleFromEitherCardIsOneClaim() {
        assertEquals(claim(ID, REQUEST_ROLE, "Reader", Map.of("account", "Test"), "aman"),
                claim(ID, MANAGE_ACCESS, GRANT_ACCESS, Map.of("account", "Test", "role", "Reader"), "aman"));
        assertNull(claim(ID, PROVISION, DECOMMISSION, Map.of("environmentName", "orders-dev"), "aman"));
        assertNull(claim(ID, PROVISION, CREATE_DEV, Map.of(), "aman"));
    }

    private static Map<String, String> with(Map<String, String> tags, String costCentre, String budget) {
        return change(change(tags, "costCentre", costCentre), "monthlyBudget", budget);
    }

    private static Map<String, String> change(Map<String, String> details, String key, String value) {
        Map<String, String> changed = new HashMap<>(details);
        changed.put(key, value);
        return changed;
    }

    private static String code(String capability, String option, Map<String, String> details) {
        return assertThrows(ApiException.class, () -> details(capability, option, details)).code();
    }
}

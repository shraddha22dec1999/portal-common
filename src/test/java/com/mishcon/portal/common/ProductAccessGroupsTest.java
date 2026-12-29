package com.mishcon.portal.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProductAccessGroupsTest {
    @Test
    void severalRepositoriesGiveOneGroupEach() {
        List<String> groups = ProductAccessGroups.groupsForRequest("Grant repository access", "Write access",
                Map.of("repository", "catalog-service, request-service, catalog-service"));

        assertEquals(2, groups.size());
        groups.forEach(g -> assertEquals(ProductAccessGroups.REPOSITORY_WRITERS, ProductAccessGroups.roleGroupOf(g)));
        assertEquals(ProductAccessGroups.resourceGroup("Repository", "catalog-service", "Writers"), groups.get(0));
    }

    @Test
    void otherRequestsGiveOneGroupOrNone() {
        assertEquals(1, ProductAccessGroups.groupsForRequest("Request Confluence space access", "Read access",
                Map.of("spaceName", "Docs, plans")).size());
        assertTrue(ProductAccessGroups.groupsForRequest("Run GitHub workflow", "Run a build workflow",
                Map.of("repository", "catalog-service")).isEmpty());
    }
}

package com.mishcon.portal.common;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class ProductAccessGroups {
    public static final String REPOSITORY_READERS = "Product-Repository-Readers";
    public static final String CONFLUENCE_READERS = "Product-Confluence-Readers";
    public static final String JIRA_READERS = "Product-Jira-Readers";
    public static final String REPOSITORY_WRITERS = "Product-Repository-Writers";
    public static final String REPOSITORY_REVIEWERS = "Product-Repository-Reviewers";
    public static final String REPOSITORY_ADMINS = "Product-Repository-Admins";
    public static final String CONFLUENCE_WRITERS = "Product-Confluence-Writers";
    public static final String JIRA_WRITERS = "Product-Jira-Writers";
    /** Admin of every group until an approved "Change group owner" request names someone else. */
    public static final String DEFAULT_OWNER = "manpreet";

    public record Definition(String name, String description) {}

    public static final List<Definition> ALL = List.of(
            new Definition(REPOSITORY_READERS, "Read access to Product repositories"),
            new Definition(CONFLUENCE_READERS, "Read access to Product Confluence spaces"),
            new Definition(JIRA_READERS, "Read access to Product Jira projects"),
            new Definition(REPOSITORY_WRITERS, "Its admin approves write access to Product repositories"),
            new Definition(REPOSITORY_REVIEWERS, "Its admin approves reviewer access to Product repositories"),
            new Definition(REPOSITORY_ADMINS, "Its admin approves admin access to Product repositories"),
            new Definition(CONFLUENCE_WRITERS, "Its admin approves write access to Product Confluence spaces"),
            new Definition(JIRA_WRITERS, "Its admin approves write access to Product Jira projects"));

    private ProductAccessGroups() {}

    public static String forRequest(String capability, String option, Map<String, String> details) {
        if ("Grant repository access".equalsIgnoreCase(capability)) {
            String role = switch (option) {
                case "Read access" -> "Readers";
                case "Write access" -> "Writers";
                case "Admin access" -> "Admins";
                case "Reviewer access" -> "Reviewers";
                default -> null;
            };
            return role == null ? null : resourceGroup("Repository", details.get("repository"), role);
        }
        if ("Request Confluence space access".equalsIgnoreCase(capability)) {
            String role = switch (option) {
                case "Read access" -> "Readers";
                case "Write access" -> "Writers";
                default -> null;
            };
            return role == null ? null : resourceGroup("Confluence", details.get("spaceName"), role);
        }
        if ("Request Jira project access".equalsIgnoreCase(capability)) {
            String role = switch (option) {
                case "Read access" -> "Readers";
                case "Write access" -> "Writers";
                default -> null;
            };
            return role == null ? null : resourceGroup("Jira", details.get("projectName"), role);
        }
        return null;
    }

    public static String resourceGroup(String system, String resource, String role) {
        String normalized = resource == null ? "" : resource.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) return null;
        String slug = normalized.replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (slug.isEmpty()) slug = "resource";
        if (slug.length() > 48) slug = slug.substring(0, 48).replaceAll("-+$", "");
        String hash = Integer.toUnsignedString(normalized.hashCode(), 36);
        return "Product-" + system + "-" + slug + "-" + hash + "-" + role;
    }

    /**
     * The role group a scoped group belongs to: Product-Confluence-docs-1x2y-Writers belongs to
     * Product-Confluence-Writers. The role group's admin approves access to all its scoped groups.
     * Null when the name is not a scoped Product group.
     */
    public static String roleGroupOf(String groupName) {
        if (groupName == null) return null;
        for (Definition role : ALL) {
            int split = role.name().lastIndexOf('-') + 1;
            String prefix = role.name().substring(0, split).toLowerCase(Locale.ROOT);
            String suffix = "-" + role.name().substring(split).toLowerCase(Locale.ROOT);
            String name = groupName.trim().toLowerCase(Locale.ROOT);
            if (name.length() > prefix.length() + suffix.length()
                    && name.startsWith(prefix) && name.endsWith(suffix)) {
                return role.name();
            }
        }
        return null;
    }

    /** The repositories in a request's "repository" detail: one name, or several separated by commas. */
    public static List<String> repositories(String detail) {
        return detail == null ? List.of() : Arrays.stream(detail.split(",")).map(String::trim)
                .filter(name -> !name.isEmpty()).distinct().toList();
    }

    /** Every group a request asks for: one per repository, otherwise one, or none when L1 and L2 decide. */
    public static List<String> groupsForRequest(String capability, String option, Map<String, String> details) {
        if ("Grant repository access".equalsIgnoreCase(capability)) {
            return repositories(details.get("repository")).stream()
                    .map(name -> forRequest(capability, option, Map.of("repository", name)))
                    .filter(Objects::nonNull).distinct().toList();
        }
        String group = forRequest(capability, option, details);
        return group == null ? List.of() : List.of(group);
    }

    /** Read access every Product team member holds. */
    public static List<String> baseline() {
        return List.of(REPOSITORY_READERS, CONFLUENCE_READERS, JIRA_READERS);
    }
}

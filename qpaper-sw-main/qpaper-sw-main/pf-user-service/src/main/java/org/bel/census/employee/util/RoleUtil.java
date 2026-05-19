package org.bel.census.employee.util;

import java.util.List;
import java.util.Objects;

public class RoleUtil {

    // --- Single-role checks ---
    public static boolean isEnumerator(String role) {
        if (role == null) return false;
        return role.trim().endsWith("ENUMERATOR");
    }

    public static boolean isSupervisor(String role) {
        if (role == null) return false;
        return role.trim().endsWith("SUPERVISOR");
    }

    public static boolean isAdmin(String role) {
        if (role == null) return false;
        return role.trim().endsWith("ADMIN");
    }

    public static String getRoleType(String role) {
        if (role == null) return "UNKNOWN";

        role = role.trim();

        if (role.endsWith("ENUMERATOR")) {
            return "ENUMERATOR";
        } else if (role.endsWith("SUPERVISOR")) {
            return "SUPERVISOR";
        } else if (role.endsWith("ADMIN")) {
            return "ADMIN";
        } else {
            return "UNKNOWN";
        }
    }

    // --- Multi-role checks ---
    public static boolean hasAdminRole(List<String> roles) {
        return roles != null && roles.stream()
                .filter(Objects::nonNull)
                .anyMatch(RoleUtil::isAdmin);
    }

    public static boolean hasSupervisorRole(List<String> roles) {
        return roles != null && roles.stream()
                .filter(Objects::nonNull)
                .anyMatch(RoleUtil::isSupervisor);
    }

    public static boolean hasEnumeratorRole(List<String> roles) {
        return roles != null && roles.stream()
                .filter(Objects::nonNull)
                .anyMatch(RoleUtil::isEnumerator);
    }

    public static String getHighestRoleType(List<String> roles) {
        if (hasAdminRole(roles)) return "ADMIN";
        if (hasSupervisorRole(roles)) return "SUPERVISOR";
        if (hasEnumeratorRole(roles)) return "ENUMERATOR";
        return "UNKNOWN";
    }
}


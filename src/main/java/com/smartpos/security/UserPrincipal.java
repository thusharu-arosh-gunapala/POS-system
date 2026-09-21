package com.smartpos.security;

import java.util.Set;

public record UserPrincipal(
        Long id,
        String username,
        String fullName,
        RoleName role,
        boolean active,
        Set<String> allowedPermissions,
        Set<String> deniedPermissions
) {
}

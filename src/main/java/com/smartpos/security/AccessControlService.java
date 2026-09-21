package com.smartpos.security;

import java.util.Set;

public class AccessControlService {

    public boolean canView(UserPrincipal user, Permission permission) {
        if (user.role() == RoleName.ADMIN) {
            return !user.deniedPermissions().contains(permission.code());
        }

        Set<String> denySet = user.deniedPermissions();
        if (denySet.contains(permission.code())) {
            return false;
        }

        return user.allowedPermissions().contains(permission.code());
    }
}

package com.smartpos.security;

import org.mindrot.jbcrypt.BCrypt;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class InMemoryAuthService implements AuthService {
    private final Map<String, DemoUser> demoUsers;

    public InMemoryAuthService() {
        String passwordHash = BCrypt.hashpw("admin123", BCrypt.gensalt());

        this.demoUsers = Map.of(
                "admin", new DemoUser(1L, "admin", "System Administrator", RoleName.ADMIN, passwordHash,
                        EnumSet.allOf(Permission.class), Set.of()),
                "cashier", new DemoUser(2L, "cashier", "Front Desk Cashier", RoleName.CASHIER, BCrypt.hashpw("cash123", BCrypt.gensalt()),
                        Set.of(Permission.DASHBOARD_VIEW, Permission.POS_VIEW, Permission.SALES_VIEW, Permission.CUSTOMERS_VIEW),
                        Set.of()),
                "packer", new DemoUser(3L, "packer", "Packaging Officer", RoleName.PACKAGING_OFFICER, BCrypt.hashpw("pack123", BCrypt.gensalt()),
                        Set.of(Permission.DASHBOARD_VIEW, Permission.PRODUCTS_VIEW, Permission.STOCK_VIEW,
                                Permission.CONVERSION_RULES_VIEW, Permission.CONVERSIONS_VIEW),
                        Set.of())
        );
    }

    @Override
    public UserPrincipal login(String username, String password) {
        DemoUser demoUser = demoUsers.get(username == null ? "" : username.trim().toLowerCase());
        if (demoUser == null) {
            return null;
        }

        if (!BCrypt.checkpw(password, demoUser.passwordHash)) {
            return null;
        }

        Set<String> allowed = new HashSet<>();
        for (Permission permission : demoUser.allowedPermissions) {
            allowed.add(permission.code());
        }

        Set<String> denied = new HashSet<>();
        for (Permission permission : demoUser.deniedPermissions) {
            denied.add(permission.code());
        }

        return new UserPrincipal(
                demoUser.id,
                demoUser.username,
                demoUser.fullName,
                demoUser.role,
                true,
                allowed,
                denied
        );
    }

    private record DemoUser(
            Long id,
            String username,
            String fullName,
            RoleName role,
            String passwordHash,
            Set<Permission> allowedPermissions,
            Set<Permission> deniedPermissions
    ) {
    }
}

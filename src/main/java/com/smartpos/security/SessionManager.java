package com.smartpos.security;

import java.time.Instant;
import java.util.Optional;

public class SessionManager {
    private UserPrincipal currentUser;
    private Instant startedAt;

    public void start(UserPrincipal user) {
        this.currentUser = user;
        this.startedAt = Instant.now();
    }

    public void end() {
        this.currentUser = null;
        this.startedAt = null;
    }

    public Optional<UserPrincipal> currentUser() {
        return Optional.ofNullable(currentUser);
    }

    public Optional<Instant> startedAt() {
        return Optional.ofNullable(startedAt);
    }
}

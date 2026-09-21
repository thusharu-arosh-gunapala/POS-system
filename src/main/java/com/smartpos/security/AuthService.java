package com.smartpos.security;

public interface AuthService {
    UserPrincipal login(String username, String password);
}

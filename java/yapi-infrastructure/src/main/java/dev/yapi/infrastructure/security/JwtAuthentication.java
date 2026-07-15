package dev.yapi.infrastructure.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.util.Collections;

public class JwtAuthentication extends AbstractAuthenticationToken {

    private final long uid;
    private final String role;
    private final String email;

    public JwtAuthentication(long uid, String role, String email) {
        super(Collections.emptyList());
        this.uid = uid;
        this.role = role;
        this.email = email;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() { return null; }

    @Override
    public Object getPrincipal() { return uid; }

    public long uid() { return uid; }
    public String role() { return role; }
    public String email() { return email; }
}

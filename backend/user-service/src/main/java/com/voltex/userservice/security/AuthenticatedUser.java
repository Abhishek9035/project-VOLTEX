package com.voltex.userservice.security;

import com.voltex.userservice.entity.User;
import com.voltex.userservice.enums.UserRole;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The principal of an authenticated request. It carries the user id, so controllers can check ownership
 * without another database lookup.
 */
public class AuthenticatedUser implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final UserRole role;
    private final Instant passwordChangedAt;

    public AuthenticatedUser(Long id, String email, String password, UserRole role, Instant passwordChangedAt) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.passwordChangedAt = passwordChangedAt;
    }

    public static AuthenticatedUser from(User user) {
        Instant changedAt = user.getPasswordChangedAt() == null
                ? null
                : user.getPasswordChangedAt().toInstant(ZoneOffset.UTC);
        return new AuthenticatedUser(user.getId(), user.getEmail(), user.getPassword(), user.getRole(), changedAt);
    }

    public Long getId() {
        return id;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    /**
     * Whether a token issued at {@code issuedAt} predates the last password change. JWT times have
     * whole-second precision, so the change time is truncated to seconds before the comparison.
     */
    public boolean isTokenIssuedBeforePasswordChange(Date issuedAt) {
        if (issuedAt == null) {
            return true;
        }
        return passwordChangedAt != null
                && issuedAt.toInstant().isBefore(passwordChangedAt.truncatedTo(ChronoUnit.SECONDS));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }
}

package com.agrms.backend.security;

import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class AuthenticatedUser implements UserDetails {

    private final Long userId;
    private final String email;
    private final String passwordHash;
    private final UserRole role;
    private final AccountStatus status;

    public AuthenticatedUser(UserEntity entity) {
        this.userId = entity.getId();
        this.email = entity.getEmail();
        this.passwordHash = entity.getPasswordHash();
        this.role = entity.getRole();
        this.status = entity.getStatus();
    }

    public AuthenticatedUser(Long userId, String email, UserRole role, AccountStatus status) {
        this.userId = userId;
        this.email = email;
        this.passwordHash = "";
        this.role = role;
        this.status = status;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != AccountStatus.SUSPENDED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == AccountStatus.ACTIVE;
    }
}

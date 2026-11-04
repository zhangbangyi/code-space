package com.zby.model.pojo;

import com.zby.model.enums.RoleEnum;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

public class BlogUserDetails implements UserDetails {
    private final Integer userId;
    private final String username;
    private final String password;
    private final RoleEnum role;

    public BlogUserDetails(Integer userId, String username, String password, RoleEnum role) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public Integer getUserId() {
        return userId;
    }

    public RoleEnum getRole() {
        return role;
    }

    // 将 RoleEnum 转为 Spring Security 角色（关键！）
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String authority = (role == RoleEnum.ADMIN) ? "ROLE_ADMIN" : "ROLE_USER";
        return Collections.singletonList(new SimpleGrantedAuthority(authority));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}

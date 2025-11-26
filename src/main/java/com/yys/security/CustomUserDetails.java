package com.yys.security;

import com.yys.entity.user.AiUser;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class CustomUserDetails implements UserDetails {

    private AiUser user;

    public CustomUserDetails(AiUser user) {
        this.user = user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.emptyList();
    }

    @Override
    public String getPassword() {
        return user.getUserPwd();
    }

    @Override
    public String getUsername() {
        return user.getUserName();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true; // 默认账户未过期
    }

    @Override
    public boolean isAccountNonLocked() {
        return !"LOCKED".equals(user.getUserStatus()); // 如果用户状态为LOCKED，则账户被锁定
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true; // 默认凭证未过期
    }

    @Override
    public boolean isEnabled() {
        return "ACTIVE".equals(user.getUserStatus()); // 只有用户状态为ACTIVE时才启用账户
    }

    public AiUser getUser() {
        return user;
    }
}
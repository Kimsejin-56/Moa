package com.moa.identity.adapter.in.security;

import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class LoginUser implements UserDetails, CredentialsContainer {

    // 바꾸면 이미 로그인한 사용자의 세션을 읽지 못한다.
    private static final long serialVersionUID = 1L;

    @Getter
    private final Long id;
    private final String loginId;
    private String passwordHash;

    LoginUser(Long id, String loginId, String passwordHash) {
        this.id = id;
        this.loginId = loginId;
        this.passwordHash = passwordHash;
    }

    /** 지우지 않으면 비밀번호 해시가 Redis에 저장된다. */
    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public String getUsername() {
        return loginId;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }
}

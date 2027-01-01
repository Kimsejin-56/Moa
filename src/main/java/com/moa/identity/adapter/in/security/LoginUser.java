package com.moa.identity.adapter.in.security;

import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * 세션에 저장되는 로그인 사용자. 총무인지 참가자인지는 행사마다 다르므로 전역 권한으로 두지 않는다.
 *
 * <p>다른 모듈의 컨트롤러는 이 타입을 참조하지 않고
 * {@code @AuthenticationPrincipal(expression = "id") Long userId}로 id만 받는다.
 */
public class LoginUser implements UserDetails, CredentialsContainer {

    // 클래스 이름이나 이 값을 바꾸면 배포 전에 로그인한 사용자의 세션을 읽지 못한다.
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

    /** 비밀번호 확인이 끝나면 Spring Security가 호출한다. 지우지 않으면 해시가 Redis에 저장된다. */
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

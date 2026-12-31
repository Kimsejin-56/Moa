package com.moa.identity.adapter.in.security;

import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Spring Security가 보관하는 인증 주체. 총무인지 참가자인지는 행사마다 다르므로 전역 권한으로 두지 않는다.
 *
 * <p>다른 모듈의 컨트롤러는 이 타입을 참조하지 않고
 * {@code @AuthenticationPrincipal(expression = "id") Long userId}로 id만 받는다.
 */
public record LoginUser(Long id, String loginId, String passwordHash) implements UserDetails {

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

    /** record 기본 구현은 해시까지 출력하므로 로그에 남지 않게 제외한다. */
    @Override
    public String toString() {
        return "LoginUser[id=" + id + "]";
    }
}

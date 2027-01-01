package com.moa.identity.adapter.in.security;

import com.moa.identity.application.port.in.FindUser;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/** Spring Security의 로그인 요청을 유스케이스 호출로 바꾼다. */
@Component
class LoginUserDetailsService implements UserDetailsService {

    private final FindUser findUser;

    LoginUserDetailsService(FindUser findUser) {
        this.findUser = findUser;
    }

    @Override
    public LoginUser loadUserByUsername(String loginId) {
        return findUser.findLoginAccount(loginId)
                .map(account -> new LoginUser(account.userId(), account.loginId(), account.passwordHash()))
                .orElseThrow(() -> new UsernameNotFoundException("등록되지 않은 사용자"));
    }
}

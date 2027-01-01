package com.moa.identity.application.service;

import com.moa.identity.application.port.in.RegisterUser;
import com.moa.identity.application.port.out.UserAccountRepository;
import com.moa.identity.application.response.UserResponse;
import com.moa.identity.domain.UserAccount;
import com.moa.identity.domain.request.UserRegisterRequest;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class UserModifyService implements RegisterUser {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    // 아이디가 있는지 먼저 조회해도 동시 가입은 막지 못하므로, 중복은 DB 유일 제약으로만 판단한다.
    @Override
    public UserResponse register(UserRegisterRequest request) {
        var account = userAccountRepository.save(UserAccount.register(
                request.loginId(), passwordEncoder.encode(request.password()), request.displayName(), clock.instant()));
        return UserResponse.from(account);
    }
}

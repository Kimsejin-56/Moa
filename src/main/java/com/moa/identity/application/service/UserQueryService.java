package com.moa.identity.application.service;

import com.moa.global.exception.BusinessException;
import com.moa.identity.application.port.in.FindUser;
import com.moa.identity.application.port.out.UserAccountRepository;
import com.moa.identity.application.response.LoginAccountResponse;
import com.moa.identity.application.response.UserResponse;
import com.moa.identity.domain.UserErrorCode;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
class UserQueryService implements FindUser {

    private final UserAccountRepository userAccountRepository;

    @Override
    public UserResponse find(Long userId) {
        return userAccountRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
    }

    @Override
    public Optional<LoginAccountResponse> findLoginAccount(String loginId) {
        return userAccountRepository.findByLoginId(loginId).map(LoginAccountResponse::from);
    }
}

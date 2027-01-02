package com.moa.identity.adapter.out.persistence;

import com.moa.global.exception.BusinessException;
import com.moa.identity.application.port.out.UserAccountRepository;
import com.moa.identity.domain.UserAccount;
import com.moa.identity.domain.UserErrorCode;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class UserAccountPersistenceAdapter implements UserAccountRepository {

    private final UserAccountJpaRepository userAccountJpaRepository;

    @Override
    public Optional<UserAccount> findById(Long id) {
        return userAccountJpaRepository.findById(id);
    }

    @Override
    public Optional<UserAccount> findByLoginId(String loginId) {
        return userAccountJpaRepository.findByLoginId(loginId);
    }

    @Override
    public UserAccount save(UserAccount account) {
        try {
            return userAccountJpaRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            if (isLoginIdDuplicated(ex)) {
                throw new BusinessException(UserErrorCode.LOGIN_ID_DUPLICATED);
            }
            throw ex;
        }
    }

    private static boolean isLoginIdDuplicated(DataIntegrityViolationException ex) {
        return ex.getCause() instanceof ConstraintViolationException violation
                && violation.getConstraintName() != null
                && violation.getConstraintName().endsWith("uk_users_login_id");
    }
}

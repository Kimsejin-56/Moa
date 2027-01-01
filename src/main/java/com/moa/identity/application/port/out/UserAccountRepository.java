package com.moa.identity.application.port.out;

import com.moa.identity.domain.UserAccount;
import java.util.Optional;

public interface UserAccountRepository {

    Optional<UserAccount> findById(Long id);

    Optional<UserAccount> findByLoginId(String loginId);

    /** 이미 있는 아이디면 LOGIN_ID_DUPLICATED 오류를 낸다. */
    UserAccount save(UserAccount account);
}

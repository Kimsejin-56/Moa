package com.moa.identity.application.port.out;

import com.moa.identity.domain.UserAccount;
import java.util.Optional;

public interface UserAccountRepository {

    Optional<UserAccount> findById(Long id);

    Optional<UserAccount> findByLoginId(String loginId);

    UserAccount save(UserAccount account);
}

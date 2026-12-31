package com.moa.identity.application.port.out;

import com.moa.identity.domain.UserAccount;
import java.util.Optional;

public interface UserAccountStore {

    Optional<UserAccount> findByLoginId(String loginId);

    void save(UserAccount account);
}

package com.moa.identity.application;

import com.moa.identity.application.port.out.UserAccountStore;
import com.moa.identity.domain.UserAccount;
import java.time.Instant;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountService {

    private final UserAccountStore store;
    private final PasswordEncoder passwordEncoder;

    UserAccountService(UserAccountStore store, PasswordEncoder passwordEncoder) {
        this.store = store;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByLoginId(String loginId) {
        return store.findByLoginId(loginId);
    }

    /** 이미 있는 계정은 비밀번호를 포함해 바꾸지 않는다. */
    @Transactional
    public void registerIfAbsent(String loginId, String rawPassword, String displayName) {
        if (store.findByLoginId(loginId).isEmpty()) {
            store.save(new UserAccount(null, loginId, passwordEncoder.encode(rawPassword), displayName, Instant.now()));
        }
    }
}

package com.moa.identity.adapter.out.persistence;

import com.moa.identity.application.port.out.UserAccountStore;
import com.moa.identity.domain.UserAccount;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class UserAccountPersistenceAdapter implements UserAccountStore {

    private final UserAccountJpaRepository repository;

    UserAccountPersistenceAdapter(UserAccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<UserAccount> findByLoginId(String loginId) {
        return repository.findByLoginId(loginId).map(UserAccountEntity::toDomain);
    }

    @Override
    public void save(UserAccount account) {
        repository.save(UserAccountEntity.from(account));
    }
}

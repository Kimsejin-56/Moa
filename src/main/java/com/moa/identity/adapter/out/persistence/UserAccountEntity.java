package com.moa.identity.adapter.out.persistence;

import com.moa.identity.domain.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
class UserAccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String loginId;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String displayName;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected UserAccountEntity() {
        // JPA가 사용한다.
    }

    static UserAccountEntity from(UserAccount account) {
        var entity = new UserAccountEntity();
        entity.id = account.id();
        entity.loginId = account.loginId();
        entity.passwordHash = account.passwordHash();
        entity.displayName = account.displayName();
        entity.createdAt = account.createdAt();
        return entity;
    }

    UserAccount toDomain() {
        return new UserAccount(id, loginId, passwordHash, displayName, createdAt);
    }
}

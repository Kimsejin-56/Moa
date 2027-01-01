package com.moa.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 로그인 계정. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 로그인 아이디 (대소문자 구분, 중복 불가) */
    @Column(nullable = false, length = 50)
    private String loginId;

    /** 비밀번호 해시 (원문 저장 금지) */
    @Column(nullable = false, length = 100)
    private String passwordHash;

    /** 화면 표시 이름 (중복 가능) */
    @Column(nullable = false, length = 100)
    private String displayName;

    /** 가입 시각 */
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public static UserAccount register(String loginId, String passwordHash, String displayName, Instant now) {
        var account = new UserAccount();
        account.loginId = loginId;
        account.passwordHash = passwordHash;
        account.displayName = displayName;
        account.createdAt = now;
        return account;
    }
}

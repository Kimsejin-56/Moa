package com.moa.identity.domain;

import java.time.Instant;

/** 로그인 계정. 아직 저장하지 않은 계정은 id가 null이다. */
public record UserAccount(Long id, String loginId, String passwordHash, String displayName, Instant createdAt) {

    /** record 기본 구현은 해시와 이름까지 출력하므로 로그에 남지 않게 제외한다. */
    @Override
    public String toString() {
        return "UserAccount[id=" + id + "]";
    }
}

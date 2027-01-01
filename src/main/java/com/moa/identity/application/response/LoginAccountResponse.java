package com.moa.identity.application.response;

import com.moa.identity.domain.UserAccount;

/** 비밀번호를 확인하는 데만 쓴다. 해시가 들어 있으므로 API 응답으로 내보내지 않는다. */
public record LoginAccountResponse(Long userId, String loginId, String passwordHash) {

    public static LoginAccountResponse from(UserAccount account) {
        return new LoginAccountResponse(account.getId(), account.getLoginId(), account.getPasswordHash());
    }

    /** record 기본 구현은 해시까지 출력하므로 로그에 남지 않게 제외한다. */
    @Override
    public String toString() {
        return "LoginAccountResponse[userId=" + userId + "]";
    }
}

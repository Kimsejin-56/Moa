package com.moa.identity.application.response;

import com.moa.identity.domain.UserAccount;

/** 비밀번호 해시가 들어 있으므로 API 응답으로 내보내지 않는다. */
public record LoginAccountResponse(Long userId, String loginId, String passwordHash) {

    public static LoginAccountResponse from(UserAccount account) {
        return new LoginAccountResponse(account.getId(), account.getLoginId(), account.getPasswordHash());
    }

    @Override
    public String toString() {
        return "LoginAccountResponse[userId=" + userId + "]";
    }
}

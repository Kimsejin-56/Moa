package com.moa.identity.application.response;

import com.moa.identity.domain.UserAccount;

public record UserResponse(Long userId, String loginId, String displayName) {

    public static UserResponse from(UserAccount account) {
        return new UserResponse(account.getId(), account.getLoginId(), account.getDisplayName());
    }
}

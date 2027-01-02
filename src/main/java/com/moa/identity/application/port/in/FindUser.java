package com.moa.identity.application.port.in;

import com.moa.identity.application.response.LoginAccountResponse;
import com.moa.identity.application.response.UserResponse;
import java.util.Optional;

public interface FindUser {

    UserResponse find(Long userId);

    Optional<LoginAccountResponse> findLoginAccount(String loginId);
}

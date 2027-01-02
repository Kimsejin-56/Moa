package com.moa.identity.application.port.in;

import com.moa.identity.application.response.UserResponse;
import com.moa.identity.domain.request.UserRegisterRequest;

public interface RegisterUser {

    UserResponse register(UserRegisterRequest request);
}

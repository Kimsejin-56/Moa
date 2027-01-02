package com.moa.identity.adapter.in.web;

import com.moa.identity.application.port.in.FindUser;
import com.moa.identity.application.port.in.RegisterUser;
import com.moa.identity.application.response.UserResponse;
import com.moa.identity.domain.request.UserRegisterRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
class UserController {

    private final RegisterUser registerUser;
    private final FindUser findUser;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse register(@RequestBody @Valid UserRegisterRequest request) {
        return registerUser.register(request);
    }

    @GetMapping("/me")
    UserResponse me(@AuthenticationPrincipal(expression = "id") Long userId) {
        return findUser.find(userId);
    }
}

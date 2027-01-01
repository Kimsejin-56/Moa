package com.moa.identity.adapter.in.local;

import com.moa.identity.application.port.in.FindUser;
import com.moa.identity.application.port.in.RegisterUser;
import com.moa.identity.domain.request.UserRegisterRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 로컬 프로필에서만 합성 계정 3개를 만든다. */
@Component
@Profile("local")
class LocalUserInitializer implements ApplicationRunner {

    private final FindUser findUser;
    private final RegisterUser registerUser;
    private final String password;

    LocalUserInitializer(
            FindUser findUser,
            RegisterUser registerUser,
            @Value("${moa.local-user-password}") String password) {
        this.findUser = findUser;
        this.registerUser = registerUser;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        registerIfAbsent("organizer1", "총무 하나");
        registerIfAbsent("organizer2", "총무 둘");
        registerIfAbsent("participant1", "참가자 하나");
    }

    private void registerIfAbsent(String loginId, String displayName) {
        if (findUser.findLoginAccount(loginId).isEmpty()) {
            registerUser.register(new UserRegisterRequest(loginId, password, displayName));
        }
    }
}

package com.moa.identity.adapter.in.local;

import com.moa.identity.application.UserAccountService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 로컬 프로필에서만 합성 계정 3개를 만든다. */
@Component
@Profile("local")
class LocalUserInitializer implements ApplicationRunner {

    private final UserAccountService userAccounts;
    private final String password;

    LocalUserInitializer(UserAccountService userAccounts, @Value("${moa.local-user-password}") String password) {
        this.userAccounts = userAccounts;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        userAccounts.registerIfAbsent("organizer1", password, "총무 하나");
        userAccounts.registerIfAbsent("organizer2", password, "총무 둘");
        userAccounts.registerIfAbsent("participant1", password, "참가자 하나");
    }
}

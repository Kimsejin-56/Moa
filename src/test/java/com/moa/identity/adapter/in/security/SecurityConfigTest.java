package com.moa.identity.adapter.in.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** DB 없이 접근 정책만 확인한다. 없는 경로의 404는 보안 필터를 통과했다는 뜻이다. */
@WebMvcTest(controllers = SecurityConfigTest.NoController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Test
    void anonymousRequestIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/unknown")).andExpect(status().isUnauthorized());
    }

    @Test
    void otherActuatorPathsAreNotPublic() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedRequestPassesSecurity() throws Exception {
        mvc.perform(get("/api/v1/unknown").with(user(new LoginUser(1L, "organizer1", "unused"))))
                .andExpect(status().isNotFound());
    }

    /** 다른 모듈의 컨트롤러를 불러오지 않게 한다. */
    static class NoController {
    }
}

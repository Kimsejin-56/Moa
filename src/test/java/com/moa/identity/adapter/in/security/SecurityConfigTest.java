package com.moa.identity.adapter.in.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** DB 없이 접근 정책만 확인한다. 아직 컨트롤러가 없으므로 404는 보안 필터를 통과했다는 뜻이다. */
@WebMvcTest
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Test
    void anonymousRequestIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/events")).andExpect(status().isUnauthorized());
    }

    @Test
    void otherActuatorPathsAreNotPublic() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedRequestPassesSecurity() throws Exception {
        mvc.perform(get("/api/v1/events").with(user(new LoginUser(1L, "organizer1", "unused"))))
                .andExpect(status().isNotFound());
    }
}

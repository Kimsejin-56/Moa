package com.moa.identity.adapter.in.security;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** DB와 Redis 없이 접근 정책만 확인한다. 없는 경로의 404는 보안 필터를 통과했다는 뜻이다. */
@WebMvcTest(controllers = SecurityConfigTest.NoController.class)
@Import(SecurityConfig.class)
@DisplayName("보안 설정")
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UserDetailsService userDetailsService;

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/unknown", "/actuator/env", "/login", "/logout"})
    @DisplayName("로그인하지 않으면 공개한 경로 외에는 볼 수 없다")
    void anonymousRequestIsUnauthorized(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("로그인한 요청은 보안 필터를 통과한다")
    void authenticatedRequestPassesSecurity() throws Exception {
        mvc.perform(get("/api/v1/unknown").with(user("organizer1"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("로그인해도 CSRF 토큰이 없으면 변경 요청을 거절한다")
    void changeRequiresCsrfToken() throws Exception {
        mvc.perform(post("/api/v1/unknown").with(user("organizer1")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("로그인 중 DB 장애를 비밀번호 오류로 알리지 않는다")
    void databaseFailureIsNotLoginFailure() throws Exception {
        when(userDetailsService.loadUserByUsername("organizer1"))
                .thenThrow(new DataAccessResourceFailureException("연결 실패"));

        mvc.perform(post("/api/v1/login").param("loginId", "organizer1").param("password", "12345678").with(csrf()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    /** 다른 모듈의 컨트롤러를 불러오지 않게 한다. */
    static class NoController {
    }
}

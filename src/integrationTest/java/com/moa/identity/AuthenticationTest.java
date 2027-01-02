package com.moa.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.moa.Browser;
import com.moa.IntegrationTest;
import com.moa.SecondServer;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;

@IntegrationTest
@DisplayName("회원가입과 로그인")
class AuthenticationTest {

    private static final String LOGIN_ID = "organizer1";
    private static final String PASSWORD = "test-only-password";

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    RedisConnectionFactory redisConnectionFactory;

    @Autowired
    MySQLContainer mysql;

    @Autowired
    GenericContainer<?> redis;

    Browser browser;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM users");
        try (var connection = redisConnectionFactory.getConnection()) {
            connection.serverCommands().flushAll();
        }
        browser = new Browser();
    }

    @AfterEach
    void clean() {
        browser.close();
        jdbc.update("DELETE FROM users");
    }

    @Nested
    @DisplayName("회원가입")
    class SignUp {

        @Test
        @DisplayName("가입한 계정으로 로그인하면 내 정보를 조회한다")
        void signedUpUserCanLogin() throws Exception {
            var created = browser.signUp(port, account(LOGIN_ID, PASSWORD, "총무 하나"));
            assertThat(created.statusCode()).isEqualTo(201);
            assertThat(created.body()).doesNotContain(PASSWORD).doesNotContain(passwordHash());

            assertThat(browser.login(port, LOGIN_ID, PASSWORD).statusCode()).isEqualTo(204);

            var me = browser.get(port, "/api/v1/users/me");
            assertThat(me.statusCode()).isEqualTo(200);
            assertThat(me.body()).isEqualTo(created.body());
            assertThat(JsonPath.<String>read(me.body(), "$.loginId")).isEqualTo(LOGIN_ID);
            assertThat(JsonPath.<String>read(me.body(), "$.displayName")).isEqualTo("총무 하나");
        }

        @ParameterizedTest
        @CsvSource({
            "abcd, 12345678, 가",
            "abcdefghij0123456789, pass word!, 이름"})
        @DisplayName("허용 범위의 경계값으로 가입하고 로그인한다")
        void boundaryValues(String loginId, String password, String displayName) throws Exception {
            assertThat(browser.signUp(port, account(loginId, password, displayName)).statusCode()).isEqualTo(201);
            assertThat(browser.login(port, loginId, password).statusCode()).isEqualTo(204);
        }

        @Test
        @DisplayName("비밀번호는 64자까지 모두 비교한다")
        void longestPasswordIsComparedInFull() throws Exception {
            var longest = "a".repeat(64);
            assertThat(browser.signUp(port, account(LOGIN_ID, longest, "총무")).statusCode()).isEqualTo(201);

            assertThat(browser.login(port, LOGIN_ID, "a".repeat(63) + "b").statusCode()).isEqualTo(401);
            assertThat(browser.login(port, LOGIN_ID, longest).statusCode()).isEqualTo(204);
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "{\"loginId\":\"abc\",\"password\":\"12345678\",\"displayName\":\"총무\"}",
            "{\"loginId\":\"abcdefghij01234567890\",\"password\":\"12345678\",\"displayName\":\"총무\"}",
            "{\"loginId\":\"Organizer1\",\"password\":\"12345678\",\"displayName\":\"총무\"}",
            "{\"loginId\":\"organizer1\",\"password\":\"1234567\",\"displayName\":\"총무\"}",
            "{\"loginId\":\"organizer1\",\"password\":\"비밀번호여덟글자임\",\"displayName\":\"총무\"}",
            "{\"loginId\":\"organizer1\",\"password\":\"12345678\",\"displayName\":\" \"}",
            "{\"loginId\":\"organizer1\",\"password\":\"12345678\"}",
            "{\"password\":\"12345678\",\"displayName\":\"총무\"}",
            "{\"loginId\":\"organizer1\",\"displayName\":\"총무\"}"})
        @DisplayName("형식에 맞지 않으면 가입되지 않는다")
        void invalidInput(String body) throws Exception {
            assertError(browser.signUp(port, body), 400, "INVALID_REQUEST");
            assertThat(userCount()).isZero();
        }

        @Test
        @DisplayName("비밀번호가 65자이거나 이름이 51자이면 가입되지 않는다")
        void tooLong() throws Exception {
            assertError(browser.signUp(port, account(LOGIN_ID, "a".repeat(65), "총무")), 400, "INVALID_REQUEST");
            assertError(browser.signUp(port, account(LOGIN_ID, PASSWORD, "가".repeat(51))), 400, "INVALID_REQUEST");
            assertThat(userCount()).isZero();
        }

        @Test
        @DisplayName("이미 있는 아이디로 가입하면 거절하고 기존 계정은 그대로 둔다")
        void duplicatedLoginId() throws Exception {
            signUp();

            assertError(browser.signUp(port, account(LOGIN_ID, "another-password", "다른 사람")),
                    409, "LOGIN_ID_DUPLICATED");

            assertThat(browser.login(port, LOGIN_ID, "another-password").statusCode()).isEqualTo(401);
            assertThat(browser.login(port, LOGIN_ID, PASSWORD).statusCode()).isEqualTo(204);
        }

        @Test
        @DisplayName("같은 아이디로 동시에 가입해도 한 명만 성공한다")
        void concurrentSignUp() throws Exception {
            int attempts = 10;
            var ready = new CountDownLatch(attempts);
            var start = new CountDownLatch(1);
            var results = new ArrayList<Future<Integer>>();
            try (var executor = Executors.newFixedThreadPool(attempts)) {
                for (int i = 0; i < attempts; i++) {
                    results.add(executor.submit(() -> {
                        try (var each = new Browser()) {
                            each.get(port, "/actuator/health");
                            ready.countDown();
                            start.await();
                            return each.signUp(port, account(LOGIN_ID, PASSWORD, "총무")).statusCode();
                        }
                    }));
                }
                ready.await();
                start.countDown();
            }

            var statuses = new ArrayList<Integer>();
            for (var result : results) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsOnlyOnce(201);
            assertThat(statuses).filteredOn(status -> status == 409).hasSize(attempts - 1);
            assertThat(userCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("로그인")
    class Login {

        @Test
        @DisplayName("없는 아이디와 틀린 비밀번호를 구분할 수 없게 응답한다")
        void failureDoesNotRevealWhetherAccountExists() throws Exception {
            signUp();

            var wrongPassword = browser.login(port, LOGIN_ID, "wrong-password");
            var unknownId = browser.login(port, "nobody", PASSWORD);

            assertError(wrongPassword, 401, "LOGIN_FAILED");
            assertThat(unknownId.statusCode()).isEqualTo(401);
            assertThat(unknownId.body()).isEqualTo(wrongPassword.body());
            assertError(browser.get(port, "/api/v1/users/me"), 401, "UNAUTHORIZED");
        }

        @Test
        @DisplayName("아이디의 대소문자를 구분한다")
        void loginIdIsCaseSensitive() throws Exception {
            signUp();

            assertError(browser.login(port, "ORGANIZER1", PASSWORD), 401, "LOGIN_FAILED");
        }

        @Test
        @DisplayName("다시 로그인하면 세션 ID가 바뀌고 이전 ID는 쓸 수 없다")
        void sessionIdChangesOnLogin() throws Exception {
            signUp();
            login();
            var before = browser.sessionId().orElseThrow();

            login();

            assertThat(browser.sessionId()).isPresent().get().isNotEqualTo(before);
            assertThat(statusOfMeWith(before, port)).isEqualTo(401);
        }

        @Test
        @DisplayName("세션 쿠키는 자바스크립트가 읽을 수 없고 다른 사이트의 요청에 실리지 않는다")
        void sessionCookieIsProtected() throws Exception {
            signUp();

            var cookies = browser.login(port, LOGIN_ID, PASSWORD).headers().allValues("Set-Cookie");

            assertThat(cookies).filteredOn(cookie -> cookie.startsWith("SESSION=")).singleElement().asString()
                    .contains("HttpOnly").contains("SameSite=Lax");
        }

        @Test
        @DisplayName("비밀번호 해시를 Redis에 저장하지 않는다")
        void passwordHashIsNotStoredInSession() throws Exception {
            signUp();
            login();

            var stored = new StringBuilder();
            try (var connection = redisConnectionFactory.getConnection()) {
                for (var key : connection.keyCommands().keys("*".getBytes(StandardCharsets.UTF_8))) {
                    connection.hashCommands().hGetAll(key).values()
                            .forEach(value -> stored.append(new String(value, StandardCharsets.ISO_8859_1)));
                }
            }
            assertThat(stored).contains(LOGIN_ID).doesNotContain(passwordHash()).doesNotContain(PASSWORD);
        }

        @Test
        @DisplayName("로그인 중 DB 오류가 나면 비밀번호가 틀린 것처럼 알리지 않는다")
        void databaseFailureIsNotLoginFailure() throws Exception {
            signUp();
            jdbc.execute("RENAME TABLE users TO users_unavailable");
            try {
                assertError(browser.login(port, LOGIN_ID, PASSWORD), 500, "INTERNAL_ERROR");
            } finally {
                jdbc.execute("RENAME TABLE users_unavailable TO users");
            }
        }

        @Test
        @DisplayName("로그인하지 않은 요청은 세션을 만들지 않는다")
        void anonymousRequestCreatesNoSession() throws Exception {
            browser.get(port, "/actuator/health");
            browser.get(port, "/api/v1/users/me");
            browser.login(port, LOGIN_ID, "wrong-password");

            assertThat(browser.sessionId()).isEmpty();
            try (var connection = redisConnectionFactory.getConnection()) {
                assertThat(connection.serverCommands().dbSize()).isZero();
            }
        }
    }

    @Nested
    @DisplayName("서버가 두 대일 때")
    class TwoServers {

        @Test
        @DisplayName("한 서버에서 로그인하면 다른 서버에서도 인증되고, 로그아웃하면 모두 끊긴다")
        void loginAndLogoutApplyToEveryServer() throws Exception {
            try (var second = new SecondServer(mysql, redis)) {
                signUp();
                login();
                var sessionId = browser.sessionId().orElseThrow();
                assertThat(browser.get(second.port(), "/api/v1/users/me").statusCode()).isEqualTo(200);

                assertThat(browser.logout(second.port()).statusCode()).isEqualTo(204);

                assertThat(browser.sessionId()).isEmpty();
                assertThat(statusOfMeWith(sessionId, port)).isEqualTo(401);
                assertThat(statusOfMeWith(sessionId, second.port())).isEqualTo(401);
            }
        }
    }

    @Nested
    @DisplayName("접근 정책")
    class Access {

        @Test
        @DisplayName("상태 확인은 로그인 없이 볼 수 있고 상세 정보는 나오지 않는다")
        void healthIsPublicWithoutDetails() throws Exception {
            var response = browser.get(port, "/actuator/health");

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).isEqualTo("{\"status\":\"UP\"}");
        }

        @ParameterizedTest
        @ValueSource(strings = {"/api/v1/users/me", "/api/v1/unknown", "/actuator/env", "/login", "/logout"})
        @DisplayName("로그인하지 않으면 공개한 경로 외에는 볼 수 없다")
        void anonymousRequestIsUnauthorized(String path) throws Exception {
            assertError(browser.get(port, path), 401, "UNAUTHORIZED");
        }

        @ParameterizedTest
        @ValueSource(strings = {"/api/v1/users", "/api/v1/login", "/api/v1/logout", "/api/v1/events"})
        @DisplayName("로그인했더라도 CSRF 토큰이 없는 변경 요청은 거절한다")
        void changeRequiresCsrfToken(String path) throws Exception {
            signUp();
            login();

            assertError(browser.postWithoutCsrfToken(port, path), 403, "FORBIDDEN");

            assertThat(browser.get(port, "/api/v1/users/me").statusCode()).isEqualTo(200);
        }
    }

    private void signUp() throws Exception {
        assertThat(browser.signUp(port, account(LOGIN_ID, PASSWORD, "총무 하나")).statusCode()).isEqualTo(201);
    }

    private void login() throws Exception {
        assertThat(browser.login(port, LOGIN_ID, PASSWORD).statusCode()).isEqualTo(204);
    }

    private static int statusOfMeWith(String sessionId, int port) throws Exception {
        try (var other = new Browser()) {
            other.useSessionId(sessionId);
            return other.get(port, "/api/v1/users/me").statusCode();
        }
    }

    private String passwordHash() {
        return jdbc.queryForObject("SELECT password_hash FROM users WHERE login_id = ?", String.class, LOGIN_ID);
    }

    private int userCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo(code);
    }

    private static String account(String loginId, String password, String displayName) {
        return "{\"loginId\":\"%s\",\"password\":\"%s\",\"displayName\":\"%s\"}"
                .formatted(loginId, password, displayName);
    }
}

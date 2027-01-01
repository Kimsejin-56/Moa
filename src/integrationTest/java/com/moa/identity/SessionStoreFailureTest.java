package com.moa.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.moa.Browser;
import com.moa.ContainerConfig;
import com.moa.IntegrationTest;
import com.moa.SecondServer;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;

/** 다른 테스트가 쓰는 Redis를 멈추지 않도록 전용 Redis와 서버를 쓴다. */
@IntegrationTest
@DisplayName("세션 저장소 장애")
class SessionStoreFailureTest {

    private static final String PASSWORD = "test-only-password";

    @Autowired
    MySQLContainer mysql;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM users");
    }

    @Test
    @DisplayName("Redis가 응답하지 않으면 곧바로 503을 주고, 살아나면 기존 로그인을 그대로 쓴다")
    void failsFastAndRecovers() throws Exception {
        try (var redis = ContainerConfig.newRedis(); var browser = new Browser()) {
            redis.start();
            try (var server = new SecondServer(mysql, redis)) {
                int port = server.port();
                assertThat(browser.signUp(port,
                        "{\"loginId\":\"organizer1\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"총무\"}")
                        .statusCode()).isEqualTo(201);
                assertThat(browser.login(port, "organizer1", PASSWORD).statusCode()).isEqualTo(204);

                pause(redis);
                assertUnavailable(() -> browser.get(port, "/api/v1/users/me"));
                assertUnavailable(() -> browser.get(port, "/api/v1/events"));
                assertUnavailable(() -> browser.logout(port));
                try (var other = new Browser()) {
                    assertUnavailable(() -> other.login(port, "organizer1", PASSWORD));
                }

                unpause(redis);
                assertThat(browser.get(port, "/api/v1/users/me").statusCode()).isEqualTo(200);

                redis.stop();
                assertUnavailable(() -> browser.get(port, "/api/v1/users/me"));
            }
        }
    }

    private static void assertUnavailable(Callable<HttpResponse<String>> request) throws Exception {
        var startedAt = Instant.now();
        var response = request.call();

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(Duration.between(startedAt, Instant.now())).isLessThan(Duration.ofSeconds(5));
    }

    private static void pause(GenericContainer<?> redis) {
        redis.getDockerClient().pauseContainerCmd(redis.getContainerId()).exec();
    }

    private static void unpause(GenericContainer<?> redis) {
        redis.getDockerClient().unpauseContainerCmd(redis.getContainerId()).exec();
    }
}

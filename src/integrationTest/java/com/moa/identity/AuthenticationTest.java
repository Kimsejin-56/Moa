package com.moa.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.moa.IntegrationTest;
import com.moa.identity.application.UserAccountService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class AuthenticationTest {

    private static final String PASSWORD = "test-only-password";

    @LocalServerPort
    int port;

    @Autowired
    UserAccountService userAccounts;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM users");
        userAccounts.registerIfAbsent("organizer1", PASSWORD, "총무 하나");
    }

    @Test
    void healthIsPublicWithoutDetails() throws Exception {
        var response = get("/actuator/health", null, null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("{\"status\":\"UP\"}");
    }

    @Test
    void anonymousApiRequestIsUnauthorized() throws Exception {
        assertThat(get("/api/v1/events", null, null).statusCode()).isEqualTo(401);
    }

    @Test
    void storedUserCanAuthenticate() throws Exception {
        // 아직 API가 없으므로 404는 인증을 통과했다는 뜻이다.
        assertThat(get("/api/v1/events", "organizer1", PASSWORD).statusCode()).isEqualTo(404);
    }

    @Test
    void wrongCredentialsAreRejected() throws Exception {
        assertThat(get("/api/v1/events", "organizer1", "wrong").statusCode()).isEqualTo(401);
        assertThat(get("/api/v1/events", "ORGANIZER1", PASSWORD).statusCode()).isEqualTo(401);
    }

    @Test
    void registeringAgainKeepsExistingPassword() throws Exception {
        userAccounts.registerIfAbsent("organizer1", "another-password", "다른 이름");

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class)).isEqualTo(1);
        assertThat(get("/api/v1/events", "organizer1", PASSWORD).statusCode()).isEqualTo(404);
    }

    private HttpResponse<String> get(String path, String loginId, String password) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (loginId != null) {
            var credentials = (loginId + ":" + password).getBytes(StandardCharsets.UTF_8);
            request.header("Authorization", "Basic " + Base64.getEncoder().encodeToString(credentials));
        }
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}

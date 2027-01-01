package com.moa.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moa.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
@DisplayName("행사 API")
class EventApiTest {

    private static final String PASSWORD = "test-only-password";
    private static final String OWNER = "event-owner";
    private static final String OTHER = "event-other";

    private static final String CREATE_BODY = """
            {"title":"모아 동아리 워크숍","capacity":6,"feeKrw":50000,
             "opensAt":"2027-01-01T00:00:00+09:00",
             "closesAt":"2027-01-10T00:00:00+09:00",
             "startsAt":"2027-01-15T12:00:00+09:00"}""";
    private static final String UPDATE_BODY = """
            {"title":"새 제목",
             "opensAt":"2027-02-01T00:00:00+09:00",
             "closesAt":"2027-02-10T00:00:00+09:00",
             "startsAt":"2027-02-15T12:00:00+09:00"}""";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    Long ownerId;
    Long otherId;

    @BeforeEach
    void setUp() {
        clean();
        ownerId = register(OWNER);
        otherId = register(OTHER);
    }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM events");
        jdbc.update("DELETE FROM users");
    }

    @Nested
    @DisplayName("생성")
    class Create {

        @Test
        @DisplayName("201과 저장된 행사를 돌려준다")
        void returnsCreatedEvent() throws Exception {
            send(post("/api/v1/events"), CREATE_BODY)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.eventId").isNumber())
                    .andExpect(jsonPath("$.title").value("모아 동아리 워크숍"))
                    .andExpect(jsonPath("$.capacity").value(6))
                    .andExpect(jsonPath("$.feeKrw").value(50_000));

            assertThat(countEvents()).isEqualTo(1);
        }

        @Test
        @DisplayName("소유자는 요청 본문이 아니라 로그인한 사용자다")
        void ownerIsLoginUser() throws Exception {
            send(post("/api/v1/events"), CREATE_BODY.replaceFirst("\\{", "{\"ownerId\":" + otherId + ","))
                    .andExpect(status().isCreated());

            assertThat(jdbc.queryForObject("SELECT owner_id FROM events", Long.class)).isEqualTo(ownerId);
        }

        @Test
        @DisplayName("한국 시각으로 보낸 일정을 같은 순간의 UTC로 저장한다")
        void storesUtc() throws Exception {
            send(post("/api/v1/events"), CREATE_BODY).andExpect(status().isCreated());

            assertThat(jdbc.queryForObject(
                    "SELECT DATE_FORMAT(opens_at, '%Y-%m-%d %H:%i:%s') FROM events", String.class))
                    .isEqualTo("2026-12-31 15:00:00");
        }

        @ParameterizedTest(name = "{0} -> {1}")
        @CsvSource(delimiter = '|', value = {
                "\"title\":\"모아 동아리 워크숍\"  | \"title\":\" \"",
                "\"capacity\":6                    | \"capacity\":0",
                "\"capacity\":6                    | \"capacity\":6.9",
                "\"feeKrw\":50000                  | \"feeKrw\":-1",
                "\"feeKrw\":50000                  | \"feeKrw\":50000.5",
                "\"feeKrw\":50000                  | \"feeKrw\":null",
                "\"feeKrw\":50000                  | \"feeKrw\":\"5만원\"",
                "2027-01-01T00:00:00+09:00         | 2027-01-01T00:00:00",
        })
        @DisplayName("형식이 틀리면 400이고 저장하지 않는다")
        void rejectsInvalidRequest(String valid, String invalid) throws Exception {
            assertThat(CREATE_BODY).contains(valid);

            send(post("/api/v1/events"), CREATE_BODY.replace(valid, invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

            assertThat(countEvents()).isZero();
        }

        @Test
        @DisplayName("모집 기간이 업무 규칙에 어긋나면 422이고 저장하지 않는다")
        void rejectsInvalidPeriod() throws Exception {
            send(post("/api/v1/events"), CREATE_BODY.replace("2027-01-10T00:00:00", "2027-01-01T00:00:00"))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_EVENT_PERIOD"));

            assertThat(countEvents()).isZero();
        }
    }

    @Nested
    @DisplayName("목록")
    class FindAll {

        @Test
        @DisplayName("내 행사만 최신순으로 보여 준다")
        void returnsOnlyMineNewestFirst() throws Exception {
            insertEvent(ownerId, "첫째");
            insertEvent(otherId, "남의 행사");
            insertEvent(ownerId, "둘째");

            send(get("/api/v1/events"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.events[*].title").value(contains("둘째", "첫째")))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        @DisplayName("페이지가 겹치거나 빠지지 않는다")
        void pagesDoNotOverlap() throws Exception {
            insertEvent(ownerId, "첫째");
            insertEvent(ownerId, "둘째");
            insertEvent(ownerId, "셋째");

            send(get("/api/v1/events?page=0&size=2"))
                    .andExpect(jsonPath("$.events[*].title").value(contains("셋째", "둘째")))
                    .andExpect(jsonPath("$.hasNext").value(true));
            send(get("/api/v1/events?page=1&size=2"))
                    .andExpect(jsonPath("$.events[*].title").value(contains("첫째")))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @ParameterizedTest
        @ValueSource(strings = {"page=-1", "size=0", "size=101", "size=abc"})
        @DisplayName("페이지 범위를 벗어나면 400이다")
        void rejectsInvalidPage(String query) throws Exception {
            send(get("/api/v1/events?" + query))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    @DisplayName("상세")
    class Find {

        @Test
        @DisplayName("내 행사를 보여 준다")
        void returnsMine() throws Exception {
            var eventId = insertEvent(ownerId, "내 행사");

            send(get("/api/v1/events/{id}", eventId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.eventId").value(eventId))
                    .andExpect(jsonPath("$.title").value("내 행사"));
        }

        @Test
        @DisplayName("남의 행사와 없는 행사는 똑같이 404라서 존재 여부를 알 수 없다")
        void hidesOthersEvent() throws Exception {
            var othersEventId = insertEvent(otherId, "남의 행사");

            for (var eventId : new long[] {othersEventId, othersEventId + 1}) {
                send(get("/api/v1/events/{id}", eventId))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"))
                        .andExpect(jsonPath("$.detail").value("행사를 찾을 수 없습니다."));
            }
        }
    }

    @Nested
    @DisplayName("수정")
    class Update {

        @Test
        @DisplayName("제목과 일정만 바꾸고, 본문에 회비와 정원이 있어도 바꾸지 않는다")
        void changesOnlyTitleAndSchedule() throws Exception {
            var eventId = insertEvent(ownerId, "옛 제목");
            var before = row(eventId);

            send(patch("/api/v1/events/{id}", eventId),
                    UPDATE_BODY.replaceFirst("\\{", "{\"capacity\":999,\"feeKrw\":1,"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value("새 제목"));

            var after = row(eventId);
            assertThat(after.get("title")).isEqualTo("새 제목");
            assertThat(after.get("opens_at")).isNotEqualTo(before.get("opens_at"));
            for (var unchanged : new String[] {"owner_id", "capacity", "fee_krw", "created_at"}) {
                assertThat(after.get(unchanged)).as(unchanged).isEqualTo(before.get(unchanged));
            }
        }

        @Test
        @DisplayName("남의 행사는 404이고 값이 바뀌지 않는다")
        void cannotChangeOthersEvent() throws Exception {
            var eventId = insertEvent(otherId, "남의 행사");
            var before = row(eventId);

            send(patch("/api/v1/events/{id}", eventId), UPDATE_BODY)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));

            assertThat(row(eventId)).isEqualTo(before);
        }

        @Test
        @DisplayName("형식이 틀리면 400이고 값이 바뀌지 않는다")
        void rejectsInvalidRequest() throws Exception {
            assertRejected(UPDATE_BODY.replace("새 제목", " "), 400, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("모집 기간이 잘못되면 422이고 값이 바뀌지 않는다")
        void rejectsInvalidPeriod() throws Exception {
            assertRejected(UPDATE_BODY.replace("2027-02-10", "2027-02-01"), 422, "INVALID_EVENT_PERIOD");
        }

        private void assertRejected(String body, int expectedStatus, String expectedCode) throws Exception {
            var eventId = insertEvent(ownerId, "옛 제목");
            var before = row(eventId);

            send(patch("/api/v1/events/{id}", eventId), body)
                    .andExpect(status().is(expectedStatus))
                    .andExpect(jsonPath("$.code").value(expectedCode));

            assertThat(row(eventId)).isEqualTo(before);
        }
    }

    @Test
    @DisplayName("로그인하지 않으면 네 API 모두 401이다")
    void requiresLogin() throws Exception {
        var eventId = insertEvent(ownerId, "내 행사");

        for (var request : new MockHttpServletRequestBuilder[] {
                post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY),
                get("/api/v1/events"),
                get("/api/v1/events/{id}", eventId),
                patch("/api/v1/events/{id}", eventId).contentType(MediaType.APPLICATION_JSON).content(UPDATE_BODY)}) {
            mvc.perform(request).andExpect(status().isUnauthorized());
        }
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(httpBasic(OWNER, PASSWORD)));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long register(String loginId) {
        jdbc.update("INSERT INTO users (login_id, password_hash, display_name, created_at)"
                + " VALUES (?, ?, '총무', UTC_TIMESTAMP(6))", loginId, "{noop}" + PASSWORD);
        return jdbc.queryForObject("SELECT id FROM users WHERE login_id = ?", Long.class, loginId);
    }

    /** 조회와 수정 테스트가 생성 API에 기대지 않도록 직접 넣는다. */
    private long insertEvent(Long ownerId, String title) {
        jdbc.update("""
                INSERT INTO events (owner_id, title, capacity, fee_krw, opens_at, closes_at, starts_at, created_at, updated_at)
                VALUES (?, ?, 6, 50000, '2027-01-01 00:00:00', '2027-01-10 00:00:00', '2027-01-15 00:00:00',
                        '2026-12-20 00:00:00', '2026-12-20 00:00:00')
                """, ownerId, title);
        return jdbc.queryForObject("SELECT MAX(id) FROM events", Long.class);
    }

    private int countEvents() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM events", Integer.class);
    }

    private Map<String, Object> row(long eventId) {
        return jdbc.queryForMap("SELECT * FROM events WHERE id = ?", eventId);
    }
}

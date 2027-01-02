package com.moa.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.moa.IntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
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

/** 내부 구조를 바꿔도 동작이 같으면 통과해야 하므로 API로 준비하고 API로 확인한다. */
@IntegrationTest
@DisplayName("행사 API")
class EventApiTest {

    private static final String PASSWORD = "test-only-password";
    private static final String OWNER = "eventowner";
    private static final String OTHER = "eventother";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private static final Map<String, Cookie> SESSIONS = new HashMap<>();

    @BeforeEach
    void setUp() throws Exception {
        if (SESSIONS.isEmpty()) {
            jdbc.update("DELETE FROM users");
            SESSIONS.put(OWNER, signUpAndLogin(OWNER));
            SESSIONS.put(OTHER, signUpAndLogin(OTHER));
        }
    }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM events");
    }

    @Nested
    @DisplayName("생성")
    class Create {

        @Test
        @DisplayName("만든 행사를 입력한 그대로 조회한다")
        void createdEventCanBeFound() throws Exception {
            var expected = """
                    {"title":"모아 동아리 워크숍","capacity":6,"feeKrw":50000,
                     "opensAt":"2026-12-31T15:00:00Z",
                     "closesAt":"2027-01-09T15:00:00Z",
                     "startsAt":"2027-01-15T03:00:00Z"}""";

            var created = create(OWNER, createBody())
                    .andExpect(status().isCreated())
                    .andExpect(content().json(expected));

            find(OWNER, idOf(created)).andExpect(status().isOk()).andExpect(content().json(expected));
        }

        @Test
        @DisplayName("본문에 다른 사람을 소유자로 적어도 로그인한 총무의 행사가 된다")
        void ownerIsLoginUser() throws Exception {
            var othersId = jdbc.queryForObject("SELECT id FROM users WHERE login_id = ?", Long.class, OTHER);

            var eventId = idOf(create(OWNER, createBody("ownerId", othersId.toString())));

            find(OWNER, eventId).andExpect(status().isOk());
            find(OTHER, eventId).andExpect(status().isNotFound());
        }

        @ParameterizedTest(name = "{0} = {1}")
        @CsvSource({"capacity, 1", "capacity, 10000", "feeKrw, 1", "feeKrw, 10000000"})
        @DisplayName("정원은 1명부터 1만 명, 회비는 1원부터 1,000만 원까지 받는다")
        void acceptsLimits(String field, int value) throws Exception {
            var eventId = idOf(create(OWNER, createBody(field, String.valueOf(value))));

            find(OWNER, eventId).andExpect(jsonPath("$." + field).value(value));
        }

        @ParameterizedTest(name = "{0}자")
        @ValueSource(ints = {1, 100})
        @DisplayName("제목은 1자부터 100자까지 받는다")
        void acceptsTitleLimits(int length) throws Exception {
            create(OWNER, createBody("title", title(length))).andExpect(status().isCreated());
        }

        @ParameterizedTest(name = "{0} = {1}")
        @CsvSource(delimiter = '|', value = {
                "title    | null",
                "title    | \"\"",
                "title    | \"   \"",
                "title    | \"\\t\\n\"",
                "capacity | null",
                "capacity | -2147483648",
                "capacity | -1",
                "capacity | 0",
                "capacity | 10001",
                "capacity | 6.9",
                "feeKrw   | null",
                "feeKrw   | -1",
                "feeKrw   | 0",
                "feeKrw   | 10000001",
                "feeKrw   | 9223372036854775807",
                "feeKrw   | 50000.5",
                "feeKrw   | \"5만원\"",
                "opensAt  | null",
                "closesAt | null",
                "startsAt | null",
                "opensAt  | \"2027-01-01T00:00:00\"",
        })
        @DisplayName("값이 없거나 범위를 벗어나면 거절하고 행사를 만들지 않는다")
        void rejectsInvalidValue(String field, String value) throws Exception {
            assertNotCreated(createBody(field, value), 400, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("제목이 100자를 넘으면 거절한다")
        void rejectsTooLongTitle() throws Exception {
            assertNotCreated(createBody("title", title(101)), 400, "INVALID_REQUEST");
        }

        @ParameterizedTest(name = "{0} = {1}")
        @CsvSource({
                "closesAt, 2027-01-01T00:00:00+09:00",
                "startsAt, 2027-01-09T23:59:59+09:00",
        })
        @DisplayName("모집 기간이 없거나 모집이 끝나기 전에 시작하는 행사는 만들지 않는다")
        void rejectsInvalidPeriod(String field, String value) throws Exception {
            assertNotCreated(createBody(field, quoted(value)), 422, "INVALID_EVENT_PERIOD");
        }

        @Test
        @DisplayName("한국 시각으로 보낸 일정을 DB에는 UTC로 저장한다")
        void storesUtc() throws Exception {
            create(OWNER, createBody()).andExpect(status().isCreated());

            assertThat(jdbc.queryForObject(
                    "SELECT DATE_FORMAT(opens_at, '%Y-%m-%d %H:%i:%s') FROM events", String.class))
                    .isEqualTo("2026-12-31 15:00:00");
        }

        private void assertNotCreated(String body, int expectedStatus, String expectedCode) throws Exception {
            create(OWNER, body)
                    .andExpect(status().is(expectedStatus))
                    .andExpect(jsonPath("$.code").value(expectedCode));

            send(OWNER, get("/api/v1/events")).andExpect(jsonPath("$.events").value(empty()));
        }
    }

    @Nested
    @DisplayName("목록")
    class FindAll {

        @Test
        @DisplayName("내 행사만 최신순으로 보여 준다")
        void returnsOnlyMineNewestFirst() throws Exception {
            createEvent(OWNER, "첫째");
            createEvent(OTHER, "남의 행사");
            createEvent(OWNER, "둘째");

            send(OWNER, get("/api/v1/events"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.events[*].title").value(contains("둘째", "첫째")))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        @DisplayName("페이지를 넘겨도 행사가 겹치거나 빠지지 않는다")
        void pagesDoNotOverlap() throws Exception {
            createEvent(OWNER, "첫째");
            createEvent(OWNER, "둘째");
            createEvent(OWNER, "셋째");

            send(OWNER, get("/api/v1/events?page=0&size=2"))
                    .andExpect(jsonPath("$.events[*].title").value(contains("셋째", "둘째")))
                    .andExpect(jsonPath("$.hasNext").value(true));
            send(OWNER, get("/api/v1/events?page=1&size=2"))
                    .andExpect(jsonPath("$.events[*].title").value(contains("첫째")))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @ParameterizedTest
        @ValueSource(strings = {"page=-1", "size=0", "size=101", "size=abc"})
        @DisplayName("페이지 범위를 벗어나면 거절한다")
        void rejectsInvalidPage(String query) throws Exception {
            send(OWNER, get("/api/v1/events?" + query))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Test
    @DisplayName("남의 행사와 없는 행사는 똑같이 응답해 존재 여부를 알 수 없다")
    void hidesOthersEvent() throws Exception {
        var othersEventId = createEvent(OTHER, "남의 행사");

        for (var eventId : new long[] {othersEventId, othersEventId + 1}) {
            find(OWNER, eventId)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"))
                    .andExpect(jsonPath("$.detail").value("행사를 찾을 수 없습니다."));
        }
    }

    @Nested
    @DisplayName("수정")
    class Update {

        @Test
        @DisplayName("제목과 일정만 바뀌고, 본문에 적어도 정원과 회비는 바뀌지 않는다")
        void changesOnlyTitleAndSchedule() throws Exception {
            var eventId = createEvent(OWNER, "옛 제목");
            var expected = """
                    {"title":"새 제목","capacity":6,"feeKrw":50000,
                     "opensAt":"2027-01-31T15:00:00Z",
                     "closesAt":"2027-02-09T15:00:00Z",
                     "startsAt":"2027-02-15T03:00:00Z"}""";

            update(OWNER, eventId, updateBody("capacity", "999", "feeKrw", "1"))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expected));

            find(OWNER, eventId).andExpect(content().json(expected));
        }

        @Test
        @DisplayName("남의 행사는 바꿀 수 없다")
        void cannotChangeOthersEvent() throws Exception {
            var eventId = createEvent(OTHER, "남의 행사");

            assertNotChanged(OTHER, eventId, updateBody(), 404, "EVENT_NOT_FOUND");
        }

        @ParameterizedTest(name = "{0} = {1}")
        @CsvSource(delimiter = '|', value = {
                "title    | null",
                "title    | \"\"",
                "title    | \"   \"",
                "title    | \"\\t\\n\"",
                "opensAt  | null",
                "closesAt | null",
                "startsAt | null",
        })
        @DisplayName("값이 없으면 거절하고 아무것도 바꾸지 않는다")
        void rejectsInvalidValue(String field, String value) throws Exception {
            assertNotChanged(OWNER, createEvent(OWNER, "옛 제목"), updateBody(field, value), 400, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("제목은 100자까지만 바꿀 수 있다")
        void limitsTitleLength() throws Exception {
            var eventId = createEvent(OWNER, "옛 제목");

            assertNotChanged(OWNER, eventId, updateBody("title", title(101)), 400, "INVALID_REQUEST");
            update(OWNER, eventId, updateBody("title", title(100))).andExpect(status().isOk());
        }

        @Test
        @DisplayName("모집 기간이 잘못되면 거절하고 아무것도 바꾸지 않는다")
        void rejectsInvalidPeriod() throws Exception {
            assertNotChanged(OWNER, createEvent(OWNER, "옛 제목"),
                    updateBody("closesAt", quoted("2027-02-01T00:00:00+09:00")), 422, "INVALID_EVENT_PERIOD");
        }

        private void assertNotChanged(String owner, long eventId, String body, int expectedStatus, String expectedCode)
                throws Exception {
            var before = bodyOf(find(owner, eventId));

            update(OWNER, eventId, body)
                    .andExpect(status().is(expectedStatus))
                    .andExpect(jsonPath("$.code").value(expectedCode));

            assertThat(bodyOf(find(owner, eventId))).isEqualTo(before);
        }
    }

    @Test
    @DisplayName("로그인하지 않으면 어떤 행사 기능도 쓸 수 없다")
    void requiresLogin() throws Exception {
        var eventId = createEvent(OWNER, "내 행사");

        for (var request : new MockHttpServletRequestBuilder[] {
                post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(createBody()),
                get("/api/v1/events"),
                get("/api/v1/events/{id}", eventId),
                patch("/api/v1/events/{id}", eventId).contentType(MediaType.APPLICATION_JSON).content(updateBody())}) {
            mvc.perform(withCsrf(request)).andExpect(status().isUnauthorized());
        }
    }

    private ResultActions create(String loginId, String body) throws Exception {
        return send(loginId, post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions find(String loginId, long eventId) throws Exception {
        return send(loginId, get("/api/v1/events/{id}", eventId));
    }

    private ResultActions update(String loginId, long eventId, String body) throws Exception {
        return send(loginId,
                patch("/api/v1/events/{id}", eventId).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions send(String loginId, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(withCsrf(request).cookie(SESSIONS.get(loginId)));
    }

    private Cookie signUpAndLogin(String loginId) throws Exception {
        mvc.perform(withCsrf(post("/api/v1/users")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"%s\",\"password\":\"%s\",\"displayName\":\"총무\"}"
                                .formatted(loginId, PASSWORD)))
                .andExpect(status().isCreated());
        return mvc.perform(withCsrf(post("/api/v1/login").param("loginId", loginId).param("password", PASSWORD)))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("SESSION");
    }

    /** spring-security-test의 csrf()를 쓰면 함께 쓰는 서버의 토큰 저장소가 바뀌어 다른 테스트가 깨진다. */
    private static MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) {
        return request.cookie(new Cookie("XSRF-TOKEN", "test-token")).header("X-XSRF-TOKEN", "test-token");
    }

    private long createEvent(String loginId, String title) throws Exception {
        return idOf(create(loginId, createBody("title", quoted(title))));
    }

    private static long idOf(ResultActions created) throws Exception {
        created.andExpect(status().isCreated());
        return JsonPath.<Number>read(bodyOf(created), "$.eventId").longValue();
    }

    private static String bodyOf(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    /** 값은 JSON 표기 그대로 적는다. 문자열은 따옴표까지 포함한다. */
    private static String createBody(String... changes) {
        return json(changes,
                "title", quoted("모아 동아리 워크숍"),
                "capacity", "6",
                "feeKrw", "50000",
                "opensAt", quoted("2027-01-01T00:00:00+09:00"),
                "closesAt", quoted("2027-01-10T00:00:00+09:00"),
                "startsAt", quoted("2027-01-15T12:00:00+09:00"));
    }

    private static String updateBody(String... changes) {
        return json(changes,
                "title", quoted("새 제목"),
                "opensAt", quoted("2027-02-01T00:00:00+09:00"),
                "closesAt", quoted("2027-02-10T00:00:00+09:00"),
                "startsAt", quoted("2027-02-15T12:00:00+09:00"));
    }

    private static String json(String[] changes, String... defaults) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (var pairs : new String[][] {defaults, changes}) {
            for (int i = 0; i < pairs.length; i += 2) {
                fields.put(pairs[i], pairs[i + 1]);
            }
        }
        return fields.entrySet().stream()
                .map(field -> quoted(field.getKey()) + ":" + field.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    private static String quoted(String value) {
        return "\"" + value + "\"";
    }

    private static String title(int length) {
        return quoted("가".repeat(length));
    }
}

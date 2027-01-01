package com.moa.event.domain.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("행사 요청의 형식 검증")
class EventRequestValidationTest {

    private static final Instant OPENS_AT = Instant.parse("2026-12-31T15:00:00Z");
    private static final Instant CLOSES_AT = Instant.parse("2027-01-09T15:00:00Z");
    private static final Instant STARTS_AT = Instant.parse("2027-01-15T03:00:00Z");

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void openValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @ParameterizedTest(name = "정원 {0}명")
    @ValueSource(ints = {1, 10_000})
    @DisplayName("정원의 최솟값과 최댓값을 받는다")
    void acceptsCapacityAtLimits(int capacity) {
        assertThat(invalidFields(createWith("워크숍", capacity, 50_000L))).isEmpty();
    }

    @ParameterizedTest(name = "정원 {0}명")
    @NullSource
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 10_001})
    @DisplayName("정원이 없거나 범위를 벗어나면 거절한다")
    void rejectsCapacityOutOfRange(Integer capacity) {
        assertThat(invalidFields(createWith("워크숍", capacity, 50_000L))).containsExactly("capacity");
    }

    @ParameterizedTest(name = "회비 {0}원")
    @ValueSource(longs = {1, 10_000_000})
    @DisplayName("회비의 최솟값과 최댓값을 받는다")
    void acceptsFeeAtLimits(long feeKrw) {
        assertThat(invalidFields(createWith("워크숍", 6, feeKrw))).isEmpty();
    }

    @ParameterizedTest(name = "회비 {0}원")
    @NullSource
    @ValueSource(longs = {-1, 0, 10_000_001, Long.MAX_VALUE})
    @DisplayName("회비가 없거나 범위를 벗어나면 거절한다")
    void rejectsFeeOutOfRange(Long feeKrw) {
        assertThat(invalidFields(createWith("워크숍", 6, feeKrw))).containsExactly("feeKrw");
    }

    @ParameterizedTest(name = "제목 {0}자")
    @ValueSource(ints = {1, 100})
    @DisplayName("제목은 1자부터 100자까지 받는다")
    void acceptsTitleAtLimits(int length) {
        var title = "가".repeat(length);

        assertThat(invalidFields(createWith(title, 6, 50_000L))).isEmpty();
        assertThat(invalidFields(updateWith(title))).isEmpty();
    }

    @ParameterizedTest(name = "제목 \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n"})
    @DisplayName("제목이 없거나 공백뿐이면 거절한다")
    void rejectsBlankTitle(String title) {
        assertThat(invalidFields(createWith(title, 6, 50_000L))).containsExactly("title");
        assertThat(invalidFields(updateWith(title))).containsExactly("title");
    }

    @Test
    @DisplayName("제목이 101자면 거절한다")
    void rejectsTooLongTitle() {
        var title = "가".repeat(101);

        assertThat(invalidFields(createWith(title, 6, 50_000L))).containsExactly("title");
        assertThat(invalidFields(updateWith(title))).containsExactly("title");
    }

    @Test
    @DisplayName("일정이 빠지면 거절한다")
    void rejectsMissingSchedule() {
        assertThat(invalidFields(new EventCreateRequest("워크숍", 6, 50_000L, null, null, null)))
                .containsExactlyInAnyOrder("opensAt", "closesAt", "startsAt");
        assertThat(invalidFields(new EventUpdateRequest("워크숍", null, null, null)))
                .containsExactlyInAnyOrder("opensAt", "closesAt", "startsAt");
    }

    private static EventCreateRequest createWith(String title, Integer capacity, Long feeKrw) {
        return new EventCreateRequest(title, capacity, feeKrw, OPENS_AT, CLOSES_AT, STARTS_AT);
    }

    private static EventUpdateRequest updateWith(String title) {
        return new EventUpdateRequest(title, OPENS_AT, CLOSES_AT, STARTS_AT);
    }

    private static Set<String> invalidFields(Object request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}

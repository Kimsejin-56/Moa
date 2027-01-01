package com.moa.event.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;
import com.moa.global.exception.BusinessException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 모집 기간 규칙처럼 경계가 중요한 업무 규칙만 확인한다. 나머지 동작은 EventApiTest가 확인한다. */
@DisplayName("행사 일정 규칙")
class EventTest {

    private static final Instant NOW = Instant.parse("2026-12-20T00:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-21T00:00:00Z");

    private static final Instant OPENS_AT = Instant.parse("2026-12-31T15:00:00Z");
    private static final Instant CLOSES_AT = Instant.parse("2027-01-09T15:00:00Z");
    private static final Instant STARTS_AT = Instant.parse("2027-01-15T03:00:00Z");

    @Test
    @DisplayName("모집 종료가 시작보다 조금이라도 늦으면 된다")
    void acceptsShortestPeriod() {
        assertThatNoException().isThrownBy(() -> create(OPENS_AT, OPENS_AT.plus(1, ChronoUnit.MICROS), STARTS_AT));
    }

    @Test
    @DisplayName("모집 종료가 시작과 같거나 빠르면 안 된다")
    void rejectsEmptyOrReversedPeriod() {
        assertInvalidPeriod(() -> create(OPENS_AT, OPENS_AT, STARTS_AT));
        assertInvalidPeriod(() -> create(OPENS_AT, OPENS_AT.minus(1, ChronoUnit.MICROS), STARTS_AT));
    }

    @Test
    @DisplayName("DB가 구분하지 못하는 1마이크로초 미만의 차이는 같은 시각으로 본다")
    void rejectsPeriodThatDatabaseCannotDistinguish() {
        assertInvalidPeriod(() -> create(OPENS_AT, OPENS_AT.plusNanos(999), STARTS_AT));
    }

    @Test
    @DisplayName("모집이 끝나는 순간에 행사를 시작해도 된다")
    void acceptsStartAtClosingTime() {
        assertThatNoException().isThrownBy(() -> create(OPENS_AT, CLOSES_AT, CLOSES_AT));
    }

    @Test
    @DisplayName("모집이 끝나기 전에 행사를 시작하면 안 된다")
    void rejectsStartBeforeClosing() {
        assertInvalidPeriod(() -> create(OPENS_AT, CLOSES_AT, CLOSES_AT.minus(1, ChronoUnit.MICROS)));
    }

    @Test
    @DisplayName("수정할 때도 같은 규칙을 지키고, 거절되면 아무것도 바뀌지 않는다")
    void rejectedUpdateChangesNothing() {
        var event = create(OPENS_AT, CLOSES_AT, STARTS_AT);

        assertInvalidPeriod(() -> update(event, OPENS_AT, OPENS_AT, STARTS_AT));
        assertInvalidPeriod(() -> update(event, OPENS_AT, CLOSES_AT, CLOSES_AT.minus(1, ChronoUnit.MICROS)));

        assertThat(event).usingRecursiveComparison().isEqualTo(create(OPENS_AT, CLOSES_AT, STARTS_AT));
    }

    @Test
    @DisplayName("수정하면 수정 시각만 바뀌고 생성 시각은 남는다")
    void keepsCreatedTime() {
        var event = create(OPENS_AT, CLOSES_AT, STARTS_AT);

        update(event, OPENS_AT, CLOSES_AT, STARTS_AT);

        assertThat(event.getCreatedAt()).isEqualTo(NOW);
        assertThat(event.getUpdatedAt()).isEqualTo(LATER);
    }

    private static Event create(Instant opensAt, Instant closesAt, Instant startsAt) {
        return Event.create(new EventCreateRequest("워크숍", 6, 50_000L, opensAt, closesAt, startsAt), 7L, NOW);
    }

    private static void update(Event event, Instant opensAt, Instant closesAt, Instant startsAt) {
        event.update(new EventUpdateRequest("새 제목", opensAt, closesAt, startsAt), LATER);
    }

    private static void assertInvalidPeriod(ThrowingCallable action) {
        assertThatExceptionOfType(BusinessException.class).isThrownBy(action)
                .satisfies(ex -> assertThat(ex.getErrorCode()).isEqualTo(EventErrorCode.INVALID_EVENT_PERIOD));
    }
}

package com.moa.event.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;
import com.moa.global.exception.BusinessException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("행사 엔티티")
class EventTest {

    private static final Long OWNER_ID = 7L;
    private static final Instant NOW = Instant.parse("2026-12-20T00:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-21T00:00:00Z");

    private static final Instant OPENS_AT = Instant.parse("2026-12-31T15:00:00Z");
    private static final Instant CLOSES_AT = Instant.parse("2027-01-09T15:00:00Z");
    private static final Instant STARTS_AT = Instant.parse("2027-01-15T03:00:00Z");

    @Nested
    @DisplayName("생성")
    class Create {

        @Test
        @DisplayName("요청값, 소유자, 생성 시각을 그대로 가진다")
        void keepsRequestedValues() {
            var event = create(OPENS_AT, CLOSES_AT, STARTS_AT);

            assertThat(event.getOwnerId()).isEqualTo(OWNER_ID);
            assertThat(event.getTitle()).isEqualTo("모아 동아리 워크숍");
            assertThat(event.getCapacity()).isEqualTo(6);
            assertThat(event.getFeeKrw()).isEqualTo(50_000L);
            assertThat(event.getOpensAt()).isEqualTo(OPENS_AT);
            assertThat(event.getClosesAt()).isEqualTo(CLOSES_AT);
            assertThat(event.getStartsAt()).isEqualTo(STARTS_AT);
            assertThat(event.getCreatedAt()).isEqualTo(NOW);
            assertThat(event.getUpdatedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("모집 종료가 시작보다 1마이크로초라도 늦으면 만든다")
        void acceptsShortestPeriod() {
            var closesAt = OPENS_AT.plus(1, ChronoUnit.MICROS);

            assertThat(create(OPENS_AT, closesAt, STARTS_AT).getClosesAt()).isEqualTo(closesAt);
        }

        @Test
        @DisplayName("모집 종료가 시작과 같으면 거절한다")
        void rejectsEmptyPeriod() {
            assertInvalidPeriod(() -> create(OPENS_AT, OPENS_AT, STARTS_AT));
        }

        @Test
        @DisplayName("모집 종료가 시작보다 빠르면 거절한다")
        void rejectsReversedPeriod() {
            assertInvalidPeriod(() -> create(OPENS_AT, OPENS_AT.minus(1, ChronoUnit.MICROS), STARTS_AT));
        }

        @Test
        @DisplayName("DB가 구분하지 못하는 1마이크로초 미만의 차이는 같은 시각으로 보고 거절한다")
        void rejectsPeriodThatDatabaseCannotDistinguish() {
            assertInvalidPeriod(() -> create(OPENS_AT, OPENS_AT.plusNanos(999), STARTS_AT));
        }

        @Test
        @DisplayName("행사 일시가 모집 종료와 같으면 만든다")
        void acceptsStartAtClosingTime() {
            assertThat(create(OPENS_AT, CLOSES_AT, CLOSES_AT).getStartsAt()).isEqualTo(CLOSES_AT);
        }

        @Test
        @DisplayName("행사 일시가 모집 종료보다 빠르면 거절한다")
        void rejectsStartBeforeClosing() {
            assertInvalidPeriod(() -> create(OPENS_AT, CLOSES_AT, CLOSES_AT.minus(1, ChronoUnit.MICROS)));
        }
    }

    @Nested
    @DisplayName("수정")
    class Update {

        private static final Instant NEW_OPENS_AT = Instant.parse("2027-02-01T00:00:00Z");
        private static final Instant NEW_CLOSES_AT = Instant.parse("2027-02-10T00:00:00Z");
        private static final Instant NEW_STARTS_AT = Instant.parse("2027-02-15T00:00:00Z");

        @Test
        @DisplayName("제목, 일정, 수정 시각만 바뀌고 정원, 회비, 소유자, 생성 시각은 그대로다")
        void changesOnlyTitleAndSchedule() {
            var event = create(OPENS_AT, CLOSES_AT, STARTS_AT);

            event.update(new EventUpdateRequest("새 제목", NEW_OPENS_AT, NEW_CLOSES_AT, NEW_STARTS_AT), LATER);

            assertThat(event.getTitle()).isEqualTo("새 제목");
            assertThat(event.getOpensAt()).isEqualTo(NEW_OPENS_AT);
            assertThat(event.getClosesAt()).isEqualTo(NEW_CLOSES_AT);
            assertThat(event.getStartsAt()).isEqualTo(NEW_STARTS_AT);
            assertThat(event.getUpdatedAt()).isEqualTo(LATER);

            assertThat(event.getCapacity()).isEqualTo(6);
            assertThat(event.getFeeKrw()).isEqualTo(50_000L);
            assertThat(event.getOwnerId()).isEqualTo(OWNER_ID);
            assertThat(event.getCreatedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("모집 종료가 시작과 같으면 거절하고 아무것도 바꾸지 않는다")
        void rejectsEmptyPeriodWithoutChange() {
            assertRejectedWithoutChange(new EventUpdateRequest("새 제목", NEW_OPENS_AT, NEW_OPENS_AT, NEW_STARTS_AT));
        }

        @Test
        @DisplayName("행사 일시가 모집 종료보다 빠르면 거절하고 아무것도 바꾸지 않는다")
        void rejectsStartBeforeClosingWithoutChange() {
            assertRejectedWithoutChange(new EventUpdateRequest(
                    "새 제목", NEW_OPENS_AT, NEW_CLOSES_AT, NEW_CLOSES_AT.minus(1, ChronoUnit.MICROS)));
        }

        private void assertRejectedWithoutChange(EventUpdateRequest request) {
            var event = create(OPENS_AT, CLOSES_AT, STARTS_AT);

            assertInvalidPeriod(() -> event.update(request, LATER));

            assertThat(event).usingRecursiveComparison().isEqualTo(create(OPENS_AT, CLOSES_AT, STARTS_AT));
        }
    }

    private static Event create(Instant opensAt, Instant closesAt, Instant startsAt) {
        var request = new EventCreateRequest("모아 동아리 워크숍", 6, 50_000L, opensAt, closesAt, startsAt);
        return Event.create(request, OWNER_ID, NOW);
    }

    private static void assertInvalidPeriod(ThrowingCallable action) {
        assertThatExceptionOfType(BusinessException.class).isThrownBy(action)
                .satisfies(ex -> assertThat(ex.getErrorCode()).isEqualTo(EventErrorCode.INVALID_EVENT_PERIOD));
    }
}

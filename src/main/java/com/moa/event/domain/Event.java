package com.moa.event.domain;

import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;
import com.moa.global.exception.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 행사를 만든 총무의 사용자 ID. 이 사람만 조회하고 수정할 수 있다. */
    @Column(nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, length = 100)
    private String title;

    /** 최대 참가 인원 */
    @Column(nullable = false)
    private int capacity;

    /** 1인당 회비 (원) */
    @Column(nullable = false)
    private long feeKrw;

    /** 모집 시작 시각 */
    @Column(nullable = false)
    private Instant opensAt;

    /** 모집 종료 시각. 이 시각부터는 신청할 수 없다. */
    @Column(nullable = false)
    private Instant closesAt;

    /** 행사가 열리는 시각. 모집 시작이 아니다. */
    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public static Event create(EventCreateRequest request, Long ownerId, Instant now) {
        var event = new Event();
        event.changeSchedule(request.opensAt(), request.closesAt(), request.startsAt());
        event.ownerId = ownerId;
        event.title = request.title();
        event.capacity = request.capacity();
        event.feeKrw = request.feeKrw();
        event.createdAt = now;
        event.updatedAt = now;
        return event;
    }

    /** 정원과 회비는 이미 낸 사람의 납부 상태를 바꾸므로 여기서 다루지 않는다. */
    public void update(EventUpdateRequest request, Instant now) {
        // 일정이 잘못되면 다른 값도 바뀌지 않도록 먼저 검사한다.
        changeSchedule(request.opensAt(), request.closesAt(), request.startsAt());
        this.title = request.title();
        this.updatedAt = now;
    }

    private void changeSchedule(Instant opensAt, Instant closesAt, Instant startsAt) {
        // DB가 저장하는 단위로 맞춘 뒤 비교해야 저장된 값도 규칙을 지킨다.
        var opens = opensAt.truncatedTo(ChronoUnit.MICROS);
        var closes = closesAt.truncatedTo(ChronoUnit.MICROS);
        var starts = startsAt.truncatedTo(ChronoUnit.MICROS);

        if (!closes.isAfter(opens) || starts.isBefore(closes)) {
            throw new BusinessException(EventErrorCode.INVALID_EVENT_PERIOD);
        }

        this.opensAt = opens;
        this.closesAt = closes;
        this.startsAt = starts;
    }
}

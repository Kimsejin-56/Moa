package com.moa.event.application.response;

import com.moa.event.domain.Event;
import java.time.Instant;

public record EventResponse(
        Long eventId,
        String title,
        int capacity,
        long feeKrw,
        Instant opensAt,
        Instant closesAt,
        Instant startsAt) {

    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getCapacity(),
                event.getFeeKrw(),
                event.getOpensAt(),
                event.getClosesAt(),
                event.getStartsAt());
    }
}

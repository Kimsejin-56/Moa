package com.moa.event.application.service;

import com.moa.event.application.port.in.ManageEvent;
import com.moa.event.application.port.out.EventRepository;
import com.moa.event.application.response.EventResponse;
import com.moa.event.domain.Event;
import com.moa.event.domain.EventErrorCode;
import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;
import com.moa.global.exception.BusinessException;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class EventModifyService implements ManageEvent {

    private final EventRepository eventRepository;
    private final Clock clock;

    @Override
    public EventResponse create(EventCreateRequest request, Long ownerId) {
        var event = eventRepository.save(Event.create(request, ownerId, clock.instant()));
        return EventResponse.from(event);
    }

    @Override
    public EventResponse update(Long eventId, EventUpdateRequest request, Long ownerId) {
        var event = eventRepository.findByIdAndOwnerId(eventId, ownerId)
                .orElseThrow(() -> new BusinessException(EventErrorCode.EVENT_NOT_FOUND));
        event.update(request, clock.instant());
        return EventResponse.from(event);
    }
}

package com.moa.event.application.service;

import com.moa.event.application.port.in.FindEvent;
import com.moa.event.application.port.out.EventRepository;
import com.moa.event.application.response.EventListResponse;
import com.moa.event.application.response.EventResponse;
import com.moa.event.domain.EventErrorCode;
import com.moa.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
class EventQueryService implements FindEvent {

    private final EventRepository eventRepository;

    @Override
    public EventResponse find(Long eventId, Long ownerId) {
        return eventRepository.findByIdAndOwnerId(eventId, ownerId)
                .map(EventResponse::from)
                .orElseThrow(() -> new BusinessException(EventErrorCode.EVENT_NOT_FOUND));
    }

    @Override
    public EventListResponse findAll(Long ownerId, int page, int size) {
        return EventListResponse.from(
                eventRepository.findByOwnerIdOrderByIdDesc(ownerId, PageRequest.of(page, size)));
    }
}

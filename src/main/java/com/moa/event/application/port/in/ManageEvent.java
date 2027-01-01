package com.moa.event.application.port.in;

import com.moa.event.application.response.EventResponse;
import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;

public interface ManageEvent {

    EventResponse create(EventCreateRequest request, Long ownerId);

    /** 소유자가 아니면 없는 행사와 똑같이 EVENT_NOT_FOUND로 거절한다. */
    EventResponse update(Long eventId, EventUpdateRequest request, Long ownerId);
}

package com.moa.event.application.port.in;

import com.moa.event.application.response.EventResponse;
import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;

public interface ManageEvent {

    EventResponse create(EventCreateRequest request, Long ownerId);

    EventResponse update(Long eventId, EventUpdateRequest request, Long ownerId);
}

package com.moa.event.application.port.in;

import com.moa.event.application.response.EventListResponse;
import com.moa.event.application.response.EventResponse;

public interface FindEvent {

    /** 남의 행사는 존재 여부도 알 수 없게 없는 행사와 똑같이 거절한다. */
    EventResponse find(Long eventId, Long ownerId);

    EventListResponse findAll(Long ownerId, int page, int size);
}

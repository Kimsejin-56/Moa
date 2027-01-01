package com.moa.event.application.port.in;

import com.moa.event.application.response.EventListResponse;
import com.moa.event.application.response.EventResponse;

public interface FindEvent {

    /** 소유자가 아니면 없는 행사와 똑같이 EVENT_NOT_FOUND로 거절한다. */
    EventResponse find(Long eventId, Long ownerId);

    /** 소유한 행사를 최신순으로 돌려준다. */
    EventListResponse findAll(Long ownerId, int page, int size);
}

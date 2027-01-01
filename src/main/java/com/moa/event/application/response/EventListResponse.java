package com.moa.event.application.response;

import com.moa.event.domain.Event;
import java.util.List;
import org.springframework.data.domain.Slice;

public record EventListResponse(List<EventResponse> events, boolean hasNext) {

    public static EventListResponse from(Slice<Event> events) {
        return new EventListResponse(events.stream().map(EventResponse::from).toList(), events.hasNext());
    }
}

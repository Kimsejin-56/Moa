package com.moa.event.application.port.out;

import com.moa.event.domain.Event;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

public interface EventRepository {

    Event save(Event event);

    Optional<Event> findByIdAndOwnerId(Long id, Long ownerId);

    Slice<Event> findByOwnerIdOrderByIdDesc(Long ownerId, Pageable pageable);
}

package com.moa.event.adapter.out.persistence;

import com.moa.event.application.port.out.EventRepository;
import com.moa.event.domain.Event;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class EventPersistenceAdapter implements EventRepository {

    private final EventJpaRepository eventJpaRepository;

    @Override
    public Event save(Event event) {
        return eventJpaRepository.save(event);
    }

    @Override
    public Optional<Event> findByIdAndOwnerId(Long id, Long ownerId) {
        return eventJpaRepository.findByIdAndOwnerId(id, ownerId);
    }

    @Override
    public Slice<Event> findByOwnerIdOrderByIdDesc(Long ownerId, Pageable pageable) {
        return eventJpaRepository.findByOwnerIdOrderByIdDesc(ownerId, pageable);
    }
}

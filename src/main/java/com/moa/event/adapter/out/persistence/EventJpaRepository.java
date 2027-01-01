package com.moa.event.adapter.out.persistence;

import com.moa.event.domain.Event;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

interface EventJpaRepository extends JpaRepository<Event, Long> {

    Optional<Event> findByIdAndOwnerId(Long id, Long ownerId);

    Slice<Event> findByOwnerIdOrderByIdDesc(Long ownerId, Pageable pageable);
}

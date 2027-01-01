package com.moa.event.adapter.in.web;

import com.moa.event.application.port.in.FindEvent;
import com.moa.event.application.port.in.ManageEvent;
import com.moa.event.application.response.EventListResponse;
import com.moa.event.application.response.EventResponse;
import com.moa.event.domain.request.EventCreateRequest;
import com.moa.event.domain.request.EventUpdateRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
class EventController {

    private final ManageEvent manageEvent;
    private final FindEvent findEvent;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EventResponse create(
            @RequestBody @Valid EventCreateRequest request,
            @AuthenticationPrincipal(expression = "id") Long userId) {
        return manageEvent.create(request, userId);
    }

    @GetMapping
    EventListResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal(expression = "id") Long userId) {
        return findEvent.findAll(userId, page, size);
    }

    @GetMapping("/{eventId}")
    EventResponse find(
            @PathVariable Long eventId,
            @AuthenticationPrincipal(expression = "id") Long userId) {
        return findEvent.find(eventId, userId);
    }

    @PatchMapping("/{eventId}")
    EventResponse update(
            @PathVariable Long eventId,
            @RequestBody @Valid EventUpdateRequest request,
            @AuthenticationPrincipal(expression = "id") Long userId) {
        return manageEvent.update(eventId, request, userId);
    }
}

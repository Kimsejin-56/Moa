package com.moa.event.domain.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record EventUpdateRequest(
        @NotBlank @Size(max = 100) String title,
        @NotNull Instant opensAt,
        @NotNull Instant closesAt,
        @NotNull Instant startsAt) {
}

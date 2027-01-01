package com.moa.event.domain.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record EventCreateRequest(
        @NotBlank @Size(max = 100) String title,
        @NotNull @Min(1) @Max(10_000) Integer capacity,
        @NotNull @Min(1) @Max(10_000_000) Long feeKrw,
        @NotNull Instant opensAt,
        @NotNull Instant closesAt,
        @NotNull Instant startsAt) {
}

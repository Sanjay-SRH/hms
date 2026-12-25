package com.hms.backend.encounter;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeStatusRequest(
        @NotNull EncounterStatus status,
        @Size(max = 500) String reason) {
}

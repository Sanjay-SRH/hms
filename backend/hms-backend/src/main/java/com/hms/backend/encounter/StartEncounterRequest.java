package com.hms.backend.encounter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartEncounterRequest(
        @NotNull EncounterClass encounterClass,
        @NotBlank @Size(max = 100) String department,
        @NotNull PayerType payerType) {
}

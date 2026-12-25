package com.hms.backend.encounter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdmitRequest(
        @NotBlank @Size(max = 100) String department,
        PayerType payerType,
        @Size(max = 500) String reason) {
}

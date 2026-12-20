package com.hms.backend.patient;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientSearchRequest(
        @Size(max = 20) String mrn,
        @Size(max = 100) String q,
        @Size(max = 25) String phone,
        LocalDate dateOfBirth) {
}

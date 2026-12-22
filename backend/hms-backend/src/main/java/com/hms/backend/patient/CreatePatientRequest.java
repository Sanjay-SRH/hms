package com.hms.backend.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreatePatientRequest(
        @NotBlank @Size(max = 100) String givenName,
        @Size(max = 100) String familyName,
        LocalDate dateOfBirth,
        @Min(0) @Max(130) Integer ageYears,
        @NotNull Gender gender,
        @Pattern(regexp = "^(A|B|AB|O)[+-]$") String bloodGroup,
        @Size(max = 25) String phone,
        Boolean phoneDeclined,
        @Email @Size(max = 255) String email,
        @Size(max = 255) String addressLine,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Pattern(regexp = "^[0-9]{6}$") String pinCode,
        // Registrar confirms a 50-70 match is a different person
        Boolean confirmedNotDuplicate,
        // Needed to register despite a strong (80+) match; goes to MRD review
        @Size(max = 500) String duplicateOverrideReason) {
}

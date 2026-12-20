package com.hms.backend.patient;

import java.time.LocalDate;
import java.util.UUID;

/** The short form shown in search results. */
public record PatientSummary(
        UUID id,
        String mrn,
        String fullName,
        LocalDate dateOfBirth,
        boolean dobEstimated,
        Gender gender,
        String primaryPhone,
        String city,
        String pinCode) {

    public static PatientSummary from(Patient p) {
        return new PatientSummary(
                p.getId(),
                p.getMrn(),
                p.getFullNameRaw(),
                p.getDateOfBirth(),
                p.isDobEstimated(),
                p.getGender(),
                p.getPrimaryPhone(),
                p.getCity(),
                p.getPinCode());
    }
}

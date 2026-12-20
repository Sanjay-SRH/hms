package com.hms.backend.patient;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** The full patient record. */
public record PatientResponse(
        UUID id,
        String mrn,
        String givenName,
        String familyName,
        String fullName,
        LocalDate dateOfBirth,
        boolean dobEstimated,
        Gender gender,
        String bloodGroup,
        String primaryPhone,
        boolean phoneDeclined,
        String email,
        String addressLine,
        String city,
        String state,
        String pinCode,
        IdentityStatus identityStatus,
        Instant registrationDatetime,
        boolean active,
        Long version) {

    public static PatientResponse from(Patient p) {
        return new PatientResponse(
                p.getId(),
                p.getMrn(),
                p.getGivenName(),
                p.getFamilyName(),
                p.getFullNameRaw(),
                p.getDateOfBirth(),
                p.isDobEstimated(),
                p.getGender(),
                p.getBloodGroup(),
                p.getPrimaryPhone(),
                p.isPhoneDeclined(),
                p.getEmail(),
                p.getAddressLine(),
                p.getCity(),
                p.getState(),
                p.getPinCode(),
                p.getIdentityStatus(),
                p.getRegistrationDatetime(),
                p.isActive(),
                p.getVersion());
    }
}

package com.hms.backend.encounter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EncounterResponse(
        UUID id,
        UUID patientId,
        String visitNumber,
        EncounterClass encounterClass,
        EncounterStatus status,
        String department,
        PayerType payerType,
        Instant startDatetime,
        Instant endDatetime,
        UUID parentEncounterId,
        // The status buttons the screen may show; the server still checks every move
        List<EncounterStatus> nextStatuses,
        boolean canAdmit) {

    public static EncounterResponse from(Encounter e) {
        boolean canAdmit = e.getStatus() == EncounterStatus.IN_PROGRESS
                && (e.getEncounterClass() == EncounterClass.OP || e.getEncounterClass() == EncounterClass.ER);
        return new EncounterResponse(
                e.getId(), e.getPatientId(), e.getVisitNumber(), e.getEncounterClass(), e.getStatus(),
                e.getDepartment(), e.getPayerType(), e.getStartDatetime(), e.getEndDatetime(),
                e.getParentEncounterId(), List.copyOf(e.getStatus().nextByHand()), canAdmit);
    }
}

package com.hms.backend.encounter;

import java.time.Instant;

public record StatusHistoryResponse(
        EncounterStatus fromStatus,
        EncounterStatus toStatus,
        String changedBy,
        Instant changedAt,
        String reason) {
}

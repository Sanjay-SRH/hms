package com.hms.backend.patient;

import java.util.List;

/** One existing patient that looks like the person being registered. */
public record DuplicateMatch (int score, List<String> reasons, PatientSummary patient) {
}

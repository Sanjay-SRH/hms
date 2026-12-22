package com.hms.backend.patient;

import java.util.List;

/** Body of the 409 reply when registration is stopped because of possible duplicates. */
public record DuplicateResponse(String code, String message, List<DuplicateMatch> matches) {
}

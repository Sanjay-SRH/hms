package com.hms.backend.patient;

import java.util.List;

public class DuplicatePatientException extends RuntimeException {

    private final boolean block;
    private final List<DuplicateMatch> matches;

    public DuplicatePatientException(boolean block, String message, List<DuplicateMatch> matches) {
        super(message);
        this.block = block;
        this.matches = matches;
    }

    public DuplicateResponse toResponse() {
        return new DuplicateResponse(block ? "DUPLICATE_BLOCK" : "DUPLICATE_WARN", getMessage(), matches);
    }
}

package com.hms.backend.patient;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice(assignableTypes = PatientController.class)
public class PatientExceptionHandler {

    @ExceptionHandler(DuplicatePatientException.class)
    public ResponseEntity<DuplicateResponse> duplicate(DuplicatePatientException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.toResponse());
    }

    // Lets the screen show our own messages, e.g. "Invalid ID: the MRN check digit does not match"
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
        String reason = e.getReason() == null ? "Request failde" : e.getReason();
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", reason));
    }
}

package com.hms.backend.patient;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PatientController.class)
public class PatientExceptionHandler {

    @ExceptionHandler(DuplicatePatientException.class)
    public ResponseEntity<DuplicateResponse> duplicate(DuplicatePatientException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.toResponse());
    }
}

package com.hms.backend.patient;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    // POST, not GET: names and phone numbers must never appear in a URL (spec rule A-1)
    @PostMapping("/search")
    @PreAuthorize("hasAuthority('PATIENT_SEARCH')")
    public List<PatientSummary> search(@Valid @RequestBody PatientSearchRequest request) {
        return patientService.search(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PATIENT_CREATE')")
    public PatientResponse create(@Valid @RequestBody CreatePatientRequest request,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                  Authentication authentication) {
        return patientService.create(request, authentication.getName(), idempotencyKey);
    }

    // Every GET here is written to the audit log by AuditFilter (spec rule A-2)
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PATIENT_READ')")
    public PatientResponse get(@PathVariable UUID id) {
        return patientService.get(id);
    }
}

package com.hms.backend.encounter;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class EncounterController {

    private final EncounterService service;

    public EncounterController(EncounterService service) {
        this.service = service;
    }

    @PostMapping("/patients/{patientId}/encounters")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ENCOUNTER_CREATE')")
    public EncounterResponse start(@PathVariable UUID patientId,
                                   @Valid @RequestBody StartEncounterRequest request,
                                   Authentication authentication) {
        return service.start(patientId, request, authentication.getName());
    }

    @GetMapping("/patients/{patientId}/encounters")
    @PreAuthorize("hasAuthority('ENCOUNTER_READ')")
    public List<EncounterResponse> list(@PathVariable UUID patientId) {
        return service.listForPatient(patientId);
    }

    @GetMapping("/encounters/{id}/history")
    @PreAuthorize("hasAuthority('ENCOUNTER_READ')")
    public List<StatusHistoryResponse> history(@PathVariable UUID id) {
        return service.historyOf(id);
    }

    @PostMapping("/encounters/{id}/status")
    @PreAuthorize("hasAuthority('ENCOUNTER_UPDATE')")
    public EncounterResponse changeStatus(@PathVariable UUID id,
                                          @Valid @RequestBody ChangeStatusRequest request,
                                          Authentication authentication) {
        boolean mayManageInpatient = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ENCOUNTER_ADMIT"));
        return service.changeStatus(id, request, authentication.getName(), mayManageInpatient);
    }

    @PostMapping("/encounters/{id}/admit")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ENCOUNTER_ADMIT')")
    public EncounterResponse admit(@PathVariable UUID id,
                                   @Valid @RequestBody AdmitRequest request,
                                   Authentication authentication) {
        return service.admit(id, request, authentication.getName());
    }
}

package com.hms.backend.encounter;

import com.hms.backend.patient.Patient;
import com.hms.backend.patient.PatientRepository;
import com.hms.backend.user.AppUser;
import com.hms.backend.user.AppUserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class EncounterService {

    private static final Set<EncounterStatus> OPEN = EnumSet.of(
            EncounterStatus.ARRIVED, EncounterStatus.IN_PROGRESS,
            EncounterStatus.ADMITTED, EncounterStatus.DISCHARGE_INITIATED);

    private static final Set<EncounterStatus> OPEN_IP = EnumSet.of(
            EncounterStatus.ADMITTED, EncounterStatus.DISCHARGE_INITIATED);

    private final EncounterRepository encounters;
    private final EncounterStatusHistoryRepository history;
    private final PatientRepository patients;
    private final AppUserRepository users;
    private final VisitNumberService visitNumbers;

    public EncounterService(EncounterRepository encounters,
                            EncounterStatusHistoryRepository history,
                            PatientRepository patients,
                            AppUserRepository users,
                            VisitNumberService visitNumbers) {
        this.encounters = encounters;
        this.history = history;
        this.patients = patients;
        this.users = users;
        this.visitNumbers = visitNumbers;
    }

    /** Starts an OP or ER visit. Inpatient stays are only created by admit(). */
    @Transactional
    public EncounterResponse start(UUID patientId, StartEncounterRequest request, String username) {
        if (request.encounterClass() != EncounterClass.OP && request.encounterClass() != EncounterClass.ER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only OP and ER visits can be started here. An inpatient stay starts with Admit.");
        }
        Patient patient = patients.findById(patientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
        if (!patient.isActive() || patient.getMergedIntoPatientId() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This record is no longer active. Search for the patient again.");
        }

        String department = request.department().trim();
        // Open visits in different departments are fine; two in the same department is a mistake
        if (encounters.existsByPatientIdAndDepartmentAndEncounterClassInAndStatusIn(
                patientId, department, List.of(EncounterClass.OP, EncounterClass.ER), OPEN)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This patient already has an open visit in " + department + ".");
        }

        UUID userId = userId(username);
        Encounter e = new Encounter();
        e.setPatientId(patientId);
        e.setVisitNumber(visitNumbers.next());
        e.setEncounterClass(request.encounterClass());
        e.setStatus(EncounterStatus.ARRIVED);
        e.setDepartment(department);
        e.setPayerType(request.payerType());
        e.setCreatedBy(userId);
        e = encounters.save(e);
        record(e.getId(), null, EncounterStatus.ARRIVED, userId, null);
        return EncounterResponse.from(e);
    }

    @Transactional(readOnly = true)
    public List<EncounterResponse> listForPatient(UUID patientId) {
        if (!patients.existsById(patientId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found");
        }
        return encounters.findByPatientIdOrderByStartDatetimeDesc(patientId).stream()
                .map(EncounterResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> historyOf(UUID encounterId) {
        if (!encounters.existsById(encounterId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found");
        }
        return history.findByEncounterIdOrderByChangedAtAsc(encounterId).stream()
                .map(h -> new StatusHistoryResponse(
                        h.getFromStatus(), h.getToStatus(), nameOf(h.getChangedBy()),
                        h.getChangedAt(), h.getReason()))
                .toList();
    }

    /** Moves a visit to a new status. The state machine is checked here, not just in the screen. */
    @Transactional
    public EncounterResponse changeStatus(UUID encounterId, ChangeStatusRequest request,
                                          String username, boolean mayManageInpatient) {
        Encounter e = find(encounterId);
        EncounterStatus target = request.status();

        if (target == EncounterStatus.ADMITTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use Admit to start an inpatient stay. It creates a new inpatient visit.");
        }
        if (target == EncounterStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A visit is closed after its final bill is settled (billing stage).");
        }
        if (!e.getStatus().next().contains(target)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A visit cannot move from " + e.getStatus() + " to " + target + ".");
        }
        if (e.getEncounterClass() == EncounterClass.IP && !mayManageInpatient) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only a doctor can change the status of an inpatient stay.");
        }
        String reason = blankToNull(request.reason());
        if (target.needsReason() && reason == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give a reason for " + target + ".");
        }

        EncounterStatus from = e.getStatus();
        e.setStatus(target);
        if (target.endsVisit()) {
            e.setEndDatetime(Instant.now());
        }
        record(e.getId(), from, target, userId(username), reason);
        return EncounterResponse.from(e);
    }

    /**
     * OP/ER to IP is not a status flip: it creates a new inpatient visit whose parent is the
     * OP/ER visit (rule FR-EN-1). The bed is assigned later by the bed module (FR-EN-3).
     */
    @Transactional
    public EncounterResponse admit(UUID parentId, AdmitRequest request, String username) {
        Encounter parent = find(parentId);
        boolean fromOpOrEr = parent.getEncounterClass() == EncounterClass.OP
                || parent.getEncounterClass() == EncounterClass.ER;
        if (!fromOpOrEr || parent.getStatus() != EncounterStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only an OP or ER visit that is in progress can be admitted.");
        }
        if (encounters.existsByPatientIdAndEncounterClassAndStatusIn(
                parent.getPatientId(), EncounterClass.IP, OPEN_IP)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This patient already has an open inpatient stay.");
        }

        UUID userId = userId(username);
        Encounter ip = new Encounter();
        ip.setPatientId(parent.getPatientId());
        ip.setVisitNumber(visitNumbers.next());
        ip.setEncounterClass(EncounterClass.IP);
        ip.setStatus(EncounterStatus.ADMITTED);
        ip.setDepartment(request.department().trim());
        ip.setPayerType(request.payerType() != null ? request.payerType() : parent.getPayerType());
        ip.setParentEncounterId(parent.getId());
        ip.setCreatedBy(userId);
        try {
            ip = encounters.saveAndFlush(ip);
        } catch (DataIntegrityViolationException ex) {
            // Two admissions at the same moment: the database allows only one open stay
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This patient already has an open inpatient stay.");
        }
        record(ip.getId(), null, EncounterStatus.ADMITTED, userId, blankToNull(request.reason()));

        parent.setStatus(EncounterStatus.COMPLETED);
        parent.setEndDatetime(Instant.now());
        record(parent.getId(), EncounterStatus.IN_PROGRESS, EncounterStatus.COMPLETED, userId,
                "Admitted as " + ip.getVisitNumber());
        return EncounterResponse.from(ip);
    }

    private Encounter find(UUID id) {
        return encounters.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found"));
    }

    private void record(UUID encounterId, EncounterStatus from, EncounterStatus to,
                        UUID userId, String reason) {
        EncounterStatusHistory h = new EncounterStatusHistory();
        h.setEncounterId(encounterId);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(userId);
        h.setReason(reason);
        history.save(h);
    }

    private UUID userId(String username) {
        return users.findByUsernameIgnoreCase(username).map(AppUser::getId).orElse(null);
    }

    private String nameOf(UUID userId) {
        if (userId == null) {
            return null;
        }
        return users.findById(userId).map(AppUser::getUsername).orElse(null);
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}

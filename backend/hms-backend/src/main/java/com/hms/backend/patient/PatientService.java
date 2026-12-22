package com.hms.backend.patient;

import com.hms.backend.user.AppUserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class PatientService {

    private static final int MAX_RESULTS = 50;

    private final PatientRepository patients;
    private final AppUserRepository users;
    private final MrnService mrnService;
    private final EntityManager entityManager;

    public PatientService(PatientRepository patients,
                          AppUserRepository users,
                          MrnService mrnService,
                          EntityManager entityManager) {
        this.patients = patients;
        this.users = users;
        this.mrnService = mrnService;
        this.entityManager = entityManager;
    }

    @Transactional
    public PatientResponse create(CreatePatientRequest request, String registeredByUsername,
                                  String idempotencyKey) {
        String key = blankToNull(idempotencyKey);
        if (key != null) {
            if (key.length() > 100) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Idempotency-Key is too long (maximum 100 characters)");
            }
            // A retry of a request that already succeeded returns the same patient
            // (checked first, otherwise the retry would be flagged as a duplicate of itself)
            Optional<PatientResponse> earlier = findByIdempotencyKey(key, registeredByUsername);
            if (earlier.isPresent()) {
                return earlier.get();
            }
        }

        String phone = normalizePhone(request.phone());

        LocalDate dob = request.dateOfBirth();
        boolean dobEstimated = false;
        if (dob == null && request.ageYears() != null) {
            // Only an age was given: store an estimated date of birth and flag it
            dob = LocalDate.now().minusYears(request.ageYears());
            dobEstimated = true;
        }
        if (dob != null && dob.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Date of birth cannot be in the future");
        }

        String given = request.givenName().trim();
        String family = blankToNull(request.familyName());
        String fullName = family == null ? given : given + " " + family;
        String phonetic = NamePhonetics.key(fullName);

        // Duplicate check happens before the MRN is issued, so a stopped
        // registration does not use up a number
        DuplicateScorer.Person incoming = new DuplicateScorer.Person(
                fullName, phonetic, dob, phone, request.gender(), blankToNull(request.pinCode()));
        List<DuplicateMatch> matches = findDuplicates(incoming);
        int top = matches.isEmpty() ? 0 : matches.get(0).score();
        String overrideReason = blankToNull(request.duplicateOverrideReason());

        if (top >= DuplicateScorer.BLOCK_AT) {
            if (overrideReason == null || overrideReason.length() < 10) {
                throw new DuplicatePatientException(true,
                        "This looks like a patient who is already registered. Open the existing record, "
                                + "or give a reason (at least 10 characters) to register anyway.", matches);
            }
        } else if (top >= DuplicateScorer.WARN_AT) {
            if (!Boolean.TRUE.equals(request.confirmedNotDuplicate())) {
                throw new DuplicatePatientException(false,
                        "A similar patient already exists. Check the matches and confirm this is a "
                                + "different person to continue.", matches);
            }
        }

        Patient patient = new Patient();
        patient.setMrn(mrnService.next());
        patient.setGivenName(given);
        patient.setFamilyName(family);
        patient.setFullNameRaw(fullName);
        patient.setNamePhonetic(phonetic);
        patient.setDateOfBirth(dob);
        patient.setDobEstimated(dobEstimated);
        patient.setGender(request.gender());
        patient.setBloodGroup(blankToNull(request.bloodGroup()));
        patient.setPrimaryPhone(phone);
        patient.setPhoneDeclined(phone == null && Boolean.TRUE.equals(request.phoneDeclined()));
        patient.setEmail(blankToNull(request.email()));
        patient.setAddressLine(blankToNull(request.addressLine()));
        patient.setCity(blankToNull(request.city()));
        patient.setState(blankToNull(request.state()));
        patient.setPinCode(blankToNull(request.pinCode()));
        users.findByUsernameIgnoreCase(registeredByUsername)
                .ifPresent(u -> patient.setRegisteredBy(u.getId()));

        Patient saved = patients.save(patient);

        if (top >= DuplicateScorer.BLOCK_AT) {
            // Registered over a strong match: queue it for the MRD team to review
            DuplicateMatch best = matches.get(0);
            entityManager.createNativeQuery(
                            "INSERT INTO patient_duplicate_review "
                                    + "(patient_id, matched_patient_id, score, reasons, override_reason, created_by) "
                                    + "VALUES (:pid, :mid, :score, :reasons, :why, CAST(:by AS uuid))")
                    .setParameter("pid", saved.getId())
                    .setParameter("mid", best.patient().id())
                    .setParameter("score", best.score())
                    .setParameter("reasons", String.join(", ", best.reasons()))
                    .setParameter("why", overrideReason)
                    .setParameter("by", saved.getRegisteredBy())
                    .executeUpdate();
        }
        if (key != null) {
            entityManager.createNativeQuery(
                            "INSERT INTO idempotency_key (idem_key, username, patient_id) "
                                    + "VALUES (:k, :u, :pid)")
                    .setParameter("k", key)
                    .setParameter("u", registeredByUsername)
                    .setParameter("pid", saved.getId())
                    .executeUpdate();
        }
        return PatientResponse.from(saved);
    }

    private Optional<PatientResponse> findByIdempotencyKey(String key, String username) {
        List<?> rows = entityManager.createNativeQuery(
                        "SELECT patient_id FROM idempotency_key WHERE idem_key = :k AND username = :u")
                .setParameter("k", key)
                .setParameter("u", username)
                .getResultList();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return patients.findById(UUID.fromString(rows.get(0).toString()))
                .map(PatientResponse::from);
    }

    /** Existing patients that share a phone, birth date or name sound with the incoming one. */
    private List<DuplicateMatch> findDuplicates(DuplicateScorer.Person incoming) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Patient> query = cb.createQuery(Patient.class);
        Root<Patient> p = query.from(Patient.class);

        List<Predicate> any = new ArrayList<>();
        if (incoming.phone() != null) {
            any.add(cb.equal(p.get("primaryPhone"), incoming.phone()));
        }
        if (incoming.dateOfBirth() != null) {
            any.add(cb.equal(p.get("dateOfBirth"), incoming.dateOfBirth()));
        }
        if (incoming.namePhonetic() != null) {
            any.add(cb.equal(p.get("namePhonetic"), incoming.namePhonetic()));
        }
        if (any.isEmpty()) {
            return List.of();
        }

        query.select(p).where(
                cb.isTrue(p.<Boolean>get("active")),
                cb.isNull(p.get("mergedIntoPatientId")),
                cb.or(any.toArray(new Predicate[0])));

        List<DuplicateMatch> matches = new ArrayList<>();
        for (Patient existing : entityManager.createQuery(query).setMaxResults(200).getResultList()) {
            DuplicateScorer.Result r = DuplicateScorer.score(incoming, new DuplicateScorer.Person(
                    existing.getFullNameRaw(), existing.getNamePhonetic(), existing.getDateOfBirth(),
                    existing.getPrimaryPhone(), existing.getGender(), existing.getPinCode()));
            if (r.score() >= DuplicateScorer.WARN_AT) {
                matches.add(new DuplicateMatch(r.score(), r.reasons(), PatientSummary.from(existing)));
            }
        }
        matches.sort(Comparator.comparingInt(DuplicateMatch::score).reversed());
        return matches.size() > 5 ? new ArrayList<>(matches.subList(0, 5)) : matches;
    }

    @Transactional(readOnly = true)
    public PatientResponse get(UUID id) {
        return patients.findById(id)
                .map(PatientResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Patient not found"));
    }

    @Transactional(readOnly = true)
    public List<PatientSummary> search(PatientSearchRequest request) {
        String mrn = blankToNull(request.mrn());
        String text = blankToNull(request.q());
        String phone = normalizePhone(request.phone());
        LocalDate dob = request.dateOfBirth();

        if (mrn == null && text == null && phone == null && dob == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter at least one search term");
        }

        if (mrn != null) {
            Mrn.Status status = Mrn.validate(mrn);
            if (status == Mrn.Status.WRONG_FORMAT) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "That is not an MRN. An MRN looks like RPR000000013");
            }
            if (status == Mrn.Status.BAD_CHECK_DIGIT) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Invalid ID: the MRN check digit does not match. Please re-check the number");
            }
            mrn = mrn.trim().toUpperCase(Locale.ROOT);
        }

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Patient> query = cb.createQuery(Patient.class);
        Root<Patient> p = query.from(Patient.class);

        List<Predicate> where = new ArrayList<>();
        where.add(cb.isTrue(p.<Boolean>get("active")));
        where.add(cb.isNull(p.get("mergedIntoPatientId")));

        if (mrn != null) {
            where.add(cb.equal(p.get("mrn"), mrn));
        }
        if (phone != null) {
            where.add(cb.equal(p.get("primaryPhone"), phone));
        }
        if (dob != null) {
            where.add(cb.equal(p.get("dateOfBirth"), dob));
        }
        if (text != null) {
            String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
            Predicate contains = cb.like(cb.lower(p.<String>get("fullNameRaw")), pattern, '\\');
            String key = NamePhonetics.key(text);
            if (key == null) {
                where.add(contains);
            } else {
                where.add(cb.or(contains, cb.equal(p.get("namePhonetic"), key)));
            }
        }

        query.select(p)
                .where(where.toArray(new Predicate[0]))
                .orderBy(cb.asc(p.get("fullNameRaw")));

        return entityManager.createQuery(query)
                .setMaxResults(MAX_RESULTS)
                .getResultList()
                .stream()
                .map(PatientSummary::from)
                .toList();
    }

    private static String normalizePhone(String raw) {
        try {
            return PhoneNumbers.normalize(raw);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

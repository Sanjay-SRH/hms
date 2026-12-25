package com.hms.backend.encounter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface EncounterRepository extends JpaRepository<Encounter, UUID> {

    List<Encounter> findByPatientIdOrderByStartDatetimeDesc(UUID patientId);

    boolean existsByPatientIdAndEncounterClassAndStatusIn(
            UUID patientId, EncounterClass encounterClass, Collection<EncounterStatus> statuses);

    boolean existsByPatientIdAndDepartmentAndEncounterClassInAndStatusIn(
            UUID patientId, String department, Collection<EncounterClass> classes,
            Collection<EncounterStatus> statuses);
}

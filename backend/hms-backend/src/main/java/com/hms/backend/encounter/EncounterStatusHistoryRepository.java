package com.hms.backend.encounter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EncounterStatusHistoryRepository extends JpaRepository<EncounterStatusHistory, UUID> {

    List<EncounterStatusHistory> findByEncounterIdOrderByChangedAtAsc(UUID encounterId);
}

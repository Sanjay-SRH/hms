package com.hms.backend.encounter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "encounter_status_history")
@Getter
@Setter
@NoArgsConstructor
public class EncounterStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID encounterId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private EncounterStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EncounterStatus toStatus;

    private UUID changedBy;

    @Column(nullable = false)
    private Instant changedAt = Instant.now();

    @Column(length = 500)
    private String reason;
}

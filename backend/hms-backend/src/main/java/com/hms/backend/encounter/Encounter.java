package com.hms.backend.encounter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "encounter")
@Getter
@Setter
@NoArgsConstructor
public class Encounter {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false, unique = true, length = 20)
    private String visitNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EncounterClass encounterClass;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EncounterStatus status;

    @Column(nullable = false, length = 100)
    private String department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayerType payerType = PayerType.SELF;

    @Column(nullable = false)
    private Instant startDatetime = Instant.now();

    private Instant endDatetime;

    private UUID parentEncounterId;

    private UUID createdBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    private Long version;

    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }
}

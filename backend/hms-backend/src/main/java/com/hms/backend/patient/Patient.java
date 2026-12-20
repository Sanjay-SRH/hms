package com.hms.backend.patient;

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
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "patient")
@Getter
@Setter
@NoArgsConstructor
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 12)
    private String mrn;

    @Column(length = 100)
    private String givenName;

    @Column(length = 100)
    private String familyName;

    @Column(length = 200)
    private String fullNameRaw;

    @Column(length = 200)
    private String namePhonetic;

    private LocalDate dateOfBirth;

    @Column(nullable = false)
    private boolean dobEstimated = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender = Gender.UNKNOWN;

    @Column(length = 10)
    private String bloodGroup;

    @Column(length = 20)
    private String primaryPhone;

    @Column(nullable = false)
    private boolean phoneDeclined = false;

    @Column(length = 255)
    private String email;

    @Column(length = 255)
    private String addressLine;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(length = 10)
    private String pinCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IdentityStatus identityStatus = IdentityStatus.VERIFIED;

    @Column(nullable = false)
    private Instant registrationDatetime = Instant.now();

    private UUID registeredBy;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    private UUID mergedIntoPatientId;

    private Instant deceasedDatetime;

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

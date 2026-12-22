package com.hms.backend.patient;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DuplicateScorerTest {

    private static DuplicateScorer.Person person(String name, LocalDate dob, String phone,
                                                 Gender gender, String pin) {
        return new DuplicateScorer.Person(name, NamePhonetics.key(name), dob, phone, gender, pin);
    }

    private static final LocalDate DOB = LocalDate.of(1990, 5, 14);

    @Test
    void sameEverythingIsABlock() {
        var a = person("Sanjay Kumar", DOB, "+919876543210", Gender.MALE, "492001");
        var b = person("Sanjay Kumar", DOB, "+919876543210", Gender.MALE, "492001");
        assertThat(DuplicateScorer.score(a, b).score()).isEqualTo(110);
    }

    @Test
    void misspeltNameWithSamePhoneAndBirthdayIsStillABlock() {
        var a = person("Sanjey Kumaar", DOB, "+919876543210", Gender.MALE, null);
        var b = person("Sanjay Kumar", DOB, "+919876543210", Gender.MALE, "492001");
        assertThat(DuplicateScorer.score(a, b).score()).isGreaterThanOrEqualTo(DuplicateScorer.BLOCK_AT);
    }

    @Test
    void familyMemberSharingPhoneButDifferentPersonIsOnlyAWarning() {
        var a = person("Ravi Verma", LocalDate.of(1981, 1, 1), "+919876543210", Gender.MALE, null);
        var b = person("Sanjay Kumar", DOB, "+919876543210", Gender.MALE, null);
        int s = DuplicateScorer.score(a, b).score();
        assertThat(s).isEqualTo(45);
        assertThat(s).isLessThan(DuplicateScorer.WARN_AT);
    }

    @Test
    void sameNameAndBirthdayWithoutPhoneIsAWarning() {
        var a = person("Sanjay Kumar", DOB, null, Gender.MALE, null);
        var b = person("Sanjay Kumar", DOB, "+919876543210", Gender.MALE, null);
        int s = DuplicateScorer.score(a, b).score();
        assertThat(s).isEqualTo(65);
    }

    @Test
    void unrelatedPeopleScoreLow() {
        var a = person("Anita Rao", LocalDate.of(1975, 3, 3), "+919111111111", Gender.FEMALE, "560001");
        var b = person("Sanjay Kumar", DOB, "+919876543210", Gender.MALE, "492001");
        assertThat(DuplicateScorer.score(a, b).score()).isEqualTo(0);
    }

    @Test
    void missingPhonesNeverCountAsAMatch() {
        var a = person("Anita Rao", null, null, Gender.UNKNOWN, null);
        var b = person("Ravi Verma", null, null, Gender.UNKNOWN, null);
        assertThat(DuplicateScorer.score(a, b).score()).isEqualTo(0);
    }

    @Test
    void editDistanceCountsSingleLetterChanges() {
        assertThat(DuplicateScorer.editDistance("kumar", "kumar")).isEqualTo(0);
        assertThat(DuplicateScorer.editDistance("kumar", "kumaar")).isEqualTo(1);
        assertThat(DuplicateScorer.editDistance("sanjay", "sanjey")).isEqualTo(1);
        assertThat(DuplicateScorer.editDistance("abc", "xyz")).isEqualTo(3);
    }
}

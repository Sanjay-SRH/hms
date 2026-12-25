package com.hms.backend.encounter;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EncounterStatusTest {

    @Test
    void opVisitFollowsTheStateMachine() {
        assertThat(EncounterStatus.ARRIVED.next().contains(EncounterStatus.IN_PROGRESS)).isTrue();
        assertThat(EncounterStatus.ARRIVED.next().contains(EncounterStatus.CANCELLED)).isTrue();
        assertThat(EncounterStatus.IN_PROGRESS.next().contains(EncounterStatus.COMPLETED)).isTrue();
    }

    @Test
    void invalidMovesAreNotAllowed() {
        assertThat(EncounterStatus.ARRIVED.next().contains(EncounterStatus.COMPLETED)).isFalse();
        assertThat(EncounterStatus.ARRIVED.next().contains(EncounterStatus.DISCHARGED)).isFalse();
        assertThat(EncounterStatus.COMPLETED.next().isEmpty()).isTrue();
        assertThat(EncounterStatus.CANCELLED.next().isEmpty()).isTrue();
        assertThat(EncounterStatus.IN_PROGRESS.next().contains(EncounterStatus.ARRIVED)).isFalse();
    }

    @Test
    void inpatientStayMustBeDischargeInitiatedBeforeDischarged() {
        assertThat(EncounterStatus.ADMITTED.next().contains(EncounterStatus.DISCHARGE_INITIATED)).isTrue();
        assertThat(EncounterStatus.ADMITTED.next().contains(EncounterStatus.DISCHARGED)).isFalse();
        assertThat(EncounterStatus.DISCHARGE_INITIATED.next().contains(EncounterStatus.DISCHARGED)).isTrue();
        assertThat(EncounterStatus.DISCHARGED.next().contains(EncounterStatus.CLOSED)).isTrue();
    }

    @Test
    void terminalAlternatesAreReachableFromAnInpatientStay() {
        assertThat(EncounterStatus.ADMITTED.next().contains(EncounterStatus.LAMA)).isTrue();
        assertThat(EncounterStatus.ADMITTED.next().contains(EncounterStatus.EXPIRED)).isTrue();
        assertThat(EncounterStatus.DISCHARGE_INITIATED.next().contains(EncounterStatus.TRANSFERRED_OUT)).isTrue();
        assertThat(EncounterStatus.LAMA.next().isEmpty()).isTrue();
    }

    @Test
    void admitAndCloseAreNeverOfferedAsPlainStatusButtons() {
        assertThat(EncounterStatus.IN_PROGRESS.nextByHand().contains(EncounterStatus.ADMITTED)).isFalse();
        assertThat(EncounterStatus.IN_PROGRESS.next().contains(EncounterStatus.ADMITTED)).isTrue();
        assertThat(EncounterStatus.DISCHARGED.nextByHand().contains(EncounterStatus.CLOSED)).isFalse();
    }

    @Test
    void openAndEndedStatusesAreClassifiedCorrectly() {
        assertThat(EncounterStatus.ARRIVED.isOpen()).isTrue();
        assertThat(EncounterStatus.ADMITTED.isOpen()).isTrue();
        assertThat(EncounterStatus.DISCHARGE_INITIATED.isOpen()).isTrue();
        assertThat(EncounterStatus.COMPLETED.isOpen()).isFalse();
        assertThat(EncounterStatus.COMPLETED.endsVisit()).isTrue();
        assertThat(EncounterStatus.CANCELLED.needsReason()).isTrue();
        assertThat(EncounterStatus.IN_PROGRESS.needsReason()).isFalse();
    }
}

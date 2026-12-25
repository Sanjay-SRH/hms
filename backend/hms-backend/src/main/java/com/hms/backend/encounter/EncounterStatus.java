package com.hms.backend.encounter;

import java.util.EnumSet;
import java.util.Set;

/** The visit lifecycle from section 6.1 of the spec. Invalid moves are rejected by the server. */
public enum EncounterStatus {
    ARRIVED, IN_PROGRESS, COMPLETED, CANCELLED, ADMITTED, DISCHARGE_INITIATED,
    DISCHARGED, CLOSED, LAMA, DAMA, ABSCONDED, EXPIRED, TRANSFERRED_OUT;

    private static final Set<EncounterStatus> LEAVING_ALTERNATES =
            EnumSet.of(LAMA, DAMA, ABSCONDED, EXPIRED, TRANSFERRED_OUT);

    /** Every move the state machine allows from this status. */
    public Set<EncounterStatus> next() {
        return switch (this) {
            case ARRIVED -> EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> EnumSet.of(COMPLETED, ADMITTED);
            case ADMITTED, DISCHARGE_INITIATED -> {
                Set<EncounterStatus> s = EnumSet.copyOf(LEAVING_ALTERNATES);
                s.add(this == ADMITTED ? DISCHARGE_INITIATED : DISCHARGED);
                yield s;
            }
            case DISCHARGED -> EnumSet.of(CLOSED);
            default -> EnumSet.noneOf(EncounterStatus.class);
        };
    }

    /**
     * The moves a user can make with the status button. ADMITTED is reached only through
     * "Admit" (it creates a new inpatient visit), and CLOSED only after the final bill.
     */
    public Set<EncounterStatus> nextByHand() {
        Set<EncounterStatus> s = EnumSet.noneOf(EncounterStatus.class);
        s.addAll(next());
        s.remove(ADMITTED);
        s.remove(CLOSED);
        return s;
    }

    /** Visits in these statuses are still going on. */
    public boolean isOpen() {
        return this == ARRIVED || this == IN_PROGRESS || this == ADMITTED || this == DISCHARGE_INITIATED;
    }

    public boolean needsReason() {
        return this == CANCELLED || LEAVING_ALTERNATES.contains(this);
    }

    /** True when the visit has ended and gets an end time. */
    public boolean endsVisit() {
        return !isOpen();
    }
}

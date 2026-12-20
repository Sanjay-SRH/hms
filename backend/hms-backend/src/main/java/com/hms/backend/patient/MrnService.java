package com.hms.backend.patient;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

@Service
public class MrnService {

    private final EntityManager entityManager;

    public MrnService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Takes the next number from the database sequence and turns it into an MRN. */
    public String next() {
        Number sequence = (Number) entityManager
                .createNativeQuery("SELECT nextval('mrn_seq')")
                .getSingleResult();
        return Mrn.format(sequence.longValue());
    }
}
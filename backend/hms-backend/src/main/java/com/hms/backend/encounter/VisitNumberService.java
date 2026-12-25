package com.hms.backend.encounter;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.time.Year;

@Service
public class VisitNumberService {

    private final EntityManager entityManager;

    public VisitNumberService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** For example V2026-000123. Different from the MRN: this identifies one visit. */
    public String next() {
        Number n = (Number) entityManager
                .createNativeQuery("SELECT nextval('visit_seq')")
                .getSingleResult();
        return String.format("V%d-%06d", Year.now().getValue(), n.longValue());
    }
}

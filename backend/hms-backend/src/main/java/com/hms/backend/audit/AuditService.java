package com.hms.backend.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    public void record(String username, String method, String path, int status, String ip) {
        try {
            repository.save(new AuditEvent(null, Instant.now(), username, method, path, status, ip));
        } catch (Exception e) {
            // An audit failure must never break the real request
            log.error("Could not write audit event", e);
        }
    }
}
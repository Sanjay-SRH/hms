package com.hms.backend.audit;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("audit_log")
public record AuditEvent(
    @Id String id,
    Instant timestamp,
    String username,
    String method,
    String path,
    int status,
    String ip) {
}

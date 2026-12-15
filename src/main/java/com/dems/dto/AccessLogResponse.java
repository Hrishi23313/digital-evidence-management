package com.dems.dto;

import com.dems.model.AccessLog;
import com.dems.model.AuditAction;
import java.time.Instant;

public record AccessLogResponse(
    Long id,
    Long evidenceId,
    String caseNumber,
    String evidenceTitle,
    String username,
    String userFullName,
    AuditAction action,
    Boolean hashMatched,
    String ipAddress,
    String details,
    Instant accessedAt
) {
    public static AccessLogResponse from(AccessLog log) {
        return new AccessLogResponse(
            log.getId(),
            log.getEvidence().getId(),
            log.getEvidence().getCaseNumber(),
            log.getEvidence().getTitle(),
            log.getUser().getUsername(),
            log.getUser().getFullName(),
            log.getAction(),
            log.getHashMatched(),
            log.getIpAddress(),
            log.getDetails(),
            log.getAccessedAt()
        );
    }
}

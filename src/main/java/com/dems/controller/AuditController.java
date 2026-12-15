package com.dems.controller;

import com.dems.dto.AccessLogResponse;
import com.dems.service.AuditService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/evidence/{evidenceId}")
    public List<AccessLogResponse> forEvidence(@PathVariable Long evidenceId) {
        return auditService.getLogsForEvidence(evidenceId);
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AccessLogResponse> allLogs() {
        return auditService.getAllLogs();
    }
}

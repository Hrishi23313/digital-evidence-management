package com.dems.service;

import com.dems.dto.AccessLogResponse;
import com.dems.model.AccessLog;
import com.dems.model.AuditAction;
import com.dems.model.Evidence;
import com.dems.model.User;
import com.dems.repository.AccessLogRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AccessLogRepository accessLogRepository;

    public AuditService(AccessLogRepository accessLogRepository) {
        this.accessLogRepository = accessLogRepository;
    }

    @Transactional
    public void record(
        Evidence evidence,
        User user,
        AuditAction action,
        Boolean hashMatched,
        String ipAddress,
        String details
    ) {
        AccessLog log = new AccessLog();
        log.setEvidence(evidence);
        log.setUser(user);
        log.setAction(action);
        log.setHashMatched(hashMatched);
        log.setIpAddress(ipAddress);
        log.setDetails(details);
        accessLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsForEvidence(Long evidenceId) {
        return accessLogRepository.findByEvidenceIdWithDetails(evidenceId)
            .stream()
            .map(AccessLogResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getAllLogs() {
        return accessLogRepository.findAllWithDetails()
            .stream()
            .map(AccessLogResponse::from)
            .toList();
    }
}

package com.dems.service;

import com.dems.dto.DashboardSummaryResponse;
import com.dems.dto.EvidenceResponse;
import com.dems.dto.VerificationResult;
import com.dems.exception.InvalidEvidenceException;
import com.dems.exception.ResourceNotFoundException;
import com.dems.model.AuditAction;
import com.dems.model.Evidence;
import com.dems.model.EvidenceCategory;
import com.dems.model.User;
import com.dems.repository.AccessLogRepository;
import com.dems.repository.EvidenceRepository;
import com.dems.repository.UserRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EvidenceService {

    private final EvidenceRepository evidenceRepository;
    private final UserRepository userRepository;
    private final AccessLogRepository accessLogRepository;
    private final StorageService storageService;
    private final HashService hashService;
    private final AuditService auditService;

    public EvidenceService(
        EvidenceRepository evidenceRepository,
        UserRepository userRepository,
        AccessLogRepository accessLogRepository,
        StorageService storageService,
        HashService hashService,
        AuditService auditService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.userRepository = userRepository;
        this.accessLogRepository = accessLogRepository;
        this.storageService = storageService;
        this.hashService = hashService;
        this.auditService = auditService;
    }

    @Transactional
    public EvidenceResponse uploadEvidence(
        MultipartFile file,
        String caseNumber,
        String title,
        String description,
        EvidenceCategory category,
        String username,
        String ipAddress
    ) {
        if (!StringUtils.hasText(caseNumber) || !StringUtils.hasText(title)) {
            throw new InvalidEvidenceException("Case number and title are required.");
        }

        User uploader = findUser(username);
        String storedFilename = storageService.store(file);
        Path storedPath = storageService.resolveSafe(storedFilename);

        String sha256;
        try {
            sha256 = hashService.computeSha256(storedPath);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to compute SHA-256 hash for uploaded evidence.", ex);
        }

        Evidence evidence = new Evidence();
        evidence.setCaseNumber(caseNumber.trim());
        evidence.setTitle(title.trim());
        evidence.setDescription(description != null ? description.trim() : "");
        evidence.setCategory(category != null ? category : EvidenceCategory.OTHER);
        evidence.setOriginalFilename(
            file.getOriginalFilename() != null ? file.getOriginalFilename() : storedFilename
        );
        evidence.setStoredFilename(storedFilename);
        evidence.setContentType(
            file.getContentType() != null ? file.getContentType() : "application/octet-stream"
        );
        evidence.setFileSize(file.getSize());
        evidence.setSha256Hash(sha256);
        evidence.setUploadedBy(uploader);
        evidence.setLastVerifiedAt(Instant.now());
        evidence.setLastVerificationIntact(true);

        Evidence saved = evidenceRepository.save(evidence);
        auditService.record(
            saved,
            uploader,
            AuditAction.UPLOAD,
            true,
            ipAddress,
            "Initial upload; SHA-256=" + sha256
        );
        return EvidenceResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<EvidenceResponse> searchEvidence(
        String query,
        EvidenceCategory category,
        boolean includeArchived
    ) {
        return evidenceRepository.searchEvidence(query, category, includeArchived)
            .stream()
            .map(EvidenceResponse::from)
            .toList();
    }

    @Transactional
    public EvidenceResponse getEvidenceDetails(Long id, String username, String ipAddress, boolean recordView) {
        Evidence evidence = findEvidence(id);
        if (recordView) {
            User actor = findUser(username);
            auditService.record(
                evidence,
                actor,
                AuditAction.VIEW,
                null,
                ipAddress,
                "Viewed evidence metadata"
            );
        }
        return EvidenceResponse.from(evidence);
    }

    @Transactional
    public DownloadedEvidence downloadEvidence(Long id, String username, String ipAddress) {
        Evidence evidence = findEvidence(id);
        User actor = findUser(username);
        Resource resource = storageService.loadAsResource(evidence.getStoredFilename());

        auditService.record(
            evidence,
            actor,
            AuditAction.DOWNLOAD,
            null,
            ipAddress,
            "Downloaded evidence file: " + evidence.getOriginalFilename()
        );
        return new DownloadedEvidence(evidence, resource);
    }

    @Transactional
    public VerificationResult verifyStoredEvidence(Long id, String username, String ipAddress) {
        Evidence evidence = findEvidence(id);
        User actor = findUser(username);
        Path storedPath = storageService.resolveSafe(evidence.getStoredFilename());

        String actualHash;
        try {
            actualHash = hashService.computeSha256(storedPath);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read evidence file for hash verification.", ex);
        }

        return recordVerification(evidence, actor, actualHash, ipAddress, "Stored file integrity verification");
    }

    @Transactional
    public VerificationResult verifyAgainstUploadedCopy(
        Long id,
        MultipartFile candidateFile,
        String username,
        String ipAddress
    ) {
        if (candidateFile == null || candidateFile.isEmpty()) {
            throw new InvalidEvidenceException("Comparison file must not be empty.");
        }
        Evidence evidence = findEvidence(id);
        User actor = findUser(username);

        String actualHash;
        try (InputStream in = candidateFile.getInputStream()) {
            actualHash = hashService.computeSha256(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not hash candidate file for verification.", ex);
        }

        return recordVerification(
            evidence,
            actor,
            actualHash,
            ipAddress,
            "External copy comparison: " + candidateFile.getOriginalFilename()
        );
    }

    @Transactional
    public EvidenceResponse archiveEvidence(Long id, String username, String ipAddress) {
        Evidence evidence = findEvidence(id);
        User actor = findUser(username);
        evidence.setArchived(true);
        Evidence saved = evidenceRepository.save(evidence);
        auditService.record(saved, actor, AuditAction.ARCHIVE, null, ipAddress, "Evidence marked archived");
        return EvidenceResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary() {
        return new DashboardSummaryResponse(
            evidenceRepository.countByArchivedFalse(),
            evidenceRepository.countByArchivedFalseAndLastVerificationIntactTrue(),
            evidenceRepository.countByArchivedFalseAndLastVerificationIntactFalse(),
            accessLogRepository.count()
        );
    }

    public Evidence findEvidence(Long id) {
        return evidenceRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Evidence not found with id: " + id));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private VerificationResult recordVerification(
        Evidence evidence,
        User actor,
        String actualHash,
        String ipAddress,
        String context
    ) {
        boolean intact = hashService.hashesMatch(evidence.getSha256Hash(), actualHash);
        Instant now = Instant.now();

        evidence.setLastVerifiedAt(now);
        evidence.setLastVerificationIntact(intact);
        evidenceRepository.save(evidence);

        String status = intact ? "INTACT" : "TAMPERED";
        auditService.record(
            evidence,
            actor,
            AuditAction.VERIFY_HASH,
            intact,
            ipAddress,
            context + " -> " + status + " (actual=" + actualHash + ")"
        );

        return new VerificationResult(
            evidence.getId(),
            evidence.getOriginalFilename(),
            evidence.getSha256Hash(),
            actualHash,
            intact,
            status,
            now,
            actor.getUsername()
        );
    }

    public record DownloadedEvidence(Evidence evidence, Resource resource) {}
}

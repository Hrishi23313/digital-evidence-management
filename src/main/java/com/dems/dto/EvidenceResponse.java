package com.dems.dto;

import com.dems.model.Evidence;
import com.dems.model.EvidenceCategory;
import java.time.Instant;

public record EvidenceResponse(
    Long id,
    String caseNumber,
    String title,
    String description,
    EvidenceCategory category,
    String originalFilename,
    String contentType,
    long fileSize,
    String sha256Hash,
    boolean archived,
    String uploadedByUsername,
    String uploadedByFullName,
    Instant uploadedAt,
    Instant lastVerifiedAt,
    Boolean lastVerificationIntact
) {
    public static EvidenceResponse from(Evidence e) {
        return new EvidenceResponse(
            e.getId(),
            e.getCaseNumber(),
            e.getTitle(),
            e.getDescription(),
            e.getCategory(),
            e.getOriginalFilename(),
            e.getContentType(),
            e.getFileSize(),
            e.getSha256Hash(),
            e.isArchived(),
            e.getUploadedBy().getUsername(),
            e.getUploadedBy().getFullName(),
            e.getUploadedAt(),
            e.getLastVerifiedAt(),
            e.getLastVerificationIntact()
        );
    }
}

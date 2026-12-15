package com.dems.controller;

import com.dems.dto.DashboardSummaryResponse;
import com.dems.dto.EvidenceResponse;
import com.dems.dto.VerificationResult;
import com.dems.model.EvidenceCategory;
import com.dems.service.EvidenceService;
import com.dems.service.EvidenceService.DownloadedEvidence;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/evidence")
public class EvidenceController {

    private final EvidenceService evidenceService;

    public EvidenceController(EvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }

    @GetMapping("/summary")
    public DashboardSummaryResponse summary() {
        return evidenceService.getDashboardSummary();
    }

    @GetMapping
    public List<EvidenceResponse> list(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) EvidenceCategory category,
        @RequestParam(defaultValue = "false") boolean includeArchived
    ) {
        return evidenceService.searchEvidence(q, category, includeArchived);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EvidenceResponse upload(
        @RequestParam("file") MultipartFile file,
        @RequestParam("caseNumber") String caseNumber,
        @RequestParam("title") String title,
        @RequestParam(value = "description", required = false) String description,
        @RequestParam(value = "category", defaultValue = "DOCUMENT") EvidenceCategory category,
        Principal principal,
        HttpServletRequest request
    ) {
        return evidenceService.uploadEvidence(
            file,
            caseNumber,
            title,
            description,
            category,
            principal.getName(),
            RequestIpHelper.extractClientIp(request)
        );
    }

    @GetMapping("/{id}")
    public EvidenceResponse detail(
        @PathVariable Long id,
        @RequestParam(defaultValue = "true") boolean recordView,
        Principal principal,
        HttpServletRequest request
    ) {
        return evidenceService.getEvidenceDetails(
            id,
            principal.getName(),
            RequestIpHelper.extractClientIp(request),
            recordView
        );
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
        @PathVariable Long id,
        Principal principal,
        HttpServletRequest request
    ) {
        DownloadedEvidence downloaded = evidenceService.downloadEvidence(
            id,
            principal.getName(),
            RequestIpHelper.extractClientIp(request)
        );
        String contentType = downloaded.evidence().getContentType();
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            mediaType = MediaType.parseMediaType(contentType);
        } catch (IllegalArgumentException ignored) {
            // Fall back to application/octet-stream when stored MIME type is non-standard
        }

        return ResponseEntity.ok()
            .contentType(mediaType)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment()
                    .filename(downloaded.evidence().getOriginalFilename())
                    .build()
                    .toString()
            )
            .body(downloaded.resource());
    }

    @PostMapping("/{id}/verify")
    public VerificationResult verifyStored(
        @PathVariable Long id,
        Principal principal,
        HttpServletRequest request
    ) {
        return evidenceService.verifyStoredEvidence(
            id,
            principal.getName(),
            RequestIpHelper.extractClientIp(request)
        );
    }

    @PostMapping(value = "/{id}/verify-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VerificationResult verifyExternalFile(
        @PathVariable Long id,
        @RequestParam("file") MultipartFile file,
        Principal principal,
        HttpServletRequest request
    ) {
        return evidenceService.verifyAgainstUploadedCopy(
            id,
            file,
            principal.getName(),
            RequestIpHelper.extractClientIp(request)
        );
    }

    @PostMapping("/{id}/archive")
    public EvidenceResponse archive(
        @PathVariable Long id,
        Principal principal,
        HttpServletRequest request
    ) {
        return evidenceService.archiveEvidence(
            id,
            principal.getName(),
            RequestIpHelper.extractClientIp(request)
        );
    }
}

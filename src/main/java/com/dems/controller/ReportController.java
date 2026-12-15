package com.dems.controller;

import com.dems.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/evidence/{id}/pdf")
    public ResponseEntity<byte[]> evidencePdfReport(
        @PathVariable Long id,
        Principal principal,
        HttpServletRequest request
    ) {
        byte[] pdf = reportService.generateEvidencePdfReport(
            id,
            principal.getName(),
            RequestIpHelper.extractClientIp(request)
        );
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment()
                    .filename("evidence-" + id + "-custody-report.pdf")
                    .build()
                    .toString()
            )
            .body(pdf);
    }
}

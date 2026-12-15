package com.dems.dto;

import java.time.Instant;

public record VerificationResult(
    Long evidenceId,
    String originalFilename,
    String expectedSha256,
    String actualSha256,
    boolean intact,
    String status,
    Instant verifiedAt,
    String verifiedBy
) {}

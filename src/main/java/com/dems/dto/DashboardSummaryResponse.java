package com.dems.dto;

public record DashboardSummaryResponse(
    long totalEvidence,
    long verifiedIntactCount,
    long tamperedCount,
    long totalAccessEvents
) {}

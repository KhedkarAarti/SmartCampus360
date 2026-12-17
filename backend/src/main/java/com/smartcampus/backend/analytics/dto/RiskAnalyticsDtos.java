package com.smartcampus.backend.analytics.dto;

import com.smartcampus.backend.analytics.entity.RiskLevel;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class RiskAnalyticsDtos {
    private RiskAnalyticsDtos() {}

    public record RiskAssessmentResponse(
            Long id,
            Long studentId,
            String studentName,
            String enrollmentNumber,
            Long semesterId,
            Integer semesterNumber,
            RiskLevel riskLevel,
            boolean attendanceRiskFlag,
            boolean academicRiskFlag,
            String clusterLabel,
            String explanationSummary,
            BigDecimal attendancePercentage,
            BigDecimal academicPercentage,
            BigDecimal predictedScore,
            BigDecimal confidence,
            Instant assessedAt
    ) {}

    public record ModelResponse(
            Long id,
            String modelName,
            String modelVersion,
            String algorithm,
            String targetDomain,
            boolean active,
            Instant trainedAt
    ) {}

    public record RiskDashboardResponse(
            long totalAssessments,
            long highRiskCount,
            long mediumRiskCount,
            long lowRiskCount,
            List<RiskAssessmentResponse> assessments
    ) {}
}

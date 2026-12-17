package com.smartcampus.backend.dashboard.dto;

import java.time.Instant;

public record RecentAcademicActivity(String type, Long recordId, String label, Instant createdAt) {}

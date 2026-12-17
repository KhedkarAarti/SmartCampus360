package com.smartcampus.backend.student.dto;

public record GuardianResponse(Long id, String fullName, String relationship, String phone,
                               String email, String occupation, boolean primary) {}

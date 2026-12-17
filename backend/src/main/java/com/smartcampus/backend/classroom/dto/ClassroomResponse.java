package com.smartcampus.backend.classroom.dto;

public record ClassroomResponse(
        Long id,
        String roomNumber,
        String roomName,
        String buildingName,
        Integer floorNumber,
        Integer capacity,
        String roomType,
        boolean available
) {
}

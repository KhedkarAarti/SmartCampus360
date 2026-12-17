package com.smartcampus.backend.classroom.controller;

import com.smartcampus.backend.classroom.dto.ClassroomResponse;
import com.smartcampus.backend.classroom.entity.Classroom;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/classrooms")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
public class ClassroomLookupController {
    private final ClassroomRepository classrooms;

    public ClassroomLookupController(ClassroomRepository classrooms) {
        this.classrooms = classrooms;
    }

    @GetMapping
    public List<ClassroomResponse> list() {
        return classrooms.findAll().stream()
                .sorted(Comparator.comparing(Classroom::getRoomNumber))
                .map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ClassroomResponse get(@PathVariable Long id) {
        return classrooms.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
    }

    private ClassroomResponse toResponse(com.smartcampus.backend.classroom.entity.Classroom classroom) {
        return new ClassroomResponse(classroom.getId(), classroom.getRoomNumber(), classroom.getRoomName(),
                classroom.getBuilding().getName(), classroom.getFloorNumber(), classroom.getCapacity(),
                classroom.getRoomType().name(), classroom.isAvailable());
    }
}

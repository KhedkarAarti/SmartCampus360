package com.smartcampus.backend.dashboard;

import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.dashboard.service.CollegeAdminDashboardService;
import com.smartcampus.backend.faculty.repository.FacultyAvailabilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollegeAdminDashboardServiceTest {
    @Mock private AcademicYearRepository academicYears;
    @Mock private FacultyAvailabilityRepository facultyAvailability;

    private CollegeAdminDashboardService service;

    @BeforeEach
    void setUp() {
        service = new CollegeAdminDashboardService(academicYears, facultyAvailability);
    }

    @Test
    void summarizesAvailabilityForTheCurrentAcademicYear() {
        AcademicYear year = new AcademicYear();
        year.setId(12L);
        year.setYearCode("2026-27");
        when(academicYears.findByCurrentTrue()).thenReturn(Optional.of(year));
        when(facultyAvailability.countByAcademicYearId(12L)).thenReturn(9L);
        when(facultyAvailability.countByAcademicYearIdAndAvailableTrue(12L)).thenReturn(7L);
        when(facultyAvailability.countDistinctFacultyWithAvailability(12L)).thenReturn(5L);

        var result = service.facultyAvailability();

        assertThat(result.academicYearCode()).isEqualTo("2026-27");
        assertThat(result.totalSlots()).isEqualTo(9L);
        assertThat(result.availableSlots()).isEqualTo(7L);
        assertThat(result.facultyWithAvailability()).isEqualTo(5L);
    }

    @Test
    void reportsUnavailableSummaryWhenNoCurrentAcademicYearIsSelected() {
        when(academicYears.findByCurrentTrue()).thenReturn(Optional.empty());

        var result = service.facultyAvailability();

        assertThat(result.academicYearCode()).isNull();
        assertThat(result.totalSlots()).isZero();
        assertThat(result.availableSlots()).isZero();
        assertThat(result.facultyWithAvailability()).isZero();
        verifyNoInteractions(facultyAvailability);
    }
}

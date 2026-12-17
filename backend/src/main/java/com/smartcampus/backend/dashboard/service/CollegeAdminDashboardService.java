package com.smartcampus.backend.dashboard.service;

import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.dashboard.dto.FacultyAvailabilityDashboardResponse;
import com.smartcampus.backend.faculty.repository.FacultyAvailabilityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollegeAdminDashboardService {
    private final AcademicYearRepository academicYears;
    private final FacultyAvailabilityRepository facultyAvailability;

    public CollegeAdminDashboardService(
            AcademicYearRepository academicYears,
            FacultyAvailabilityRepository facultyAvailability
    ) {
        this.academicYears = academicYears;
        this.facultyAvailability = facultyAvailability;
    }

    @Transactional(readOnly = true)
    public FacultyAvailabilityDashboardResponse facultyAvailability() {
        return academicYears.findByCurrentTrue()
                .map(year -> {
                    Long yearId = year.getId();
                    return new FacultyAvailabilityDashboardResponse(
                            year.getYearCode(),
                            facultyAvailability.countByAcademicYearId(yearId),
                            facultyAvailability.countByAcademicYearIdAndAvailableTrue(yearId),
                            facultyAvailability.countDistinctFacultyWithAvailability(yearId)
                    );
                })
                .orElseGet(() -> new FacultyAvailabilityDashboardResponse(null, 0, 0, 0));
    }
}

package com.smartcampus.backend.academic.mapper;

import com.smartcampus.backend.academic.dto.AcademicProgramResponse;
import com.smartcampus.backend.academic.dto.AcademicYearResponse;
import com.smartcampus.backend.academic.dto.DepartmentResponse;
import com.smartcampus.backend.academic.dto.ProgramSubjectResponse;
import com.smartcampus.backend.academic.dto.SemesterResponse;
import com.smartcampus.backend.academic.dto.SubjectResponse;
import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.entity.ProgramSubject;
import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AcademicMapper {

    public DepartmentResponse toDepartmentResponse(Department dept) {
        User head = dept.getHeadUser();
        return new DepartmentResponse(
                dept.getId(),
                dept.getCode(),
                dept.getName(),
                dept.getDescription(),
                head != null ? head.getId() : null,
                head != null ? head.getFullName() : null,
                dept.isActive(),
                dept.getCreatedAt(),
                dept.getUpdatedAt()
        );
    }

    public AcademicProgramResponse toProgramResponse(AcademicProgram program) {
        Department dept = program.getDepartment();
        return new AcademicProgramResponse(
                program.getId(),
                dept.getId(),
                dept.getCode(),
                dept.getName(),
                program.getCode(),
                program.getName(),
                program.getDegreeLevel(),
                program.getDurationYears(),
                program.getTotalSemesters(),
                program.isActive(),
                program.getCreatedAt(),
                program.getUpdatedAt()
        );
    }

    public AcademicYearResponse toAcademicYearResponse(AcademicYear year) {
        return new AcademicYearResponse(
                year.getId(),
                year.getYearCode(),
                year.getStartDate(),
                year.getEndDate(),
                year.isCurrent(),
                year.getStatus(),
                year.getCreatedAt(),
                year.getUpdatedAt()
        );
    }

    public SemesterResponse toSemesterResponse(Semester semester) {
        AcademicProgram program = semester.getProgram();
        Department dept = program.getDepartment();
        AcademicYear year = semester.getAcademicYear();
        return new SemesterResponse(
                semester.getId(),
                program.getId(),
                program.getCode(),
                program.getName(),
                dept.getId(),
                dept.getName(),
                year.getId(),
                year.getYearCode(),
                semester.getSemesterNumber(),
                semester.getName(),
                semester.getStartDate(),
                semester.getEndDate(),
                semester.getStatus(),
                semester.getCreatedAt(),
                semester.getUpdatedAt()
        );
    }

    public SubjectResponse toSubjectResponse(Subject subject) {
        Department dept = subject.getDepartment();
        return new SubjectResponse(
                subject.getId(),
                dept.getId(),
                dept.getCode(),
                dept.getName(),
                subject.getCode(),
                subject.getName(),
                subject.getCredits(),
                subject.getSubjectType(),
                subject.isActive(),
                subject.getCreatedAt(),
                subject.getUpdatedAt()
        );
    }

    public ProgramSubjectResponse toProgramSubjectResponse(ProgramSubject mapping) {
        AcademicProgram program = mapping.getProgram();
        Subject subject = mapping.getSubject();
        return new ProgramSubjectResponse(
                mapping.getId(),
                program.getId(),
                program.getCode(),
                program.getName(),
                subject.getId(),
                subject.getCode(),
                subject.getName(),
                subject.getCredits(),
                subject.getSubjectType(),
                mapping.getSemesterNumber(),
                mapping.isMandatory(),
                mapping.getCreatedAt()
        );
    }
}

package com.smartcampus.backend.student.repository;

import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.dto.DepartmentStudentCount;
import com.smartcampus.backend.dashboard.dto.HodStudentDistributionRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {
    Optional<Student> findByEnrollmentNumberIgnoreCase(String enrollmentNumber);
    Optional<Student> findByUserId(Long userId);

    long countByAcademicStatus(StudentStatus academicStatus);
    long countByCurrentProgram_Department_Id(Long departmentId);
    long countByAcademicStatusAndCurrentProgram_Department_Id(StudentStatus academicStatus, Long departmentId);

    @Query("""
            select new com.smartcampus.backend.dashboard.dto.HodStudentDistributionRow(
                program.id, program.name, semester.id, semester.name, semester.semesterNumber, count(student.id))
            from Student student
            join student.currentProgram program
            left join student.currentSemester semester on semester.program.id = program.id
            where program.department.id = :departmentId
            group by program.id, program.name, semester.id, semester.name, semester.semesterNumber
            order by program.name, semester.semesterNumber
            """)
    java.util.List<HodStudentDistributionRow> findDashboardDistributionByDepartmentId(
            @Param("departmentId") Long departmentId
    );

    @Query("""
            select new com.smartcampus.backend.student.dto.DepartmentStudentCount(
                d.id, d.name, count(s.id))
            from Student s
            join s.currentProgram p
            join p.department d
            group by d.id, d.name
            order by d.name
            """)
    java.util.List<DepartmentStudentCount> countStudentsByDepartment();
}

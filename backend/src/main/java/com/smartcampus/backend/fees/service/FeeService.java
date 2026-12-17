package com.smartcampus.backend.fees.service;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.fees.dto.FeeDtos.*;
import com.smartcampus.backend.fees.entity.*;
import com.smartcampus.backend.fees.repository.FeePaymentRepository;
import com.smartcampus.backend.fees.repository.FeeStructureRepository;
import com.smartcampus.backend.fees.repository.StudentFeeRepository;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FeeService {

    private final FeeStructureRepository structures;
    private final StudentFeeRepository studentFees;
    private final FeePaymentRepository payments;
    private final AcademicProgramRepository programs;
    private final AcademicYearRepository years;
    private final StudentRepository students;
    private final UserRepository users;
    private final Phase8AccessService access;
    private final Clock clock;

    public FeeService(
            FeeStructureRepository structures,
            StudentFeeRepository studentFees,
            FeePaymentRepository payments,
            AcademicProgramRepository programs,
            AcademicYearRepository years,
            StudentRepository students,
            UserRepository users,
            Phase8AccessService access,
            Clock clock
    ) {
        this.structures = structures;
        this.studentFees = studentFees;
        this.payments = payments;
        this.programs = programs;
        this.years = years;
        this.students = students;
        this.users = users;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResponse<FeeStructureResponse> listStructures(Boolean active, Long programId, Long academicYearId,
                                                               Pageable pageable) {
        requireFinanceManager();
        Specification<FeeStructure> specification = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (active != null) predicates.add(cb.equal(root.get("active"), active));
            if (programId != null) predicates.add(cb.equal(root.get("program").get("id"), programId));
            if (academicYearId != null) predicates.add(cb.equal(root.get("academicYear").get("id"), academicYearId));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return PagedResponse.from(structures.findAll(specification, pageable).map(this::structureResponse));
    }

    @Transactional
    public FeeStructureResponse createStructure(FeeStructureRequest request) {
        requireFinanceManager();
        FeeStructure structure = new FeeStructure();
        applyStructure(structure, request);
        ensureNoDuplicateStructure(structure, null);
        return structureResponse(structures.save(structure));
    }

    @Transactional
    public FeeStructureResponse updateStructure(Long id, FeeStructureRequest request) {
        requireFinanceManager();
        FeeStructure structure = structures.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure was not found."));
        applyStructure(structure, request);
        ensureNoDuplicateStructure(structure, id);
        return structureResponse(structure);
    }

    @Transactional(readOnly = true)
    public FeeStructureResponse getStructure(Long id) {
        requireFinanceManager();
        return structureResponse(structures.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure was not found.")));
    }

    @Transactional
    public FeeStructureResponse setStructureActive(Long id, boolean active) {
        requireFinanceManager();
        FeeStructure structure = structures.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure was not found."));
        structure.setActive(active);
        return structureResponse(structure);
    }

    @Transactional(readOnly = true)
    public FeeLookups lookups() {
        requireFinanceManager();
        return new FeeLookups(
                programs.findAll().stream().filter(AcademicProgram::isActive)
                        .map(program -> new ProgramLookup(program.getId(), program.getCode(), program.getName())).toList(),
                years.findAll().stream()
                        .map(year -> new YearLookup(year.getId(), year.getYearCode(), year.getStartDate(), year.getEndDate())).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<EligibleStudent> eligibleStudents(Long structureId) {
        requireFinanceManager();
        FeeStructure structure = structures.findById(structureId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure was not found."));
        if (!structure.isActive()) return List.of();
        return students.findAll().stream().filter(student -> eligibleForStructure(student, structure))
                .map(student -> new EligibleStudent(student.getId(), student.getUser().getFullName(),
                        student.getEnrollmentNumber(), student.getStudentCategory())).toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<StudentFeeResponse> listStudentFees(Long studentId, FeeStatus status, Pageable pageable) {
        requireFinanceManager();
        Specification<StudentFee> specification = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (studentId != null) predicates.add(cb.equal(root.get("student").get("id"), studentId));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        List<StudentFee> filtered = studentFees.findAll(specification).stream()
                .filter(fee -> status == null || effectiveStatus(fee) == status).toList();
        return PagedResponse.from(pageOf(filtered, pageable).map(this::studentFeeResponse));
    }

    @Transactional(readOnly = true)
    public List<StudentFeeResponse> studentStatement(Long studentId) {
        assertStudentAccess(studentId);
        return studentFees.findByStudentId(studentId).stream().map(this::studentFeeResponse).toList();
    }

    @Transactional
    public StudentFeeResponse assignFee(Long studentId, AssignFeeRequest request) {
        requireFinanceManager();
        Student student = requireStudent(studentId);
        FeeStructure structure = structures.findById(request.feeStructureId())
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure was not found."));
        if (!structure.isActive()) throw new ConflictException("Inactive fee structures cannot be assigned.");
        if (!eligibleForStructure(student, structure)) {
            throw new ConflictException("Student is not eligible for this fee structure.");
        }
        if (studentFees.existsByStudentIdAndFeeStructureId(studentId, structure.getId())) {
            throw new ConflictException("Fee structure is already assigned to this student.");
        }
        StudentFee fee = new StudentFee();
        fee.setStudent(student);
        fee.setFeeStructure(structure);
        fee.setTotalAmount(structure.getAmount());
        fee.setDueDate(structure.getDueDate());
        fee.setStatus(structure.getDueDate().isBefore(LocalDate.now(clock)) ? FeeStatus.OVERDUE : FeeStatus.PENDING);
        return studentFeeResponse(studentFees.save(fee));
    }

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        requireFinanceManager();
        if (request.paymentMethod() == PaymentMethod.CARD_GATEWAY) {
            throw new ConflictException("Payment gateway transactions are not supported in this phase.");
        }
        StudentFee fee = studentFees.findByIdForUpdate(request.studentFeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Student fee record was not found."));
        String reference = request.paymentReference().trim();
        if (payments.existsByPaymentReferenceIgnoreCase(reference)) {
            throw new ConflictException("Payment reference has already been recorded.");
        }
        BigDecimal paid = paidAmount(fee.getId());
        BigDecimal outstanding = fee.getTotalAmount().subtract(paid);
        if (request.amount().compareTo(outstanding) > 0) {
            throw new ConflictException("Payment cannot exceed the outstanding balance.");
        }
        if (outstanding.signum() <= 0) throw new ConflictException("This fee has no outstanding balance.");
        FeePayment payment = new FeePayment();
        payment.setStudentFee(fee);
        payment.setPaymentReference(reference);
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(Instant.now(clock));
        payment.setRecordedByUser(users.findById(access.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Current user was not found.")));
        payment.setRemarks(request.remarks() == null || request.remarks().isBlank() ? null : request.remarks().trim());
        FeePayment saved = payments.save(payment);
        BigDecimal newPaid = paid.add(saved.getAmount());
        fee.setStatus(newPaid.compareTo(fee.getTotalAmount()) >= 0
                ? FeeStatus.PAID : FeeStatus.PARTIALLY_PAID);
        return paymentResponse(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long id) {
        FeePayment payment = payments.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record was not found."));
        assertStudentAccess(payment.getStudentFee().getStudent().getId());
        return paymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentReceipt receipt(Long id) {
        FeePayment payment = payments.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record was not found."));
        assertStudentAccess(payment.getStudentFee().getStudent().getId());
        Student student = payment.getStudentFee().getStudent();
        return new PaymentReceipt(
                payment.getPaymentReference(), student.getUser().getFullName(), student.getEnrollmentNumber(),
                payment.getStudentFee().getFeeStructure().getTitle(), payment.getAmount(),
                payment.getPaymentMethod(), payment.getPaidAt(), payment.getPaymentReference(),
                payment.getRecordedByUser() == null ? null : payment.getRecordedByUser().getFullName()
        );
    }

    @Transactional(readOnly = true)
    public FeeReport report() {
        requireFinanceManager();
        List<StudentFee> fees = studentFees.findAll();
        Map<Long, List<FeePayment>> byFee = payments.findAll().stream()
                .filter(payment -> payment.getPaymentStatus() == PaymentStatus.SUCCESS)
                .collect(Collectors.groupingBy(payment -> payment.getStudentFee().getId()));
        BigDecimal assigned = BigDecimal.ZERO;
        BigDecimal collected = BigDecimal.ZERO;
        BigDecimal overdue = BigDecimal.ZERO;
        Map<Long, List<StudentFee>> byProgram = fees.stream()
                .collect(Collectors.groupingBy(fee -> fee.getFeeStructure().getProgram().getId()));
        List<ProgramCollection> collections = new ArrayList<>();
        for (StudentFee fee : fees) {
            BigDecimal feePaid = sumPayments(byFee.getOrDefault(fee.getId(), List.of()));
            BigDecimal balance = fee.getTotalAmount().subtract(feePaid).max(BigDecimal.ZERO);
            assigned = assigned.add(fee.getTotalAmount());
            collected = collected.add(feePaid);
            if (balance.signum() > 0 && fee.getDueDate().isBefore(LocalDate.now(clock))) overdue = overdue.add(balance);
        }
        for (List<StudentFee> programFees : byProgram.values()) {
            FeeStructure structure = programFees.get(0).getFeeStructure();
            BigDecimal programAssigned = programFees.stream().map(StudentFee::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal programCollected = programFees.stream()
                    .map(fee -> sumPayments(byFee.getOrDefault(fee.getId(), List.of())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            collections.add(new ProgramCollection(structure.getProgram().getId(), structure.getProgram().getName(),
                    programAssigned, programCollected, programAssigned.subtract(programCollected).max(BigDecimal.ZERO)));
        }
        collections.sort(java.util.Comparator.comparing(ProgramCollection::programName));
        BigDecimal pending = assigned.subtract(collected).max(BigDecimal.ZERO);
        return new FeeReport(assigned, collected, pending, overdue, collections);
    }

    private void applyStructure(FeeStructure structure, FeeStructureRequest request) {
        AcademicProgram program = programs.findById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program was not found."));
        AcademicYear year = years.findById(request.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year was not found."));
        if (request.semesterNumber() < 0 || request.semesterNumber() > program.getTotalSemesters()) {
            throw new ConflictException("Semester number is outside the selected program.");
        }
        if (request.amount().signum() < 0) throw new ConflictException("Fee amount cannot be negative.");
        if (request.dueDate().isBefore(year.getStartDate()) || request.dueDate().isAfter(year.getEndDate())) {
            throw new ConflictException("Fee due date must be within the selected academic year.");
        }
        String category = request.applicableStudentCategory().trim().toUpperCase();
        if (!category.equals("ALL")) {
            throw new ConflictException("Only the configured ALL student category is available.");
        }
        structure.setProgram(program);
        structure.setAcademicYear(year);
        structure.setSemesterNumber(request.semesterNumber());
        structure.setFeeCategory(request.feeCategory());
        structure.setTitle(request.title().trim());
        structure.setAmount(request.amount());
        structure.setDueDate(request.dueDate());
        structure.setApplicableStudentCategory(category);
        structure.setActive(request.active());
    }

    private void ensureNoDuplicateStructure(FeeStructure candidate, Long excludeId) {
        boolean duplicate = structures.findByProgramIdAndAcademicYearId(
                        candidate.getProgram().getId(), candidate.getAcademicYear().getId()).stream()
                .anyMatch(existing -> !existing.getId().equals(excludeId)
                        && existing.getSemesterNumber().equals(candidate.getSemesterNumber())
                        && existing.getFeeCategory() == candidate.getFeeCategory()
                        && existing.getApplicableStudentCategory().equalsIgnoreCase(
                        candidate.getApplicableStudentCategory()));
        if (duplicate) throw new ConflictException("A fee structure already exists for this program, year, semester, and category.");
    }

    private boolean eligibleForStructure(Student student, FeeStructure structure) {
        return student.getAcademicStatus() == StudentStatus.ACTIVE
                && student.getCurrentProgram().getId().equals(structure.getProgram().getId())
                && student.getCurrentSemester() != null
                && student.getCurrentSemester().getAcademicYear().getId().equals(structure.getAcademicYear().getId())
                && (structure.getSemesterNumber() == 0
                || student.getCurrentSemester().getSemesterNumber().equals(structure.getSemesterNumber()))
                && (structure.getApplicableStudentCategory().equalsIgnoreCase("ALL")
                || structure.getApplicableStudentCategory().equalsIgnoreCase(student.getStudentCategory()));
    }

    private StudentFeeResponse studentFeeResponse(StudentFee fee) {
        BigDecimal paid = paidAmount(fee.getId());
        BigDecimal balance = fee.getTotalAmount().subtract(paid).max(BigDecimal.ZERO);
        FeeStatus status = effectiveStatus(fee, paid, balance);
        return new StudentFeeResponse(
                fee.getId(), fee.getStudent().getId(), fee.getStudent().getUser().getFullName(),
                fee.getStudent().getEnrollmentNumber(), fee.getFeeStructure().getId(),
                fee.getFeeStructure().getTitle(), fee.getFeeStructure().getFeeCategory(),
                fee.getFeeStructure().getProgram().getName(), fee.getFeeStructure().getAcademicYear().getYearCode(),
                fee.getFeeStructure().getSemesterNumber(), fee.getTotalAmount(), paid, balance, fee.getDueDate(), status,
                payments.findByStudentFeeId(fee.getId()).stream().map(this::paymentResponse).toList()
        );
    }

    private PaymentResponse paymentResponse(FeePayment payment) {
        return new PaymentResponse(payment.getId(), payment.getPaymentReference(), payment.getAmount(),
                payment.getPaymentMethod(), payment.getPaymentStatus().name(), payment.getPaidAt(),
                payment.getRecordedByUser() == null ? null : payment.getRecordedByUser().getFullName());
    }

    private BigDecimal paidAmount(Long studentFeeId) {
        return sumPayments(payments.findByStudentFeeIdAndPaymentStatus(studentFeeId, PaymentStatus.SUCCESS));
    }

    private FeeStatus effectiveStatus(StudentFee fee) {
        BigDecimal paid = paidAmount(fee.getId());
        BigDecimal balance = fee.getTotalAmount().subtract(paid).max(BigDecimal.ZERO);
        return effectiveStatus(fee, paid, balance);
    }

    private FeeStatus effectiveStatus(StudentFee fee, BigDecimal paid, BigDecimal balance) {
        if (fee.getStatus() == FeeStatus.WAIVED) return FeeStatus.WAIVED;
        if (balance.signum() == 0) return FeeStatus.PAID;
        if (fee.getDueDate().isBefore(LocalDate.now(clock))) return FeeStatus.OVERDUE;
        return paid.signum() > 0 ? FeeStatus.PARTIALLY_PAID : FeeStatus.PENDING;
    }

    private BigDecimal sumPayments(List<FeePayment> values) {
        return values.stream().map(FeePayment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private FeeStructureResponse structureResponse(FeeStructure structure) {
        return new FeeStructureResponse(
                structure.getId(), structure.getProgram().getId(), structure.getProgram().getName(),
                structure.getAcademicYear().getId(), structure.getAcademicYear().getYearCode(),
                structure.getSemesterNumber(), structure.getFeeCategory(), structure.getTitle(),
                structure.getAmount(), structure.getDueDate(), structure.getApplicableStudentCategory(),
                structure.isActive()
        );
    }

    private Student requireStudent(Long id) {
        return students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student was not found."));
    }

    private void assertStudentAccess(Long studentId) {
        RoleName role = access.role();
        if (role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN || role == RoleName.ACCOUNTANT) return;
        if (role != RoleName.STUDENT) throw new ForbiddenOperationException("You do not have permission to view this fee record.");
        Student student = students.findByUserId(access.userId())
                .orElseThrow(() -> new ForbiddenOperationException("Student profile is not available."));
        if (!student.getId().equals(studentId)) {
            throw new ForbiddenOperationException("Students can only view their own fee records.");
        }
    }

    private void requireFinanceManager() {
        access.require(RoleName.SUPER_ADMIN, RoleName.COLLEGE_ADMIN, RoleName.ACCOUNTANT);
    }

    private <T> Page<T> pageOf(List<T> values, Pageable pageable) {
        int start = (int) Math.min(pageable.getOffset(), values.size());
        int end = Math.min(start + pageable.getPageSize(), values.size());
        return new org.springframework.data.domain.PageImpl<>(values.subList(start, end), pageable, values.size());
    }
}

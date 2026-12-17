package com.smartcampus.backend.fees.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.fees.dto.FeeDtos.*;
import com.smartcampus.backend.fees.entity.FeeStatus;
import com.smartcampus.backend.fees.service.FeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/fees")
public class FeeController {

    private final FeeService fees;

    public FeeController(FeeService fees) {
        this.fees = fees;
    }

    @GetMapping("/structures")
    public PagedResponse<FeeStructureResponse> structures(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Long academicYearId,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable
    ) {
        return fees.listStructures(active, programId, academicYearId, pageable);
    }

    @PostMapping("/structures")
    @ResponseStatus(HttpStatus.CREATED)
    public FeeStructureResponse createStructure(@Valid @RequestBody FeeStructureRequest request) {
        return fees.createStructure(request);
    }

    @GetMapping("/structures/{id}")
    public FeeStructureResponse getStructure(@PathVariable Long id) {
        return fees.getStructure(id);
    }

    @PutMapping("/structures/{id}")
    public FeeStructureResponse updateStructure(
            @PathVariable Long id,
            @Valid @RequestBody FeeStructureRequest request
    ) {
        return fees.updateStructure(id, request);
    }

    @PatchMapping("/structures/{id}/active")
    public FeeStructureResponse setStructureActive(@PathVariable Long id, @RequestParam boolean active) {
        return fees.setStructureActive(id, active);
    }

    @GetMapping("/lookups")
    public FeeLookups lookups() {
        return fees.lookups();
    }

    @GetMapping("/structures/{id}/eligible-students")
    public List<EligibleStudent> eligibleStudents(@PathVariable Long id) {
        return fees.eligibleStudents(id);
    }

    @GetMapping("/students")
    public PagedResponse<StudentFeeResponse> studentFees(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) FeeStatus status,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable
    ) {
        return fees.listStudentFees(studentId, status, pageable);
    }

    @GetMapping("/students/{studentId}")
    public List<StudentFeeResponse> statement(@PathVariable Long studentId) {
        return fees.studentStatement(studentId);
    }

    @PostMapping("/students/{studentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentFeeResponse assignFee(
            @PathVariable Long studentId,
            @Valid @RequestBody AssignFeeRequest request
    ) {
        return fees.assignFee(studentId, request);
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse payment(@Valid @RequestBody PaymentRequest request) {
        return fees.recordPayment(request);
    }

    @GetMapping("/payments/{id}")
    public PaymentResponse getPayment(@PathVariable Long id) {
        return fees.getPayment(id);
    }

    @GetMapping("/payments/{id}/receipt")
    public PaymentReceipt receipt(@PathVariable Long id) {
        return fees.receipt(id);
    }

    @GetMapping("/reports")
    public FeeReport report() {
        return fees.report();
    }
}

package com.smartcampus.backend.academic.service;

import com.smartcampus.backend.academic.dto.AcademicYearRequest;
import com.smartcampus.backend.academic.dto.AcademicYearResponse;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.AcademicYearStatus;
import com.smartcampus.backend.academic.mapper.AcademicMapper;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AcademicYearService {

    private final AcademicYearRepository academicYearRepository;
    private final AcademicMapper academicMapper;

    public AcademicYearService(
            AcademicYearRepository academicYearRepository,
            AcademicMapper academicMapper
    ) {
        this.academicYearRepository = academicYearRepository;
        this.academicMapper = academicMapper;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AcademicYearResponse> listAcademicYears(
            String search,
            AcademicYearStatus status,
            Pageable pageable
    ) {
        Specification<AcademicYear> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("yearCode")), pattern));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<AcademicYearResponse> page = academicYearRepository.findAll(spec, pageable)
                .map(academicMapper::toAcademicYearResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public AcademicYearResponse getAcademicYear(Long id) {
        AcademicYear year = academicYearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found with id: " + id));
        return academicMapper.toAcademicYearResponse(year);
    }

    @Transactional
    public AcademicYearResponse createAcademicYear(AcademicYearRequest request) {
        validateDates(request);
        String yearCode = request.yearCode().trim().toUpperCase();
        if (academicYearRepository.existsByYearCodeIgnoreCase(yearCode)) {
            throw new ConflictException("Academic year code already exists: " + yearCode);
        }

        boolean markCurrent = Boolean.TRUE.equals(request.current());
        if (markCurrent) {
            academicYearRepository.clearOtherCurrentFlags(null);
        }

        AcademicYear year = new AcademicYear();
        year.setYearCode(yearCode);
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
        year.setCurrent(markCurrent);
        year.setStatus(request.status());

        return academicMapper.toAcademicYearResponse(academicYearRepository.save(year));
    }

    @Transactional
    public AcademicYearResponse updateAcademicYear(Long id, AcademicYearRequest request) {
        validateDates(request);
        AcademicYear year = academicYearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found with id: " + id));

        String yearCode = request.yearCode().trim().toUpperCase();
        if (academicYearRepository.existsByYearCodeIgnoreCaseAndIdNot(yearCode, id)) {
            throw new ConflictException("Academic year code already exists: " + yearCode);
        }

        boolean markCurrent = Boolean.TRUE.equals(request.current());
        if (markCurrent) {
            academicYearRepository.clearOtherCurrentFlags(id);
        }

        year.setYearCode(yearCode);
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
        year.setCurrent(markCurrent);
        year.setStatus(request.status());

        return academicMapper.toAcademicYearResponse(academicYearRepository.save(year));
    }

    @Transactional
    public AcademicYearResponse markCurrent(Long id) {
        AcademicYear year = academicYearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found with id: " + id));
        academicYearRepository.clearOtherCurrentFlags(id);
        year.setCurrent(true);
        if (year.getStatus() == AcademicYearStatus.PLANNED) {
            year.setStatus(AcademicYearStatus.ACTIVE);
        }
        return academicMapper.toAcademicYearResponse(academicYearRepository.save(year));
    }

    private void validateDates(AcademicYearRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new IllegalArgumentException("Academic year end date must be after start date.");
        }
    }
}

package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
}

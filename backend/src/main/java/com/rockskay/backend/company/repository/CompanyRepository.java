package com.rockskay.backend.company.repository;

import com.rockskay.backend.company.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {
    Optional<Company> findByIdAndDeletedAtIsNull(UUID id);
    Page<Company> findByDeletedAtIsNull(Pageable pageable);
    Page<Company> findByDeletedAtIsNullAndNameContainingIgnoreCase(String name, Pageable pageable);
}

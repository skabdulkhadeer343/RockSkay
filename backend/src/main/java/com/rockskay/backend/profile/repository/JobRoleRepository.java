package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.JobRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobRoleRepository extends JpaRepository<JobRole, Long> {
    List<JobRole> findByIsActiveTrueAndNameContainingIgnoreCase(String query);
    List<JobRole> findByIsActiveTrue();
}

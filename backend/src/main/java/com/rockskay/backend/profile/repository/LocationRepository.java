package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LocationRepository extends JpaRepository<Location, Long> {
    List<Location> findByIsActiveTrueAndDisplayNameContainingIgnoreCase(String query);
    List<Location> findByIsActiveTrue();
}

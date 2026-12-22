package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    List<Skill> findByIsActiveTrueAndNameContainingIgnoreCase(String query);
    List<Skill> findByIsActiveTrue();
}

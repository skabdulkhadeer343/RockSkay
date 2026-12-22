package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.ResumeDownloadLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResumeDownloadLogRepository extends JpaRepository<ResumeDownloadLog, UUID> {
    List<ResumeDownloadLog> findByResume_IdOrderByDownloadedAtDesc(UUID resumeId);
}

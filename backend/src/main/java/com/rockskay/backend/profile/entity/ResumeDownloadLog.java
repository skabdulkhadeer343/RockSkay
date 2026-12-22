package com.rockskay.backend.profile.entity;

import com.rockskay.backend.common.entity.BaseUuidEntity;
import com.rockskay.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "resume_download_logs")
public class ResumeDownloadLog extends BaseUuidEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "downloaded_by_user_id", nullable = false)
    private User downloadedBy;

    @Builder.Default
    @Column(name = "downloaded_at", nullable = false, updatable = false)
    private Instant downloadedAt = Instant.now();
}

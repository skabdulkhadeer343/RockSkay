package com.rockskay.backend.company.entity;

import com.rockskay.backend.common.entity.SoftDeletableEntity;
import com.rockskay.backend.company.constants.CompanyMemberRole;
import com.rockskay.backend.company.constants.CompanyMemberStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a company page on RockSkay.
 * <p>
 * Created by a recruiter. Multiple users can be members via {@link CompanyMember}.
 * Soft-deletable.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "companies")
public class Company extends SoftDeletableEntity {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "website", length = 512)
    private String website;

    @Column(name = "industry", length = 100)
    private String industry;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "logo_url", length = 512)
    private String logoUrl;

    // =========================================================================
    // Relationships
    // =========================================================================

    @Builder.Default
    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<CompanyMember> members = new HashSet<>();
}

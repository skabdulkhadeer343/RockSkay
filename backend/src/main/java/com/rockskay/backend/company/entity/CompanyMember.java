package com.rockskay.backend.company.entity;

import com.rockskay.backend.common.entity.SoftDeletableEntity;
import com.rockskay.backend.company.constants.CompanyMemberRole;
import com.rockskay.backend.company.constants.CompanyMemberStatus;
import com.rockskay.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * Maps a user to a company with a role and lifecycle status.
 * <p>
 * member_role: OWNER, ADMIN, RECRUITER
 * status: PENDING → ACTIVE | REJECTED; ACTIVE → REMOVED
 * <p>
 * UNIQUE(company_id, user_id) — a user can only be a member of a company once.
 * Soft-deletable: deleted_at captures removal timestamp.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "company_members",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_company_members",
                columnNames = {"company_id", "user_id"}
        )
)
public class CompanyMember extends SoftDeletableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_role", nullable = false, length = 30)
    private CompanyMemberRole memberRole;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CompanyMemberStatus status = CompanyMemberStatus.PENDING;
}

package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "access",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_access_tenant_user", columnNames = {"tenant_id", "torn_user_id"})
    },
    indexes = {
        @Index(name = "idx_access_tenant", columnList = "tenant_id")
    })
public class AccessMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "torn_user_id", nullable = false)
    private Long tornUserId;

    /** Only COUNCIL or LEADERSHIP are ever stored. */
    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Role role;

    @Column(length = 100)
    private String name;

    @Column(name = "added_by")
    private Long addedBy;

    @Column(name = "added_at")
    private Instant addedAt;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long v) { this.tenantId = v; }

    public Long getTornUserId() { return tornUserId; }
    public void setTornUserId(Long v) { this.tornUserId = v; }

    public Role getRole() { return role; }
    public void setRole(Role v) { this.role = v; }

    public String getName() { return name; }
    public void setName(String v) { this.name = v; }

    public Long getAddedBy() { return addedBy; }
    public void setAddedBy(Long v) { this.addedBy = v; }

    public Instant getAddedAt() { return addedAt; }
    public void setAddedAt(Instant v) { this.addedAt = v; }
}

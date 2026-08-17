package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "access")
public class AccessMember {

    @Id
    @Column(name = "torn_user_id")
    private Long tornUserId;

    /** Only COUNCIL or LEADERSHIP are ever stored here. */
    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Role role;

    /** Filled in lazily the first time this member loads the script after being added. */
    @Column(length = 100)
    private String name;

    @Column(name = "added_by")
    private Long addedBy;

    @Column(name = "added_at")
    private Instant addedAt;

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

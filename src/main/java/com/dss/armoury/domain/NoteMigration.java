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

import java.time.Instant;

/**
 * A request to migrate all notes owned by one Torn user out of an origin tenant
 * into a destination tenant (both in the same family). Requested by the owner
 * (acting on the destination key), approved by an ORIGIN-tenant leader. On
 * approval the origin notes are copied to the destination and soft-released.
 * One record per origin tenant, since an owner's notes can span several.
 */
@Entity
@Table(name = "note_migration", indexes = {
        @Index(name = "idx_mig_origin_status", columnList = "origin_tenant_id, status"),
        @Index(name = "idx_mig_dest", columnList = "dest_tenant_id")
})
public class NoteMigration {

    public enum Status { PENDING, APPROVED, REVERSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The Torn user whose owned notes are moving (the owner). */
    @Column(name = "requester_id", nullable = false)
    private Long requesterId;

    @Column(name = "origin_tenant_id", nullable = false)
    private Long originTenantId;

    @Column(name = "dest_tenant_id", nullable = false)
    private Long destTenantId;

    /** How many notes this request covers (snapshot at request time). */
    @Column(name = "note_count", nullable = false)
    private int noteCount;

    @Enumerated(EnumType.STRING)
    @Column(length = 16, nullable = false)
    private Status status = Status.PENDING;

    /** The origin leader who approved/reversed. */
    @Column(name = "approver_id")
    private Long approverId;

    @Column(name = "requested_at")
    private Instant requestedAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }

    public Long getRequesterId() { return requesterId; }
    public void setRequesterId(Long v) { this.requesterId = v; }

    public Long getOriginTenantId() { return originTenantId; }
    public void setOriginTenantId(Long v) { this.originTenantId = v; }

    public Long getDestTenantId() { return destTenantId; }
    public void setDestTenantId(Long v) { this.destTenantId = v; }

    public int getNoteCount() { return noteCount; }
    public void setNoteCount(int v) { this.noteCount = v; }

    public Status getStatus() { return status; }
    public void setStatus(Status v) { this.status = v; }

    public Long getApproverId() { return approverId; }
    public void setApproverId(Long v) { this.approverId = v; }

    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant v) { this.requestedAt = v; }

    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant v) { this.decidedAt = v; }
}
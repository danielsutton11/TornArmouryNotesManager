package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "notes",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_note_tenant_key", columnNames = {"tenant_id", "item_key"})
        },
        indexes = {
                @Index(name = "idx_note_tenant", columnList = "tenant_id"),
                @Index(name = "idx_note_tenant_owner", columnList = "tenant_id, owner_id")
        })
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Which faction this note belongs to. */
    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    /** Opaque key from the client, e.g. "armouryid:12345". Unique within a tenant. */
    @Column(name = "item_key", length = 255, nullable = false)
    private String itemKey;

    @Column(length = 2000)
    private String note;

    @Column(length = 100)
    private String owner;

    /** Torn user ID of the owner, parsed from the client's picker. Null for
     *  faction-owned items (owner is a faction name, not a player) and for
     *  legacy rows saved before owner_id existed. Indexed for the trade-page
     *  owner match on the client. */
    @Column(name = "owner_id")
    private Long ownerId;

    @Column(length = 64)
    private String category;

    @Column(length = 32)
    private String colour;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    /** Soft-release marker for migration. When set, this note has been migrated
     *  to another family tenant (the value): it is kept for history/reversal but
     *  is NOT canonical — it is skipped by reads and family inheritance. Null for
     *  a live note. */
    @Column(name = "migrated_to_tenant_id")
    private Long migratedToTenantId;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long v) { this.tenantId = v; }

    public String getItemKey() { return itemKey; }
    public void setItemKey(String v) { this.itemKey = v; }

    public String getNote() { return note; }
    public void setNote(String v) { this.note = v; }

    public String getOwner() { return owner; }
    public void setOwner(String v) { this.owner = v; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long v) { this.ownerId = v; }

    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }

    public String getColour() { return colour; }
    public void setColour(String v) { this.colour = v; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant v) { this.updatedAt = v; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String v) { this.updatedBy = v; }

    public Long getMigratedToTenantId() { return migratedToTenantId; }
    public void setMigratedToTenantId(Long v) { this.migratedToTenantId = v; }

    /** A note is canonical (live) only when it hasn't been migrated away. */
    public boolean isLive() { return migratedToTenantId == null; }
}
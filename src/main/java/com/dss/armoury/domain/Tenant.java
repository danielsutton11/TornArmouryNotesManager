package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * One faction in the family. The armoury key each faction shares with its
 * members maps to exactly one tenant; all notes/access/audit are scoped to it.
 * The raw armoury key is never stored — only its SHA-256 hash.
 */
@Entity
@Table(name = "tenant", uniqueConstraints = {
        @UniqueConstraint(name = "uq_tenant_keyhash", columnNames = "armoury_key_hash")
}, indexes = {
        @jakarta.persistence.Index(name = "idx_tenant_family", columnList = "family_id")
})
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false)
    private String name;

    /** The Torn faction ID reads are gated to. */
    @Column(name = "faction_id", nullable = false)
    private Long factionId;

    /** Family grouping. Tenants sharing a family_id can read each other's notes
     *  (read-only, "loaned in from ...") via the uid-portable item key. Null =
     *  not in any family. Set by the master admin. */
    @Column(name = "family_id")
    private Long familyId;

    @Column(name = "armoury_key_hash", length = 64, nullable = false)
    private String armouryKeyHash;

    @Column(name = "created_at")
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }

    public String getName() { return name; }
    public void setName(String v) { this.name = v; }

    public Long getFactionId() { return factionId; }
    public void setFactionId(Long v) { this.factionId = v; }

    public Long getFamilyId() { return familyId; }
    public void setFamilyId(Long v) { this.familyId = v; }

    public String getArmouryKeyHash() { return armouryKeyHash; }
    public void setArmouryKeyHash(String v) { this.armouryKeyHash = v; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant v) { this.createdAt = v; }
}
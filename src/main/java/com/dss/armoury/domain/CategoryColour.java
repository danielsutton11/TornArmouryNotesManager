package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * A single faction's colour override for one shared category.
 *
 * The category taxonomy (which categories exist, their ids and labels) stays
 * defined centrally in {@code application.yml}; only the colour is per-tenant.
 * A missing row means "this tenant hasn't overridden that category" and the
 * YAML default colour is used.
 */
@Entity
@Table(name = "category_colour",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_catcolour_tenant_cat", columnNames = {"tenant_id", "category_id"})
        },
        indexes = {
                @Index(name = "idx_catcolour_tenant", columnList = "tenant_id")
        })
public class CategoryColour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    /** Matches an id from the shared taxonomy, e.g. "faction_owned". */
    @Column(name = "category_id", length = 64, nullable = false)
    private String categoryId;

    @Column(length = 32, nullable = false)
    private String colour;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long v) { this.tenantId = v; }

    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String v) { this.categoryId = v; }

    public String getColour() { return colour; }
    public void setColour(String v) { this.colour = v; }
}
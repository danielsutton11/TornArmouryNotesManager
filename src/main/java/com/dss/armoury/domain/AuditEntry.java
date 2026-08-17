package com.dss.armoury.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit", indexes = {
        @Index(name = "idx_audit_tenant", columnList = "tenant_id"),
        @Index(name = "idx_audit_item", columnList = "item_key"),
        @Index(name = "idx_audit_actor", columnList = "actor_id"),
        @Index(name = "idx_audit_at", columnList = "at")
})
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "at")
    private Instant at;

    @Column(name = "actor_id")
    private Long actorId;

    @Column(name = "actor_name", length = 100)
    private String actorName;

    @Column(length = 16)
    private String action;

    @Column(name = "item_key", length = 255)
    private String itemKey;

    @Column(name = "before_json", length = 4000)
    private String beforeJson;

    @Column(name = "after_json", length = 4000)
    private String afterJson;

    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long v) { this.tenantId = v; }

    public Instant getAt() { return at; }
    public void setAt(Instant v) { this.at = v; }

    public Long getActorId() { return actorId; }
    public void setActorId(Long v) { this.actorId = v; }

    public String getActorName() { return actorName; }
    public void setActorName(String v) { this.actorName = v; }

    public String getAction() { return action; }
    public void setAction(String v) { this.action = v; }

    public String getItemKey() { return itemKey; }
    public void setItemKey(String v) { this.itemKey = v; }

    public String getBeforeJson() { return beforeJson; }
    public void setBeforeJson(String v) { this.beforeJson = v; }

    public String getAfterJson() { return afterJson; }
    public void setAfterJson(String v) { this.afterJson = v; }
}

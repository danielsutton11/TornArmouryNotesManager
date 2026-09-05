package com.dss.armoury.service;

import com.dss.armoury.auth.Hashing;
import com.dss.armoury.domain.AccessMember;
import com.dss.armoury.domain.AccessRepository;
import com.dss.armoury.domain.AuditRepository;
import com.dss.armoury.domain.NoteRepository;
import com.dss.armoury.domain.Role;
import com.dss.armoury.domain.Tenant;
import com.dss.armoury.domain.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Service
public class TenantService {

    private final TenantRepository tenants;
    private final AccessRepository access;
    private final NoteRepository notes;
    private final AuditRepository audit;
    private final com.dss.armoury.domain.NoteMigrationRepository migrations;
    private final SecureRandom random = new SecureRandom();

    public TenantService(TenantRepository tenants, AccessRepository access,
                         NoteRepository notes, AuditRepository audit,
                         com.dss.armoury.domain.NoteMigrationRepository migrations) {
        this.tenants = tenants;
        this.access = access;
        this.notes = notes;
        this.audit = audit;
        this.migrations = migrations;
    }

    /** Result of creating/rotating: the raw key is returned exactly once. */
    public record NewKey(Tenant tenant, String armouryKey) {}

    @Transactional(readOnly = true)
    public Optional<Tenant> resolveByKey(String armouryKey) {
        if (armouryKey == null || armouryKey.isBlank()) return Optional.empty();
        return tenants.findByArmouryKeyHash(Hashing.sha256Hex(armouryKey));
    }

    @Transactional(readOnly = true)
    public List<Tenant> all() {
        return tenants.findAll();
    }

    @Transactional
    public NewKey create(String name, Long factionId) {
        String key = generateKey();
        Tenant t = new Tenant();
        t.setName(name);
        t.setFactionId(factionId);
        t.setArmouryKeyHash(Hashing.sha256Hex(key));
        t.setCreatedAt(Instant.now());
        return new NewKey(tenants.save(t), key);
    }

    @Transactional
    public Optional<NewKey> rotateKey(Long tenantId) {
        return tenants.findById(tenantId).map(t -> {
            String key = generateKey();
            t.setArmouryKeyHash(Hashing.sha256Hex(key));
            return new NewKey(tenants.save(t), key);
        });
    }

    /** Appoint (or promote) a member of a tenant to a role. Used to seed the first leader. */
    @Transactional
    public boolean setRole(Long tenantId, Long userId, Role role, Long actorId) {
        if (tenants.findById(tenantId).isEmpty()) return false;
        AccessMember m = access.findByTenantIdAndTornUserId(tenantId, userId)
                .orElseGet(AccessMember::new);
        m.setTenantId(tenantId);
        m.setTornUserId(userId);
        m.setRole(role);
        if (m.getAddedAt() == null) m.setAddedAt(Instant.now());
        if (m.getAddedBy() == null) m.setAddedBy(actorId);
        access.save(m);
        return true;
    }

    /** Assign a tenant to a family (null removes it). Master-admin only. */
    @Transactional
    public boolean setFamily(Long tenantId, Long familyId) {
        return tenants.findById(tenantId).map(t -> {
            t.setFamilyId(familyId);
            tenants.save(t);
            return true;
        }).orElse(false);
    }

    @Transactional
    public boolean delete(Long tenantId) {
        if (tenants.findById(tenantId).isEmpty()) return false;
        notes.deleteByTenantId(tenantId);
        access.deleteByTenantId(tenantId);
        audit.deleteByTenantId(tenantId);
        migrations.deleteByOriginTenantId(tenantId);
        migrations.deleteByDestTenantId(tenantId);
        tenants.deleteById(tenantId);
        return true;
    }

    private String generateKey() {
        byte[] b = new byte[32];
        random.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
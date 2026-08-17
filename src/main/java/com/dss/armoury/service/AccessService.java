package com.dss.armoury.service;

import com.dss.armoury.auth.TornIdentity;
import com.dss.armoury.domain.AccessMember;
import com.dss.armoury.domain.AccessRepository;
import com.dss.armoury.domain.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class AccessService {

    private final AccessRepository repo;

    public AccessService(AccessRepository repo) {
        this.repo = repo;
    }

    /**
     * Returns the caller's role within a tenant and, as a side effect, refreshes
     * their stored name — this is how "(pending)" rows become real names.
     */
    @Transactional
    public Role resolveRoleAndTouchName(Long tenantId, TornIdentity id) {
        AccessMember m = repo.findByTenantIdAndTornUserId(tenantId, id.userId()).orElse(null);
        if (m == null) return Role.READONLY;
        if (!Objects.equals(m.getName(), id.name())) {
            m.setName(id.name());
            repo.save(m);
        }
        return m.getRole();
    }

    @Transactional(readOnly = true)
    public List<AccessMember> byRole(Long tenantId, Role role) {
        return repo.findByTenantIdAndRole(tenantId, role);
    }

    @Transactional
    public void add(Long tenantId, Role role, long userId, Long actorId) {
        AccessMember m = repo.findByTenantIdAndTornUserId(tenantId, userId)
                .orElseGet(AccessMember::new);
        m.setTenantId(tenantId);
        m.setTornUserId(userId);
        m.setRole(role);
        if (m.getAddedAt() == null) m.setAddedAt(Instant.now());
        if (m.getAddedBy() == null) m.setAddedBy(actorId);
        repo.save(m);
    }

    @Transactional
    public void remove(Long tenantId, Role role, long userId) {
        repo.findByTenantIdAndTornUserId(tenantId, userId).ifPresent(m -> {
            if (m.getRole() == role) repo.delete(m);
        });
    }
}

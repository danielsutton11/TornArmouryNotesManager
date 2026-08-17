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
     * Returns the caller's role and, as a side effect, fills in / refreshes their
     * stored name — this is how "(pending)" rows become real names once a member
     * next loads the script.
     */
    @Transactional
    public Role resolveRoleAndTouchName(TornIdentity id) {
        AccessMember m = repo.findById(id.userId()).orElse(null);
        if (m == null) return Role.READONLY;
        if (!Objects.equals(m.getName(), id.name())) {
            m.setName(id.name());
            repo.save(m);
        }
        return m.getRole();
    }

    @Transactional(readOnly = true)
    public List<AccessMember> byRole(Role role) {
        return repo.findByRole(role);
    }

    @Transactional
    public void add(Role role, long userId, Long actorId) {
        AccessMember m = repo.findById(userId).orElseGet(AccessMember::new);
        m.setTornUserId(userId);
        m.setRole(role);
        if (m.getAddedAt() == null) m.setAddedAt(Instant.now());
        if (m.getAddedBy() == null) m.setAddedBy(actorId);
        // name stays null until that member next loads the script (shows "(pending)").
        repo.save(m);
    }

    @Transactional
    public void remove(Role role, long userId) {
        repo.findById(userId).ifPresent(m -> {
            // Only remove if they're actually in the list being edited.
            if (m.getRole() == role) repo.delete(m);
        });
    }
}

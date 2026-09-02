package com.dss.armoury.service;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.domain.AuditEntry;
import com.dss.armoury.domain.AuditRepository;
import com.dss.armoury.domain.Note;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class AuditService {

    private final AuditRepository repo;
    private final ObjectMapper mapper = new ObjectMapper();

    public AuditService(AuditRepository repo) {
        this.repo = repo;
    }

    public void record(Long tenantId, String action, String itemKey,
                       Note before, Note after, AuthContext actor) {
        AuditEntry e = new AuditEntry();
        e.setTenantId(tenantId);
        e.setAt(Instant.now());
        e.setActorId(actor.userId());
        e.setActorName(actor.actorLabel());
        e.setAction(action);
        e.setItemKey(itemKey);
        e.setBeforeJson(snapshot(before));
        e.setAfterJson(snapshot(after));
        repo.save(e);
    }

    public List<AuditEntry> query(Long tenantId, String itemKey, Long actorId, Instant since, int limit) {
        int capped = Math.min(Math.max(limit, 1), 500);
        return repo.search(
                tenantId,
                (itemKey == null || itemKey.isBlank()) ? null : itemKey,
                actorId,
                since,
                PageRequest.of(0, capped));
    }

    private String snapshot(Note n) {
        if (n == null) return null;
        ObjectNode o = mapper.createObjectNode();
        o.put("note", n.getNote());
        o.put("owner", n.getOwner());
        o.put("ownerId", n.getOwnerId());
        o.put("category", n.getCategory());
        o.put("colour", n.getColour());
        return o.toString();
    }
}
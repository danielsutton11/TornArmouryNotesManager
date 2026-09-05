package com.dss.armoury.service;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.config.ArmouryProperties.Category;
import com.dss.armoury.domain.Note;
import com.dss.armoury.domain.NoteRepository;
import com.dss.armoury.domain.Tenant;
import com.dss.armoury.domain.TenantRepository;
import com.dss.armoury.web.dto.Dtos.NoteDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class NotesService {

    private static final Pattern HEX = Pattern.compile("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$");
    private static final int MAX_NOTE = 1000;
    private static final int MAX_OWNER = 100;

    private final NoteRepository repo;
    private final CategoryService categories;
    private final AuditService audit;
    private final TenantRepository tenants;

    public NotesService(NoteRepository repo, CategoryService categories, AuditService audit,
                        TenantRepository tenants) {
        this.repo = repo;
        this.categories = categories;
        this.audit = audit;
        this.tenants = tenants;
    }

    // ---- family helpers ----

    /** The tenant ids that make up this tenant's family (empty if not in one). */
    private List<Long> familyTenantIds(Long familyId) {
        if (familyId == null) return List.of();
        return tenants.findByFamilyId(familyId).stream().map(Tenant::getId).toList();
    }

    /** Origin faction display name for an inherited note. */
    private String factionName(Long tenantId) {
        return tenants.findById(tenantId).map(Tenant::getName).orElse("another faction");
    }

    /** Pick the canonical inherited note when several family tenants have one.
     *  Origin-pinned: with a portable uid there is normally exactly one; if not,
     *  prefer the oldest note (the original author), stable by tenant id. */
    private Note pickCanonical(List<Note> candidates) {
        return candidates.stream()
                .min(Comparator.comparing((Note n) -> n.getUpdatedAt() == null ? Instant.EPOCH : n.getUpdatedAt())
                        .thenComparing(Note::getTenantId))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public NoteDto get(Long tenantId, String key) {
        // Own tenant's live note wins nothing here — family prevails: only when the
        // caller has NO own note do we fall through to the family. (A borrowing
        // faction cannot override an origin note; an origin faction reads its own.)
        Optional<Note> own = repo.findByTenantIdAndItemKey(tenantId, key)
                .filter(Note::isLive);
        if (own.isPresent()) return NoteDto.from(own.get());

        Long familyId = tenants.findById(tenantId).map(Tenant::getFamilyId).orElse(null);
        List<Long> fam = familyTenantIds(familyId);
        if (!fam.isEmpty()) {
            Note canon = pickCanonical(repo.findFamilyNotesForKey(key, fam, tenantId));
            if (canon != null) return NoteDto.inherited(canon, factionName(canon.getTenantId()));
        }
        return null;
    }

    @Transactional(readOnly = true)
    public Map<String, NoteDto> batchGet(Long tenantId, List<String> keys) {
        Map<String, NoteDto> out = new HashMap<>();
        if (keys == null || keys.isEmpty()) return out;

        // Own live notes first.
        for (Note n : repo.findByTenantIdAndItemKeyIn(tenantId, keys)) {
            if (n.isLive()) out.put(n.getItemKey(), NoteDto.from(n));
        }

        // Family fallback for keys the caller has no own note on.
        Long familyId = tenants.findById(tenantId).map(Tenant::getFamilyId).orElse(null);
        List<Long> fam = familyTenantIds(familyId);
        if (!fam.isEmpty()) {
            List<String> missing = keys.stream().filter(k -> !out.containsKey(k)).toList();
            if (!missing.isEmpty()) {
                Map<String, List<Note>> byKey = new HashMap<>();
                for (Note n : repo.findFamilyNotesForKeys(missing, fam, tenantId)) {
                    byKey.computeIfAbsent(n.getItemKey(), k -> new java.util.ArrayList<>()).add(n);
                }
                for (var e : byKey.entrySet()) {
                    Note canon = pickCanonical(e.getValue());
                    if (canon != null) out.put(e.getKey(), NoteDto.inherited(canon, factionName(canon.getTenantId())));
                }
            }
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<Note> search(Long tenantId, String owner, String category) {
        String o = (owner == null || owner.isBlank()) ? null : owner.trim();
        String c = (category == null || category.isBlank()) ? null : category.trim();
        return repo.search(tenantId, o, c);
    }

    private Note snapshotOf(Note n) {
        if (n == null) return null;
        Note copy = new Note();
        copy.setItemKey(n.getItemKey());
        copy.setNote(n.getNote());
        copy.setOwner(n.getOwner());
        copy.setOwnerId(n.getOwnerId());
        copy.setCategory(n.getCategory());
        copy.setColour(n.getColour());
        return copy;
    }

    @Transactional
    public void save(Long tenantId, String key, NoteDto dto, AuthContext actor) {
        Note existing = repo.findByTenantIdAndItemKey(tenantId, key).orElse(null);
        Note before = snapshotOf(existing);

        Note n = existing != null ? existing : new Note();
        n.setTenantId(tenantId);
        n.setItemKey(key);
        n.setNote(trimTo(dto.note(), MAX_NOTE));
        n.setOwner(trimTo(dto.owner(), MAX_OWNER));
        n.setOwnerId(validOwnerId(dto.ownerId()));

        Optional<Category> cat = categories.find(tenantId, dto.category());
        if (cat.isPresent()) {
            n.setCategory(cat.get().id());
            n.setColour(cat.get().colour());
        } else {
            n.setCategory(null);
            n.setColour(validHex(dto.colour()) ? dto.colour().trim() : null);
        }

        n.setUpdatedAt(Instant.now());
        n.setUpdatedBy(actor.actorLabel());
        repo.save(n);

        audit.record(tenantId, "SAVE", key, before, snapshotOf(n), actor);
    }

    @Transactional
    public void delete(Long tenantId, String key, AuthContext actor) {
        Note existing = repo.findByTenantIdAndItemKey(tenantId, key).orElse(null);
        if (existing == null) return;
        Note before = snapshotOf(existing);
        repo.delete(existing);
        audit.record(tenantId, "DELETE", key, before, null, actor);
    }

    private static String trimTo(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        return t.length() > max ? t.substring(0, max) : t;
    }

    private static boolean validHex(String s) {
        return s != null && HEX.matcher(s.trim()).matches();
    }

    /** Torn user IDs are positive; treat anything else (0, negative, null) as
     *  "no owner id" so a malformed client value never poisons the row. */
    private static Long validOwnerId(Long id) {
        return (id != null && id > 0) ? id : null;
    }
}
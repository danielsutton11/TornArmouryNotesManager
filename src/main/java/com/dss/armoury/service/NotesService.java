package com.dss.armoury.service;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.config.ArmouryProperties.Category;
import com.dss.armoury.domain.Note;
import com.dss.armoury.domain.NoteRepository;
import com.dss.armoury.web.dto.Dtos.NoteDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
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

    public NotesService(NoteRepository repo, CategoryService categories, AuditService audit) {
        this.repo = repo;
        this.categories = categories;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public NoteDto get(Long tenantId, String key) {
        return repo.findByTenantIdAndItemKey(tenantId, key).map(NoteDto::from).orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<String, NoteDto> batchGet(Long tenantId, List<String> keys) {
        Map<String, NoteDto> out = new HashMap<>();
        if (keys == null || keys.isEmpty()) return out;
        for (Note n : repo.findByTenantIdAndItemKeyIn(tenantId, keys)) {
            out.put(n.getItemKey(), NoteDto.from(n));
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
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
    public NoteDto get(String key) {
        return repo.findById(key).map(NoteDto::from).orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<String, NoteDto> batchGet(List<String> keys) {
        Map<String, NoteDto> out = new HashMap<>();
        if (keys == null || keys.isEmpty()) return out;
        for (Note n : repo.findByItemKeyIn(keys)) {
            out.put(n.getItemKey(), NoteDto.from(n));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<Note> search(String owner, String category) {
        String o = (owner == null || owner.isBlank()) ? null : owner.trim();
        String c = (category == null || category.isBlank()) ? null : category.trim();
        return repo.search(o, c);
    }

    /** Returns a detached copy for audit "before" snapshots. */
    private Note snapshotOf(Note n) {
        if (n == null) return null;
        Note copy = new Note();
        copy.setItemKey(n.getItemKey());
        copy.setNote(n.getNote());
        copy.setOwner(n.getOwner());
        copy.setCategory(n.getCategory());
        copy.setColour(n.getColour());
        return copy;
    }

    @Transactional
    public void save(String key, NoteDto dto, AuthContext actor) {
        Note existing = repo.findById(key).orElse(null);
        Note before = snapshotOf(existing);

        Note n = existing != null ? existing : new Note();
        n.setItemKey(key);
        n.setNote(trimTo(dto.note(), MAX_NOTE));
        n.setOwner(trimTo(dto.owner(), MAX_OWNER));

        // Category is authoritative over colour: a known category fixes the colour
        // for everyone; only a null category lets a free-form hex through.
        Optional<Category> cat = categories.find(dto.category());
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

        audit.record("SAVE", key, before, snapshotOf(n), actor);
    }

    @Transactional
    public void delete(String key, AuthContext actor) {
        Note existing = repo.findById(key).orElse(null);
        if (existing == null) return;
        Note before = snapshotOf(existing);
        repo.delete(existing);
        audit.record("DELETE", key, before, null, actor);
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
}

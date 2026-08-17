package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.domain.Note;
import com.dss.armoury.service.NotesService;
import com.dss.armoury.web.dto.Dtos.BatchGetRequest;
import com.dss.armoury.web.dto.Dtos.NoteDto;
import com.dss.armoury.web.dto.Dtos.SearchResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/torn-notes")
public class NotesController {

    private final NotesService notes;

    public NotesController(NotesService notes) {
        this.notes = notes;
    }

    // ---- reads: require faction membership when the gate is on ----

    @GetMapping("/{key}")
    public NoteDto get(@PathVariable String key, AuthContext auth) {
        requireMember(auth);
        NoteDto d = notes.get(key);
        // Match the original server: a missing note is an empty object (all null
        // fields), which the client reads the same as "no note".
        return d != null ? d : new NoteDto(null, null, null, null);
    }

    @PostMapping("/batch-get")
    public Map<String, NoteDto> batchGet(@RequestBody BatchGetRequest body, AuthContext auth) {
        requireMember(auth);
        return notes.batchGet(body == null ? null : body.keys());
    }

    /** Filter/report endpoint: e.g. /search?owner=Hoezey or /search?category=loaned_from */
    @GetMapping("/search")
    public List<SearchResult> search(@RequestParam(required = false) String owner,
                                     @RequestParam(required = false) String category,
                                     AuthContext auth) {
        requireMember(auth);
        return notes.search(owner, category).stream()
                .map(n -> new SearchResult(n.getItemKey(), NoteDto.from(n)))
                .toList();
    }

    // ---- writes: require council/leadership ----

    @PutMapping("/{key}")
    public ResponseEntity<Void> put(@PathVariable String key,
                                    @RequestBody NoteDto body,
                                    AuthContext auth) {
        requireWrite(auth);
        notes.save(key, body == null ? new NoteDto(null, null, null, null) : body, auth);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable String key, AuthContext auth) {
        requireWrite(auth);
        notes.delete(key, auth);
        return ResponseEntity.noContent().build();
    }

    private void requireMember(AuthContext auth) {
        if (auth == null || auth.factionBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a faction member");
        }
    }

    private void requireWrite(AuthContext auth) {
        if (auth == null || !auth.canWrite()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Write access required");
        }
    }
}

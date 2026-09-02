package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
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

    @GetMapping("/{key}")
    public NoteDto get(@PathVariable String key, AuthContext auth) {
        requireMember(auth);
        NoteDto d = notes.get(auth.tenantId(), key);
        return d != null ? d : new NoteDto(null, null, null, null, null);
    }

    @PostMapping("/batch-get")
    public Map<String, NoteDto> batchGet(@RequestBody BatchGetRequest body, AuthContext auth) {
        requireMember(auth);
        return notes.batchGet(auth.tenantId(), body == null ? null : body.keys());
    }

    @GetMapping("/search")
    public List<SearchResult> search(@RequestParam(required = false) String owner,
                                     @RequestParam(required = false) String category,
                                     AuthContext auth) {
        requireMember(auth);
        return notes.search(auth.tenantId(), owner, category).stream()
                .map(n -> new SearchResult(n.getItemKey(), NoteDto.from(n)))
                .toList();
    }

    @PutMapping("/{key}")
    public ResponseEntity<Void> put(@PathVariable String key,
                                    @RequestBody NoteDto body,
                                    AuthContext auth) {
        requireWrite(auth);
        notes.save(auth.tenantId(), key, body == null ? new NoteDto(null, null, null, null, null) : body, auth);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable String key, AuthContext auth) {
        requireWrite(auth);
        notes.delete(auth.tenantId(), key, auth);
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
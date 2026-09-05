package com.dss.armoury.web;

import com.dss.armoury.domain.Role;
import com.dss.armoury.service.TenantService;
import com.dss.armoury.web.dto.Dtos.KeyResponse;
import com.dss.armoury.web.dto.Dtos.TenantCreateRequest;
import com.dss.armoury.web.dto.Dtos.TenantCreated;
import com.dss.armoury.web.dto.Dtos.TenantView;
import com.dss.armoury.web.dto.Dtos.UserIdRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Family administration. Guarded by AdminInterceptor (X-Admin-Key == ADMIN_KEY).
 * Lets you add a faction, get its armoury key once, and appoint its first leader.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final TenantService tenants;

    public AdminController(TenantService tenants) {
        this.tenants = tenants;
    }

    @GetMapping("/tenants")
    public List<TenantView> list() {
        return tenants.all().stream().map(TenantView::from).toList();
    }

    @PostMapping("/tenants")
    public TenantCreated create(@RequestBody TenantCreateRequest body) {
        if (body == null || body.name() == null || body.name().isBlank()
                || body.factionId() == null || body.factionId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name and factionId are required");
        }
        TenantService.NewKey created = tenants.create(body.name().trim(), body.factionId());
        return new TenantCreated(
                created.tenant().getId(),
                created.tenant().getName(),
                created.tenant().getFactionId(),
                created.armouryKey());
    }

    @PostMapping("/tenants/{id}/rotate-key")
    public KeyResponse rotate(@PathVariable Long id) {
        return tenants.rotateKey(id)
                .map(k -> new KeyResponse(k.tenant().getId(), k.armouryKey()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such tenant"));
    }

    /** Seed (or promote) a faction's first leadership member. */
    @PostMapping("/tenants/{id}/leaders")
    public ResponseEntity<Void> addLeader(@PathVariable Long id, @RequestBody UserIdRequest body) {
        if (body == null || body.userId() == null || body.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid userId is required");
        }
        boolean ok = tenants.setRole(id, body.userId(), Role.LEADERSHIP, null);
        if (!ok) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such tenant");
        return ResponseEntity.noContent().build();
    }

    /** Assign a tenant to a family (null familyId removes it). Tenants sharing a
     *  familyId can read each other's notes read-only. */
    @PostMapping("/tenants/{id}/family")
    public ResponseEntity<Void> setFamily(@PathVariable Long id,
                                          @RequestBody com.dss.armoury.web.dto.Dtos.FamilyAssignRequest body) {
        boolean ok = tenants.setFamily(id, body == null ? null : body.familyId());
        if (!ok) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such tenant");
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/tenants/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!tenants.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such tenant");
        }
        return ResponseEntity.noContent().build();
    }
}
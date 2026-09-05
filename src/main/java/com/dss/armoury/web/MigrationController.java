package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.domain.NoteMigration;
import com.dss.armoury.domain.Role;
import com.dss.armoury.service.MigrationService;
import com.dss.armoury.web.dto.Dtos.MigrationRequestResult;
import com.dss.armoury.web.dto.Dtos.MigrationView;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Owner-scoped note migration between family tenants.
 * - POST /api/migrations                : the owner (on their new faction's key)
 *   requests to pull all their owned notes across the family into this tenant.
 *   No write access here is required to request.
 * - GET  /api/migrations/pending        : an ORIGIN-tenant leader sees requests to
 *   move notes out of their store.
 * - POST /api/migrations/{id}/approve   : an ORIGIN-tenant leader approves.
 * - POST /api/migrations/{id}/reverse   : an ORIGIN-tenant leader undoes it.
 */
@RestController
@RequestMapping("/api/migrations")
public class MigrationController {

    private final MigrationService migrations;

    public MigrationController(MigrationService migrations) {
        this.migrations = migrations;
    }

    @PostMapping
    public MigrationRequestResult request(AuthContext auth) {
        requireMember(auth);   // must be identified so we know whose notes to move
        try {
            MigrationService.RequestResult r = migrations.request(auth.tenantId(), auth);
            return new MigrationRequestResult(
                    r.totalNotes(),
                    r.pending().stream().map(migrations::toView).toList());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @GetMapping("/pending")
    public List<MigrationView> pending(AuthContext auth) {
        requireLeadership(auth);
        return migrations.pendingForOrigin(auth.tenantId()).stream()
                .map(migrations::toView).toList();
    }

    @PostMapping("/{id}/approve")
    public MigrationView approve(@PathVariable Long id, AuthContext auth) {
        requireLeadership(auth);
        NoteMigration m = load(id);
        requireOrigin(auth, m);
        try {
            return migrations.toView(migrations.approve(id, auth));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @PostMapping("/{id}/reverse")
    public MigrationView reverse(@PathVariable Long id, AuthContext auth) {
        requireLeadership(auth);
        NoteMigration m = load(id);
        requireOrigin(auth, m);
        try {
            return migrations.toView(migrations.reverse(id, auth));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private NoteMigration load(Long id) {
        return migrations.find(id).orElse(null);
    }

    // --- guards ---

    private void requireMember(AuthContext auth) {
        if (auth == null || auth.factionBlocked() || auth.userId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a faction member");
        }
    }

    private void requireLeadership(AuthContext auth) {
        if (auth == null || auth.role() != Role.LEADERSHIP) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Leadership access required");
        }
    }

    /** The approver/reverser must be a leader of the migration's ORIGIN tenant. */
    private void requireOrigin(AuthContext auth, NoteMigration m) {
        if (m == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such migration");
        if (!auth.tenantId().equals(m.getOriginTenantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only a leader of the origin faction can decide this migration");
        }
    }
}
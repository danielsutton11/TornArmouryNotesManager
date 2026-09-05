package com.dss.armoury.service;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.domain.Note;
import com.dss.armoury.domain.NoteMigration;
import com.dss.armoury.domain.NoteMigration.Status;
import com.dss.armoury.domain.NoteMigrationRepository;
import com.dss.armoury.domain.NoteRepository;
import com.dss.armoury.domain.Tenant;
import com.dss.armoury.domain.TenantRepository;
import com.dss.armoury.web.dto.Dtos.MigrationView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Owner-scoped note migration between tenants in the same family.
 * - request: the owner (on the destination key) asks to pull all notes across the
 *   family where owner_id == them into the destination. No write access in the
 *   destination is required to request. One PENDING record per origin tenant.
 * - approve: an ORIGIN-tenant leader approves; the origin's live owned notes are
 *   copied into the destination (new canonical) and the origin rows soft-released.
 * - reverse: undo — clear the soft-release on the origin rows and remove the copies
 *   that were created in the destination.
 */
@Service
public class MigrationService {

    private final NoteRepository notes;
    private final NoteMigrationRepository migrations;
    private final TenantRepository tenants;
    private final AuditService audit;

    public MigrationService(NoteRepository notes, NoteMigrationRepository migrations,
                            TenantRepository tenants, AuditService audit) {
        this.notes = notes;
        this.migrations = migrations;
        this.tenants = tenants;
        this.audit = audit;
    }

    public record RequestResult(int totalNotes, List<NoteMigration> pending) {}

    private List<Long> familyTenantIds(Long familyId) {
        if (familyId == null) return List.of();
        return tenants.findByFamilyId(familyId).stream().map(Tenant::getId).toList();
    }

    private String factionName(Long tenantId) {
        return tenants.findById(tenantId).map(Tenant::getName).orElse("faction " + tenantId);
    }

    public MigrationView toView(NoteMigration m) {
        return new MigrationView(
                m.getId(), m.getOriginTenantId(), factionName(m.getOriginTenantId()),
                m.getDestTenantId(), factionName(m.getDestTenantId()),
                m.getRequesterId(), m.getNoteCount(), m.getStatus().name(),
                m.getRequestedAt() == null ? null : m.getRequestedAt().toString(),
                m.getApproverId(),
                m.getDecidedAt() == null ? null : m.getDecidedAt().toString());
    }

    /**
     * Requester = the caller (owner) on the destination tenant. Finds all live
     * notes across the family owned by them (excluding ones already in the
     * destination), groups by origin tenant, and creates one PENDING per origin.
     */
    @Transactional
    public RequestResult request(Long destTenantId, AuthContext caller) {
        Long ownerId = caller.userId();
        if (ownerId == null) throw new IllegalStateException("Could not identify the requesting user");

        Long familyId = tenants.findById(destTenantId).map(Tenant::getFamilyId).orElse(null);
        List<Long> fam = familyTenantIds(familyId);
        if (fam.isEmpty()) throw new IllegalStateException("This faction is not part of a family");

        List<Note> owned = notes.findLiveOwnedInFamily(ownerId, fam, destTenantId);
        Map<Long, List<Note>> byOrigin = owned.stream().collect(Collectors.groupingBy(Note::getTenantId));

        List<NoteMigration> created = new ArrayList<>();
        int total = 0;
        for (var e : byOrigin.entrySet()) {
            NoteMigration m = new NoteMigration();
            m.setRequesterId(ownerId);
            m.setOriginTenantId(e.getKey());
            m.setDestTenantId(destTenantId);
            m.setNoteCount(e.getValue().size());
            m.setStatus(Status.PENDING);
            m.setRequestedAt(Instant.now());
            created.add(migrations.save(m));
            total += e.getValue().size();
        }
        return new RequestResult(total, created);
    }

    @Transactional(readOnly = true)
    public List<NoteMigration> pendingForOrigin(Long originTenantId) {
        return migrations.findByOriginTenantIdAndStatus(originTenantId, Status.PENDING);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<NoteMigration> find(Long id) {
        return migrations.findById(id);
    }

    /**
     * Approve a pending migration. Must be called by a leader of the ORIGIN tenant
     * (enforced in the controller). Copies each live owned note from origin into
     * the destination (creating or overwriting the dest note for that key) and
     * soft-releases the origin row.
     */
    @Transactional
    public NoteMigration approve(Long migrationId, AuthContext approver) {
        NoteMigration m = migrations.findById(migrationId)
                .orElseThrow(() -> new IllegalArgumentException("No such migration"));
        if (m.getStatus() != Status.PENDING) throw new IllegalStateException("Migration is not pending");

        List<Note> owned = notes.findLiveOwnedInFamily(
                m.getRequesterId(), List.of(m.getOriginTenantId()), m.getDestTenantId());

        for (Note src : owned) {
            // Upsert the destination note for this key from the origin's values.
            Note dest = notes.findByTenantIdAndItemKey(m.getDestTenantId(), src.getItemKey())
                    .orElseGet(Note::new);
            dest.setTenantId(m.getDestTenantId());
            dest.setItemKey(src.getItemKey());
            dest.setNote(src.getNote());
            dest.setOwner(src.getOwner());
            dest.setOwnerId(src.getOwnerId());
            dest.setCategory(src.getCategory());
            dest.setColour(src.getColour());
            dest.setUpdatedAt(Instant.now());
            dest.setUpdatedBy(approver.actorLabel());
            dest.setMigratedToTenantId(null);   // destination copy is live/canonical
            notes.save(dest);

            // Soft-release the origin row (kept for history/reversal, not canonical).
            src.setMigratedToTenantId(m.getDestTenantId());
            src.setUpdatedAt(Instant.now());
            notes.save(src);

            audit.record(m.getOriginTenantId(), "MIGRATE_OUT", src.getItemKey(), null, null, approver);
            audit.record(m.getDestTenantId(), "MIGRATE_IN", src.getItemKey(), null, null, approver);
        }

        m.setStatus(Status.APPROVED);
        m.setApproverId(approver.userId());
        m.setDecidedAt(Instant.now());
        return migrations.save(m);
    }

    /**
     * Reverse an approved migration: clear the soft-release on the origin rows and
     * delete the destination copies that were created for those keys. Must be
     * called by a leader of the ORIGIN tenant.
     */
    @Transactional
    public NoteMigration reverse(Long migrationId, AuthContext actor) {
        NoteMigration m = migrations.findById(migrationId)
                .orElseThrow(() -> new IllegalArgumentException("No such migration"));
        if (m.getStatus() != Status.APPROVED) throw new IllegalStateException("Migration is not approved");

        // Origin rows that were released to the destination for this requester.
        List<Note> released = notes.findAll().stream()
                .filter(n -> m.getOriginTenantId().equals(n.getTenantId())
                        && m.getDestTenantId().equals(n.getMigratedToTenantId())
                        && m.getRequesterId().equals(n.getOwnerId()))
                .toList();

        for (Note src : released) {
            // Remove the destination copy for this key (if it still matches).
            notes.findByTenantIdAndItemKey(m.getDestTenantId(), src.getItemKey())
                    .filter(d -> m.getRequesterId().equals(d.getOwnerId()))
                    .ifPresent(d -> {
                        audit.record(m.getDestTenantId(), "MIGRATE_REVERSE", d.getItemKey(), null, null, actor);
                        notes.delete(d);
                    });
            // Restore the origin row to canonical.
            src.setMigratedToTenantId(null);
            src.setUpdatedAt(Instant.now());
            notes.save(src);
            audit.record(m.getOriginTenantId(), "MIGRATE_RESTORE", src.getItemKey(), null, null, actor);
        }

        m.setStatus(Status.REVERSED);
        m.setApproverId(actor.userId());
        m.setDecidedAt(Instant.now());
        return migrations.save(m);
    }
}
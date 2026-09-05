package com.dss.armoury.web.dto;

import com.dss.armoury.domain.AuditEntry;
import com.dss.armoury.domain.Note;
import com.dss.armoury.domain.Tenant;

import java.util.List;

/** Container for the small record DTOs used by the controllers. */
public final class Dtos {

    private Dtos() {}

    // ---- notes / access (client-facing) ----

    public record NoteDto(String note, String colour, String owner, Long ownerId, String category,
                          boolean inherited, String sourceFaction) {
        /** A note from the caller's own tenant (editable). */
        public static NoteDto from(Note n) {
            return new NoteDto(n.getNote(), n.getColour(), n.getOwner(), n.getOwnerId(), n.getCategory(),
                    false, null);
        }
        /** A note inherited read-only from a sibling family tenant. */
        public static NoteDto inherited(Note n, String sourceFaction) {
            return new NoteDto(n.getNote(), n.getColour(), n.getOwner(), n.getOwnerId(), n.getCategory(),
                    true, sourceFaction);
        }
        /** An empty placeholder (no note found). */
        public static NoteDto empty() {
            return new NoteDto(null, null, null, null, null, false, null);
        }
    }

    public record AccessCheckResponse(String role, boolean canWrite, Long userId, String name) {}

    public record BatchGetRequest(List<String> keys) {}

    public record CategoryDto(String id, String label, String colour) {}

    /** Body for PUT /api/categories/{id} — blank colour reverts to default. */
    public record CategoryColourUpdate(String colour) {}

    public record Member(long id, String name) {}

    public record CouncilResponse(List<Member> leadership, List<Member> council) {}

    public record UserIdRequest(Long userId) {}

    public record SearchResult(String key, NoteDto note) {}

    public record AuditDto(long id, String at, Long actorId, String actorName,
                           String action, String itemKey, String before, String after) {
        public static AuditDto from(AuditEntry e) {
            return new AuditDto(
                    e.getId(),
                    e.getAt() == null ? null : e.getAt().toString(),
                    e.getActorId(),
                    e.getActorName(),
                    e.getAction(),
                    e.getItemKey(),
                    e.getBeforeJson(),
                    e.getAfterJson());
        }
    }

    // ---- admin / tenant management ----

    public record TenantCreateRequest(String name, Long factionId) {}

    public record TenantView(long id, String name, long factionId, Long familyId, String createdAt) {
        public static TenantView from(Tenant t) {
            return new TenantView(
                    t.getId(), t.getName(), t.getFactionId(), t.getFamilyId(),
                    t.getCreatedAt() == null ? null : t.getCreatedAt().toString());
        }
    }

    /** Returned once on create — includes the raw armoury key. Store it safely. */
    public record TenantCreated(long id, String name, long factionId, String armouryKey) {}

    public record KeyResponse(long tenantId, String armouryKey) {}

    /** Body for assigning a tenant to a family (null familyId removes it). */
    public record FamilyAssignRequest(Long familyId) {}

    // ---- migration (member-facing) ----

    /** Result of requesting a migration: one pending record per origin tenant. */
    public record MigrationRequestResult(int totalNotes, List<MigrationView> pending) {}

    public record MigrationView(long id, long originTenantId, String originFaction,
                                long destTenantId, String destFaction,
                                long requesterId, int noteCount, String status,
                                String requestedAt, Long approverId, String decidedAt) {}
}
package com.dss.armoury.web.dto;

import com.dss.armoury.domain.AuditEntry;
import com.dss.armoury.domain.Note;

import java.util.List;

/** Container for the small record DTOs used by the controllers. */
public final class Dtos {

    private Dtos() {}

    /** Shape the client reads/writes for a single note. */
    public record NoteDto(String note, String colour, String owner, String category) {
        public static NoteDto from(Note n) {
            return new NoteDto(n.getNote(), n.getColour(), n.getOwner(), n.getCategory());
        }
    }

    public record AccessCheckResponse(String role, boolean canWrite, Long userId, String name) {}

    public record BatchGetRequest(List<String> keys) {}

    public record CategoryDto(String id, String label, String colour) {}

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
}

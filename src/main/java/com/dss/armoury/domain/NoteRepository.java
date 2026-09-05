package com.dss.armoury.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    Optional<Note> findByTenantIdAndItemKey(Long tenantId, String itemKey);

    List<Note> findByTenantIdAndItemKeyIn(Long tenantId, Collection<String> keys);

    void deleteByTenantId(Long tenantId);

    // ---- Family inheritance (read-through to sibling tenants) ----
    // Live (non-migrated) notes for one key across a set of tenants (the family),
    // excluding the caller's own tenant. Used when the caller has no own note.
    @Query("""
        select n from Note n
        where n.itemKey = :key
          and n.migratedToTenantId is null
          and n.tenantId in :familyTenantIds
          and n.tenantId <> :selfTenantId
        """)
    List<Note> findFamilyNotesForKey(@Param("key") String key,
                                     @Param("familyTenantIds") Collection<Long> familyTenantIds,
                                     @Param("selfTenantId") Long selfTenantId);

    @Query("""
        select n from Note n
        where n.itemKey in :keys
          and n.migratedToTenantId is null
          and n.tenantId in :familyTenantIds
          and n.tenantId <> :selfTenantId
        """)
    List<Note> findFamilyNotesForKeys(@Param("keys") Collection<String> keys,
                                      @Param("familyTenantIds") Collection<Long> familyTenantIds,
                                      @Param("selfTenantId") Long selfTenantId);

    // ---- Migration (owner-scoped, across the family, excluding the destination) ----
    // Live notes anywhere in the family owned by a given Torn user, that don't
    // already live in the destination tenant.
    @Query("""
        select n from Note n
        where n.ownerId = :ownerId
          and n.migratedToTenantId is null
          and n.tenantId in :familyTenantIds
          and n.tenantId <> :destTenantId
        """)
    List<Note> findLiveOwnedInFamily(@Param("ownerId") Long ownerId,
                                     @Param("familyTenantIds") Collection<Long> familyTenantIds,
                                     @Param("destTenantId") Long destTenantId);

    // Rows that were soft-released from one origin tenant to one destination tenant
    // for a given owner — used to reverse a migration without scanning all notes.
    List<Note> findByTenantIdAndMigratedToTenantIdAndOwnerId(Long tenantId,
                                                             Long migratedToTenantId,
                                                             Long ownerId);

    @Query("""
        select n from Note n
        where n.tenantId = :tenantId
          and (:owner is null or lower(n.owner) like lower(concat('%', :owner, '%')))
          and (:category is null or n.category = :category)
        order by n.owner asc, n.itemKey asc
        """)
    List<Note> search(@Param("tenantId") Long tenantId,
                      @Param("owner") String owner,
                      @Param("category") String category);
}
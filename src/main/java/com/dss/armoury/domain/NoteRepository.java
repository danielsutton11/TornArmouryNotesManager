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

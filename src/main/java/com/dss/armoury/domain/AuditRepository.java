package com.dss.armoury.domain;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AuditRepository extends JpaRepository<AuditEntry, Long> {

    void deleteByTenantId(Long tenantId);

    @Query("""
        select a from AuditEntry a
        where a.tenantId = :tenantId
          and (:itemKey is null or a.itemKey = :itemKey)
          and (:actorId is null or a.actorId = :actorId)
          and (:since   is null or a.at >= :since)
        order by a.at desc
        """)
    List<AuditEntry> search(@Param("tenantId") Long tenantId,
                            @Param("itemKey") String itemKey,
                            @Param("actorId") Long actorId,
                            @Param("since") Instant since,
                            Pageable pageable);
}

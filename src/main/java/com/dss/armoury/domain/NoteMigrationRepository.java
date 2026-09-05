package com.dss.armoury.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteMigrationRepository extends JpaRepository<NoteMigration, Long> {

    List<NoteMigration> findByOriginTenantIdAndStatus(Long originTenantId, NoteMigration.Status status);

    List<NoteMigration> findByRequesterId(Long requesterId);

    void deleteByOriginTenantId(Long originTenantId);

    void deleteByDestTenantId(Long destTenantId);
}
package com.dss.armoury.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccessRepository extends JpaRepository<AccessMember, Long> {
    Optional<AccessMember> findByTenantIdAndTornUserId(Long tenantId, Long tornUserId);
    List<AccessMember> findByTenantIdAndRole(Long tenantId, Role role);
    List<AccessMember> findByTenantId(Long tenantId);
    void deleteByTenantId(Long tenantId);
}

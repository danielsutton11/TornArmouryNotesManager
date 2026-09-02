package com.dss.armoury.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryColourRepository extends JpaRepository<CategoryColour, Long> {

    List<CategoryColour> findByTenantId(Long tenantId);

    Optional<CategoryColour> findByTenantIdAndCategoryId(Long tenantId, String categoryId);

    void deleteByTenantId(Long tenantId);
}
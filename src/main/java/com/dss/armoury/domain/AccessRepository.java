package com.dss.armoury.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccessRepository extends JpaRepository<AccessMember, Long> {
    List<AccessMember> findByRole(Role role);
}

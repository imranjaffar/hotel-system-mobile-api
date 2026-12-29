package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.RolePermissionEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface RolePermissionRepository
        extends JpaRepository<RolePermissionEntity, Long> {

    List<RolePermissionEntity>
    findByRoleNameOrderByPositionAsc(String roleName);

    @Transactional
    void deleteByRoleName(String roleName);

    @Transactional
    void deleteByRoleNameIn(List<String> roleNames);
}
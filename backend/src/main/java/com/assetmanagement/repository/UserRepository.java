package com.assetmanagement.repository;

import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    boolean existsByRole(Role role);
    boolean existsByRoleAndIdNot(Role role, Long id);

    boolean existsByRoleAndBaseId(Role role, Long baseId);
    boolean existsByRoleAndBaseIdAndIdNot(Role role, Long baseId, Long id);

    List<User> findByBaseIdAndActiveTrueOrderByFullNameAsc(Long baseId);
    List<User> findByActiveTrueOrderByFullNameAsc();
}

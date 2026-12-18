package com.sample.repos;

import com.sample.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findAllByOrderByCreatedAtDesc();
    long countByActiveTrue();

    @Query("SELECT COUNT(u) FROM User u WHERE CONCAT(',', u.role, ',') LIKE CONCAT('%,', :roleName, ',%')")
    long countByAnyRoleName(@Param("roleName") String roleName);
}

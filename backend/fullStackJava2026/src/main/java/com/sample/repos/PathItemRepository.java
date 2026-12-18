package com.sample.repos;

import com.sample.entity.PathItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PathItemRepository extends JpaRepository<PathItem, Long> {
    boolean existsByResourceId(Long resourceId);
}

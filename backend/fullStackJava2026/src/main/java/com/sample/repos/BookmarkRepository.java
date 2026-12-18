package com.sample.repos;

import com.sample.entity.Bookmark;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    @EntityGraph(attributePaths = {"resource", "resource.variants", "resource.createdBy"})
    List<Bookmark> findByUserIdOrderByCreatedAtDesc(int userId);

    Optional<Bookmark> findByUserIdAndResourceId(int userId, Long resourceId);

    boolean existsByUserIdAndResourceId(int userId, Long resourceId);

    void deleteByUserIdAndResourceId(int userId, Long resourceId);
}

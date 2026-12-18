package com.sample.repos;

import com.sample.entity.ResourceLanguageVariant;
import com.sample.entity.ResourceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResourceLanguageVariantRepository extends JpaRepository<ResourceLanguageVariant, Long> {

    @Query("SELECT v.languageCode, COUNT(v) FROM ResourceLanguageVariant v WHERE v.resource.status = :status GROUP BY v.languageCode ORDER BY COUNT(v) DESC")
    List<Object[]> countVariantsByLanguageForStatus(@Param("status") ResourceStatus status);

    @Query("SELECT v.format, COUNT(v) FROM ResourceLanguageVariant v WHERE v.resource.status = :status GROUP BY v.format ORDER BY COUNT(v) DESC")
    List<Object[]> countVariantsByFormatForStatus(@Param("status") ResourceStatus status);

    @Query("SELECT COUNT(v) FROM ResourceLanguageVariant v WHERE v.resource.status = :status")
    long countByResourceStatus(@Param("status") ResourceStatus status);

    @Query("SELECT COUNT(v) FROM ResourceLanguageVariant v WHERE v.resource.status = :status AND v.fileSizeMb <= :maxMb")
    long countLowBandwidthVariants(@Param("status") ResourceStatus status, @Param("maxMb") double maxMb);

    @Query("SELECT COUNT(DISTINCT v.resource.id) FROM ResourceLanguageVariant v WHERE v.resource.status = :status AND v.fileSizeMb <= :maxMb")
    long countLowBandwidthResources(@Param("status") ResourceStatus status, @Param("maxMb") double maxMb);
}

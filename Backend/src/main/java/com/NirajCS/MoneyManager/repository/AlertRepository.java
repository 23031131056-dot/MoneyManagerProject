package com.NirajCS.MoneyManager.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.NirajCS.MoneyManager.entity.AlertEntity;

public interface AlertRepository extends JpaRepository<AlertEntity, Long> {

    // Find alerts by profile and read status, ordered by creation date
    List<AlertEntity> findByProfileIdAndIsReadOrderByCreatedAtDesc(Long profileId, Boolean isRead);

    // Find alerts by profile and severity
    List<AlertEntity> findByProfileIdAndSeverityOrderByCreatedAtDesc(Long profileId, String severity);

    // Count unread alerts for a profile
    Long countByProfileIdAndIsRead(Long profileId, Boolean isRead);

    // Get top 10 recent alerts for a profile
    @Query("SELECT a FROM AlertEntity a WHERE a.profile.id = :profileId ORDER BY a.createdAt DESC LIMIT 10")
    List<AlertEntity> findTop10ByProfileIdOrderByCreatedAtDesc(@Param("profileId") Long profileId);

    // Find all alerts for a profile
    List<AlertEntity> findByProfileIdOrderByCreatedAtDesc(Long profileId);

    // Find alerts by profile and category
    List<AlertEntity> findByProfileIdAndCategoryIdOrderByCreatedAtDesc(Long profileId, Long categoryId);

    // Find alerts by profile, alert type, and creation date
    List<AlertEntity> findByProfileIdAndAlertTypeAndCreatedAtAfter(Long profileId, String alertType, LocalDateTime createdAt);
}

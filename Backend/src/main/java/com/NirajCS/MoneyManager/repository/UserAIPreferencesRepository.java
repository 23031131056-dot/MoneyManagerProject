package com.NirajCS.MoneyManager.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.NirajCS.MoneyManager.entity.UserAIPreferencesEntity;

public interface UserAIPreferencesRepository extends JpaRepository<UserAIPreferencesEntity, Long> {

    // Find preferences by profile ID
    Optional<UserAIPreferencesEntity> findByProfileId(Long profileId);

    // Check if preferences exist for a profile
    boolean existsByProfileId(Long profileId);
}

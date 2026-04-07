package com.aicoze.repository;

import com.aicoze.entity.AppGlobalSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppGlobalSettingsRepository extends JpaRepository<AppGlobalSettings, Long> {
}

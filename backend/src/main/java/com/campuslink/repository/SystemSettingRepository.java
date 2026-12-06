package com.campuslink.repository;

import com.campuslink.entity.SystemSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, Long> {

    Optional<SystemSetting> findBySettingKey(String settingKey);

    List<SystemSetting> findAllByOrderByCategoryAscSettingKeyAsc();

    List<SystemSetting> findByCategoryOrderBySettingKeyAsc(String category);
}

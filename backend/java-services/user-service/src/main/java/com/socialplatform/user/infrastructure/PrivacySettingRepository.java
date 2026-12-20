package com.socialplatform.user.infrastructure;

import com.socialplatform.user.domain.PrivacySetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface PrivacySettingRepository extends JpaRepository<PrivacySetting, UUID> {
}

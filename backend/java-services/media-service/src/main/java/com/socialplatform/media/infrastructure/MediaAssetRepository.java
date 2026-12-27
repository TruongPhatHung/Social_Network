package com.socialplatform.media.infrastructure;

import com.socialplatform.media.domain.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

    Optional<MediaAsset> findByObjectKeyAndDeletedAtIsNull(String objectKey);

    Optional<MediaAsset> findByIdAndDeletedAtIsNull(UUID id);
}

package com.socialplatform.moderation.infrastructure;

import com.socialplatform.moderation.domain.ContentReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContentReportRepository extends JpaRepository<ContentReport, UUID> {

    boolean existsByModerationCaseIdAndReporterId(UUID caseId, UUID reporterId);

    @EntityGraph(attributePaths = "moderationCase")
    Page<ContentReport> findByReporterIdOrderByCreatedAtDesc(UUID reporterId, Pageable pageable);

    List<ContentReport> findByModerationCaseIdOrderByCreatedAtAsc(UUID caseId);
}

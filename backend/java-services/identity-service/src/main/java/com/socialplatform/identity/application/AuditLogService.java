package com.socialplatform.identity.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.socialplatform.identity.api.dto.AuditLogResponse;
import com.socialplatform.identity.api.dto.PageResponse;
import com.socialplatform.identity.domain.AuditLog;
import com.socialplatform.identity.infrastructure.AuditLogRepository;
import com.socialplatform.identity.security.IdentityPrincipal;
import com.socialplatform.identity.security.RequestIdFilter;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditLogService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(
            IdentityPrincipal actor,
            String action,
            String targetType,
            String targetId,
            String reason,
            Map<String, Object> metadata) {
        recordRaw(
                actor != null ? actor.accountId() : null,
                actor != null ? actor.username() : "SYSTEM",
                actor != null ? actor.role().name() : "SYSTEM",
                action,
                targetType,
                targetId,
                reason,
                metadata
        );
    }

    @Transactional
    public void recordRaw(
            UUID actorId,
            String actorUsername,
            String actorRole,
            String action,
            String targetType,
            String targetId,
            String reason,
            Map<String, Object> metadata) {
        String metadataJson = null;
        if (metadata != null && !metadata.isEmpty()) {
            try {
                metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (Exception ignored) {
                metadataJson = "{}";
            }
        }
        AuditLog log = new AuditLog(
                actorId,
                actorUsername,
                actorRole,
                action,
                targetType,
                targetId,
                reason,
                metadataJson,
                MDC.get(RequestIdFilter.MDC_KEY),
                resolveClientIp()
        );
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(
            UUID actorId,
            String action,
            String targetType,
            String targetId,
            Instant from,
            Instant to,
            int page,
            int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (actorId != null) {
                predicates.add(cb.equal(root.get("actorId"), actorId));
            }
            if (action != null && !action.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("action")), action.trim().toUpperCase()));
            }
            if (targetType != null && !targetType.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("targetType")), targetType.trim().toUpperCase()));
            }
            if (targetId != null && !targetId.isBlank()) {
                predicates.add(cb.equal(root.get("targetId"), targetId.trim()));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        var pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = auditLogRepository.findAll(spec, pageable).map(this::toResponse);
        return PageResponse.from(result);
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getActorId(),
                log.getActorUsername(),
                log.getActorRole(),
                log.getAction(),
                log.getTargetType(),
                log.getTargetId(),
                log.getReason(),
                log.getMetadata(),
                log.getRequestId(),
                log.getIpAddress(),
                log.getCreatedAt()
        );
    }

    private String resolveClientIp() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest req = servletAttrs.getRequest();
            String ip = req.getRemoteAddr();
            return ip != null && ip.length() > 64 ? ip.substring(0, 64) : ip;
        }
        return null;
    }
}
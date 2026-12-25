package com.clinic.audit.repository;

import com.clinic.model.entity.AuditLog;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class AuditLogSpecs {

    private AuditLogSpecs() {
    }

    public static Specification<AuditLog> build(
            String actorUsername,
            UUID actorUserId,
            String action,
            String entityType,
            String entityId,
            Instant fromDate,
            Instant toDate
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (actorUsername != null) {
                predicates.add(cb.like(
                        cb.lower(root.get("actorUsername")),
                        containsPattern(actorUsername),
                        '\\'
                ));
            }
            if (actorUserId != null) {
                predicates.add(cb.equal(root.get("actorUserId"), actorUserId));
            }
            if (action != null) {
                predicates.add(cb.like(
                        cb.lower(root.get("action")),
                        containsPattern(action),
                        '\\'
                ));
            }
            if (entityType != null) {
                predicates.add(cb.equal(cb.lower(root.get("entityType")), entityType.toLowerCase(Locale.ROOT)));
            }
            if (entityId != null) {
                predicates.add(cb.equal(root.get("entityId"), entityId));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), toDate));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String containsPattern(String raw) {
        String normalized = raw.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + normalized + "%";
    }
}
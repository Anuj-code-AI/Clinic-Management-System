package com.clinic.model.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_logs_actor_user_id", columnList = "actor_user_id"),
                @Index(name = "idx_audit_logs_created_at", columnList = "created_at"),
                @Index(name = "idx_audit_logs_action", columnList = "action")
        }
)
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "actor_user_id")
  private UUID actorUserId;

  @Column(name = "actor_username", length = 60)
  private String actorUsername;

  @Column(nullable = false, length = 80)
  private String action;

  @Column(name = "entity_type", length = 80)
  private String entityType;

  @Column(name = "entity_id", length = 80)
  private String entityId;

  @Column(name = "ip_address", length = 64)
  private String ipAddress;

  @Column(columnDefinition = "text")
  private String details;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Builder
  private AuditLog(
          UUID actorUserId,
          String actorUsername,
          String action,
          String entityType,
          String entityId,
          String ipAddress,
          String details) {

   this.actorUserId = actorUserId;
   this.actorUsername = actorUsername;
   this.action = action;
   this.entityType = entityType;
   this.entityId = entityId;
   this.ipAddress = ipAddress;
   this.details = details;
  }
}
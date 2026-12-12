package com.clinic.model.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "refresh_tokens",
        indexes = {
                @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id"),
                @Index(name = "idx_refresh_tokens_expires_at", columnList = "expires_at")
        }
)
public class RefreshToken {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(name = "token_hash", nullable = false, unique = true, length = 64)
  private String tokenHash;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @PrePersist
  protected void onCreate() {
   if (createdAt == null) {
    createdAt = Instant.now();
   }
  }

  public boolean usable() {
    return revokedAt == null
            && expiresAt != null
            && expiresAt.isAfter(Instant.now());
  }

  public void revoke() {
    if (revokedAt == null) {
     revokedAt = Instant.now();
    }
  }

  public void revokeIfExpired() {
    if (revokedAt == null && expiresAt != null
            && !expiresAt.isAfter(Instant.now())) {
     revokedAt = Instant.now();
    }
  }

  public void updateTokenHash(String tokenHash) {
    this.tokenHash = tokenHash;
  }

  public void updateExpiry(Instant expiresAt) {
    this.expiresAt = expiresAt;
  }

  public void assignUser(User user) {
    this.user = user;
  }

  public static RefreshToken create(
          User user,
          String tokenHash,
          Instant expiresAt
  ) {
    RefreshToken token = new RefreshToken();
    token.assignUser(user);
    token.updateTokenHash(tokenHash);
    token.updateExpiry(expiresAt);
    return token;
  }
}
package com.clinic.model.entity;

import com.clinic.model.enums.Role;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
public class User {

 @Id
 @GeneratedValue(strategy = GenerationType.UUID)
 private UUID id;

 @Column(name = "user_name", nullable = false, length = 120)
 private String username;

 @Column(nullable = false, unique = true, length = 160)
 private String email;

 @Column(name = "password_hash", nullable = false, length = 100)
 private String passwordHash;

 @Enumerated(EnumType.STRING)
 @Column(nullable = false, length = 20)
 private Role role;

 @Column(name = "is_active", nullable = false)
 private boolean active = true;

 @Column(name = "created_at", nullable = false, updatable = false)
 private Instant createdAt;

 @Column(name = "updated_at", nullable = false)
 private Instant updatedAt;

 @PrePersist
 protected void onCreate() {
  Instant now = Instant.now();
  createdAt = now;
  updatedAt = now;
 }

 @PreUpdate
 protected void onUpdate() {
  updatedAt = Instant.now();
 }

 public boolean isActive() {
  return active;
 }

 public void activate() {
  this.active = true;
 }

 public void deactivate() {
  this.active = false;
 }

 public void updatePasswordHash(String passwordHash) {
  this.passwordHash = passwordHash;
 }

 public void updateEmail(String email) {
  this.email = email;
 }

 public static User create(
         String username,
         String email,
         String passwordHash,
         Role role
 ) {
  User user = new User();
  user.username = username;
  user.email = email;
  user.passwordHash = passwordHash;
  user.role = role;
  user.active = true;
  return user;
 }

}
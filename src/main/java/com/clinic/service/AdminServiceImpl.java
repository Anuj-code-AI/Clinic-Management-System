package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.dto.request.CreateUser;
import com.clinic.dto.response.CreatedUser;
import com.clinic.dto.response.UserSummary;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.model.entity.User;
import com.clinic.model.enums.Role;
import com.clinic.repository.UserRepository;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminServiceImpl implements AdminService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    @Transactional
    public CreatedUser createUser(
            CreateUser request,
            UUID actorUserId,
            String actorUsername,
            String ipAddress
    ) {
        if (request.role() == Role.ADMIN) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ADMIN_CREATION_DISABLED",
                    "Creating additional admin accounts is disabled"
            );
        }

        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (users.existsByUsernameIgnoreCase(username)
                || users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "USER_EXISTS",
                    "Username or email already exists"
            );
        }

        String temporaryPassword = generateTemporaryPassword();

        User user = User.create(
                username,
                email,
                passwordEncoder.encode(temporaryPassword),
                request.role()
        );

        User savedUser = users.save(user);

        // Record only after the user has been successfully saved.
        auditLogService.recordBusinessEvent(
                actorUserId,
                actorUsername,
                "USER_CREATED",
                "USER",
                savedUser.getId().toString(),
                ipAddress,
                "Created account with role: " + savedUser.getRole().name()
        );

        return new CreatedUser(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getRole(),
                temporaryPassword
        );
    }

    @Override
    @Transactional
    public List<UserSummary> getAllUsers(
            UUID actorUserId,
            String actorUsername,
            String ipAddress
    ) {
        List<UserSummary> result = users.findAll()
                .stream()
                .map(this::toUserSummary)
                .toList();

        auditLogService.recordSecurityEvent(
                actorUserId,
                actorUsername,
                "USER_LIST_VIEWED",
                "USER",
                null,
                ipAddress,
                "Admin viewed the user list"
        );

        return result;
    }

    @Override
    @Transactional
    public UserSummary updateUserStatus(
            UUID targetUserId,
            boolean active,
            UUID actorUserId,
            String actorUsername,
            String ipAddress
    ) {
        User user = users.findById(targetUserId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "User not found"
                ));

        // Prevent an admin from deactivating their own account.
        if (!active && targetUserId.equals(actorUserId)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "SELF_DEACTIVATION_NOT_ALLOWED",
                    "You cannot deactivate your own account"
            );
        }

        // Prevent deactivation of the last active admin.
        if (!active
                && user.getRole() == Role.ADMIN
                && user.isActive()
                && users.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "LAST_ADMIN",
                    "The last active admin account cannot be deactivated"
            );
        }

        // Avoid creating audit noise for unchanged status.
        if (user.isActive() == active) {
            return toUserSummary(user);
        }

        if (active) {
            user.activate();
        } else {
            user.deactivate();
        }

        User savedUser = users.save(user);

        auditLogService.recordBusinessEvent(
                actorUserId,
                actorUsername,
                active ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "USER",
                savedUser.getId().toString(),
                ipAddress,
                "Account status changed to: " + active
        );

        return toUserSummary(savedUser);
    }

    private String generateTemporaryPassword() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private UserSummary toUserSummary(User user) {
        return new UserSummary(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}

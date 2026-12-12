
package com.clinic.service;

import com.clinic.dto.request.CreateUser;
import com.clinic.dto.response.CreatedUser;
import com.clinic.dto.response.UserSummary;
import java.util.List;
import java.util.UUID;

public interface AdminService {

    CreatedUser createUser(
            CreateUser request,
            UUID actorUserId,
            String actorUsername,
            String ipAddress
    );

    List<UserSummary> getAllUsers(
            UUID actorUserId,
            String actorUsername,
            String ipAddress
    );

    UserSummary updateUserStatus(
            UUID targetUserId,
            boolean active,
            UUID actorUserId,
            String actorUsername,
            String ipAddress
    );
}

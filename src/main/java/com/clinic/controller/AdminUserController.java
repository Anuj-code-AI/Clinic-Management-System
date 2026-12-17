
package com.clinic.controller;

import com.clinic.dto.request.CreateUser;
import com.clinic.dto.response.CreatedUser;
import com.clinic.dto.response.UserSummary;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.service.AdminService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

  private final AdminService adminService;
  private final ClientIpResolver clientIpResolver;

  @PostMapping
  public ResponseEntity<ApiResponse<CreatedUser>> createUser(
          @Valid @RequestBody CreateUser request,
          @AuthenticationPrincipal CustomUserDetails currentUser,
          HttpServletRequest httpRequest
  ) {
    CreatedUser createdUser = adminService.createUser(
            request,
            currentUser.getId(),
            currentUser.getUsername(),
            getClientIp(httpRequest)
    );

    return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                    "User created. Temporary password is shown only once.",
                    createdUser
            ));
  }


  @GetMapping
  public ResponseEntity<ApiResponse<List<UserSummary>>> listUsers(
          @AuthenticationPrincipal CustomUserDetails currentUser,
          HttpServletRequest httpRequest
  ) {
    return ResponseEntity.ok(
            ApiResponse.success(
                    "Users retrieved",
                    adminService.getAllUsers(
                            currentUser.getId(),
                            currentUser.getUsername(),
                            getClientIp(httpRequest)
                    )
            )
    );
  }


  @PatchMapping("/{id}/active")
  public ResponseEntity<ApiResponse<UserSummary>> updateUserStatus(
          @PathVariable UUID id,
          @RequestParam boolean value,
          @AuthenticationPrincipal CustomUserDetails currentUser,
          HttpServletRequest httpRequest
  ) {
    UserSummary updatedUser = adminService.updateUserStatus(
            id,
            value,
            currentUser.getId(),
            currentUser.getUsername(),
            getClientIp(httpRequest)
    );

    return ResponseEntity.ok(
            ApiResponse.success(
                    "User status updated",
                    updatedUser
            )
    );
  }

  private String getClientIp(HttpServletRequest request) {
    return clientIpResolver.resolveClientIp(request);
  }
}

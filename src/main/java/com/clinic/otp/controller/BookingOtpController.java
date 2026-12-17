
package com.clinic.otp.controller;

import com.clinic.otp.dto.request.SendOtpRequest;
import com.clinic.otp.dto.request.VerifyOtpRequest;
import com.clinic.otp.dto.response.SendOtpResponse;
import com.clinic.otp.service.OtpService;
import com.clinic.payload.ApiResponse;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/booking/otp")
@RequiredArgsConstructor
public class BookingOtpController {

    private final OtpService otpService;
    private final ClientIpResolver clientIpResolver;

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<SendOtpResponse>> sendOtp(
            @Valid @RequestBody SendOtpRequest request,
            HttpServletRequest httpRequest
    ) {
        SendOtpResponse response = otpService.sendBookingOtp(
                request,
                clientIpResolver.resolveClientIp(httpRequest)
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Verification code sent if the number is eligible",
                        response
                )
        );
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<Void>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            HttpServletRequest servletRequest
    ) {
        otpService.verifyBookingOtp(
                request,
                clientIpResolver.resolveClientIp(servletRequest)
        );

        return ResponseEntity.ok(
                ApiResponse.success("Phone number verified successfully", null)
        );
    }
}


package com.clinic.otp.service;

import com.clinic.otp.dto.request.SendOtpRequest;
import com.clinic.otp.dto.request.VerifyOtpRequest;
import com.clinic.otp.dto.response.SendOtpResponse;

import java.util.UUID;

public interface OtpService {

    SendOtpResponse sendBookingOtp(SendOtpRequest request, String clientIp);

    void verifyBookingOtp(VerifyOtpRequest request, String clientIp);

    void consumeVerifiedChallenge(UUID challengeId, String phone);
}

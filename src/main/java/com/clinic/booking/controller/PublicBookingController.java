package com.clinic.booking.controller;

import com.clinic.booking.dto.request.BookingRequest;
import com.clinic.booking.dto.response.BookingResponse;
import com.clinic.booking.service.AppointmentBookingService;
import com.clinic.payload.ApiResponse;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/booking")
@RequiredArgsConstructor
public class PublicBookingController {

    private final AppointmentBookingService bookingService;
    private final ClientIpResolver clientIpResolver;

    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> bookAppointment(
            @Valid @RequestBody BookingRequest request,
            HttpServletRequest httpRequest
    ) {

        BookingResponse response = bookingService.bookAppointment(
                request,
                clientIpResolver.resolveClientIp(httpRequest)
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Appointment booked successfully",
                        response
                ));
    }
}

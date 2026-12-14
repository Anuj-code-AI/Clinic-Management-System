package com.clinic.booking.service;

import com.clinic.booking.dto.request.BookingRequest;
import com.clinic.booking.dto.response.BookingResponse;

public interface AppointmentBookingService {

    BookingResponse bookAppointment(
            BookingRequest request,
            String clientIp
    );
}

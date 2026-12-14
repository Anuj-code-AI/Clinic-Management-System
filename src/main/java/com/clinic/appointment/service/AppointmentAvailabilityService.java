package com.clinic.appointment.service;

import com.clinic.booking.dto.response.AvailableSlotsResponse;

import java.time.LocalDate;

public interface AppointmentAvailabilityService {

    AvailableSlotsResponse getAvailableSlots(LocalDate date);
}

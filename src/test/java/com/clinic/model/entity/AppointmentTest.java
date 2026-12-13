package com.clinic.model.entity;

import com.clinic.model.enums.AppointmentSource;
import com.clinic.model.enums.AppointmentStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AppointmentTest {

    @Test
    void createPopulatesAppointmentAndDefaultsStatusToBooked() {
        Patient patient = mock(Patient.class);
        LocalDate appointmentDate = LocalDate.of(2026, 12, 14);
        LocalTime startTime = LocalTime.of(9, 30);
        LocalTime endTime = LocalTime.of(10, 0);

        Appointment appointment = Appointment.create(
                patient,
                appointmentDate,
                startTime,
                endTime,
                AppointmentSource.ONLINE,
                "booking-123"
        );

        assertThat(appointment.getPatient()).isSameAs(patient);
        assertThat(appointment.getAppointmentDate()).isEqualTo(appointmentDate);
        assertThat(appointment.getStartTime()).isEqualTo(startTime);
        assertThat(appointment.getEndTime()).isEqualTo(endTime);
        assertThat(appointment.getSource()).isEqualTo(AppointmentSource.ONLINE);
        assertThat(appointment.getBookingReference()).isEqualTo("booking-123");
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
        assertThat(appointment.getId()).isNull();
        assertThat(appointment.getCreatedAt()).isNull();
        assertThat(appointment.getUpdatedAt()).isNull();
        verifyNoInteractions(patient);
    }

    @Test
    void createAcceptsNullInputsWithoutThrowing() {
        AtomicReference<Appointment> appointmentHolder = new AtomicReference<>();

        assertThatCode(() -> appointmentHolder.set(Appointment.create(
                null, null, null, null, null, null
        ))).doesNotThrowAnyException();
        Appointment appointment = appointmentHolder.get();

        assertThat(appointment.getPatient()).isNull();
        assertThat(appointment.getAppointmentDate()).isNull();
        assertThat(appointment.getStartTime()).isNull();
        assertThat(appointment.getEndTime()).isNull();
        assertThat(appointment.getSource()).isNull();
        assertThat(appointment.getBookingReference()).isNull();
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void lifecycleCallbacksSetCreationAndUpdateTimestamps() {
        Appointment appointment = Appointment.create(
                null,
                LocalDate.of(2026, 12, 14),
                LocalTime.NOON,
                LocalTime.of(13, 0),
                AppointmentSource.ONLINE,
                "booking-123"
        );

        Instant createStartedAt = Instant.now();
        appointment.onCreate();
        Instant createFinishedAt = Instant.now();

        assertThat(appointment.getCreatedAt()).isEqualTo(appointment.getUpdatedAt());
        assertThat(appointment.getCreatedAt()).isBetween(createStartedAt, createFinishedAt);

        Instant updateStartedAt = Instant.now();
        appointment.onUpdate();
        Instant updateFinishedAt = Instant.now();

        assertThat(appointment.getUpdatedAt()).isBetween(updateStartedAt, updateFinishedAt);
    }

}

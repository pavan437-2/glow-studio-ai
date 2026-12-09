package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.AvailableSlot;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.SlotReservation;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.SlotReservationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AppointmentTransactionService {

    private final AppointmentRepository appointmentRepository;

    private final SlotReservationRepository reservationRepository;

    private final AvailabilityManager availabilityManager;

    private final BookingTokenService bookingTokenService;

    public AppointmentTransactionService(

            AppointmentRepository appointmentRepository,

            SlotReservationRepository reservationRepository,

            AvailabilityManager availabilityManager,

            BookingTokenService bookingTokenService) {

        this.appointmentRepository = appointmentRepository;

        this.reservationRepository = reservationRepository;

        this.availabilityManager = availabilityManager;

        this.bookingTokenService = bookingTokenService;
    }

    // Retrieve and authorize appointment

    private Appointment findAuthorizedAppointment(
            String appointmentId,
            String managementToken) {

        Appointment appointment =
                appointmentRepository
                        .findById(appointmentId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Appointment not found"
                                )
                        );

        if (!bookingTokenService.matches(
                managementToken,
                appointment.getManagementTokenHash())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Appointment not found"
            );
        }

        return appointment;
    }

    // Validate appointment can be modified

    private void validateModifiable(
            Appointment appointment) {

        if (appointment.getStatus()
                != AppointmentStatus.CONFIRMED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed appointments can be modified"
            );
        }

        if (!appointment.getStartTime()
                .isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Past or started appointments cannot be modified"
            );
        }
    }

    // Retrieve appointment details

    public AppointmentDetailsResponse getAppointment(

            String appointmentId,

            String managementToken) {

        Appointment appointment =
                findAuthorizedAppointment(
                        appointmentId,
                        managementToken
                );

        return buildResponse(
                appointment,
                "Appointment retrieved successfully"
        );
    }

    // Retrieve available rescheduling slots

    public List<AvailableSlot> getRescheduleAvailability(

            String appointmentId,

            String managementToken,

            LocalDate date) {

        Appointment appointment =
                findAuthorizedAppointment(
                        appointmentId,
                        managementToken
                );

        validateModifiable(appointment);

        return availabilityManager
                .getRescheduleSlots(
                        appointment,
                        date
                );
    }

    // Cancel appointment transaction

    @Transactional
    public AppointmentDetailsResponse cancelAppointment(

            String appointmentId,

            String managementToken) {

        Appointment appointment =
                findAuthorizedAppointment(
                        appointmentId,
                        managementToken
                );

        // Repeated cancellation is safe

        if (appointment.getStatus()
                == AppointmentStatus.CANCELLED) {

            return buildResponse(
                    appointment,
                    "Appointment is already cancelled"
            );
        }

        validateModifiable(appointment);

        appointment.setStatus(
                AppointmentStatus.CANCELLED
        );

        appointment.setUpdatedAt(
                Instant.now()
        );

        Appointment saved =
                appointmentRepository.save(
                        appointment
                );

        reservationRepository.deleteByAppointmentId(
                appointmentId
        );

        return buildResponse(
                saved,
                "Appointment cancelled successfully"
        );
    }

    // Reschedule appointment transaction

    @Transactional
    public AppointmentDetailsResponse rescheduleAppointment(

            String appointmentId,

            String managementToken,

            Instant newStartTime) {

        // 1. Retrieve and authorize

        Appointment appointment =
                findAuthorizedAppointment(
                        appointmentId,
                        managementToken
                );

        validateModifiable(appointment);

        if (appointment.getStartTime()
                .equals(newStartTime)) {

            return buildResponse(
                    appointment,
                    "Appointment time is unchanged"
            );
        }

        // 2. Calculate salon date

        LocalDate date = newStartTime
                .atZone(AvailabilityManager.SALON_ZONE)
                .toLocalDate();

        // 3. Revalidate new availability

        List<AvailableSlot> availableSlots =
                availabilityManager
                        .getRescheduleSlots(
                                appointment,
                                date
                        );

        AvailableSlot selectedSlot =
                availableSlots.stream()
                        .filter(slot ->
                                slot.startTime()
                                        .equals(newStartTime)
                        )
                        .findFirst()
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Requested slot is unavailable"
                                )
                        );

        // 4. Retrieve existing reservations

        List<SlotReservation> oldReservations =
                reservationRepository
                        .findByAppointmentId(
                                appointmentId
                        );

        Set<Instant> oldSlotStarts =
                new HashSet<>();

        for (SlotReservation reservation
                : oldReservations) {

            oldSlotStarts.add(
                    reservation.getSlotStart()
            );
        }

        // 5. Calculate required new reservation units

        Set<Instant> newSlotStarts =
                new HashSet<>();

        Instant current =
                selectedSlot.startTime();

        while (current.isBefore(
                selectedSlot.endTime())) {

            newSlotStarts.add(current);

            current = current.plus(
                    AvailabilityManager.SLOT_INTERVAL,
                    ChronoUnit.MINUTES
            );
        }

        // 6. Identify newly required reservations

        List<SlotReservation> newReservations =
                new ArrayList<>();

        for (Instant slotStart : newSlotStarts) {

            if (!oldSlotStarts.contains(slotStart)) {

                newReservations.add(
                        new SlotReservation(
                                appointmentId,
                                appointment.getStylistId(),
                                slotStart
                        )
                );
            }
        }

        // 7. Reserve new slots

        if (!newReservations.isEmpty()) {

            reservationRepository.insert(
                    newReservations
            );
        }

        // 8. Release slots no longer needed

        List<String> reservationIdsToDelete =
                new ArrayList<>();

        for (SlotReservation reservation
                : oldReservations) {

            if (!newSlotStarts.contains(
                    reservation.getSlotStart())) {

                reservationIdsToDelete.add(
                        reservation.getId()
                );
            }
        }

        if (!reservationIdsToDelete.isEmpty()) {

            reservationRepository.deleteAllById(
                    reservationIdsToDelete
            );
        }

        // 9. Update appointment time

        appointment.setStartTime(
                selectedSlot.startTime()
        );

        appointment.setEndTime(
                selectedSlot.endTime()
        );

        appointment.setUpdatedAt(
                Instant.now()
        );

        // 10. Save appointment

        Appointment saved =
                appointmentRepository.save(
                        appointment
                );

        return buildResponse(
                saved,
                "Appointment rescheduled successfully"
        );
    }

    // Convert appointment to safe response DTO

    private AppointmentDetailsResponse buildResponse(

            Appointment appointment,

            String message) {

        return new AppointmentDetailsResponse(

                appointment.getId(),

                appointment.getCustomerName(),

                appointment.getServiceId(),

                appointment.getServiceName(),

                appointment.getStylistId(),

                appointment.getStylistName(),

                appointment.getStartTime(),

                appointment.getEndTime(),

                appointment.getDurationMinutes(),

                appointment.getPrice(),

                appointment.getStatus().name(),

                appointment.getSource().name(),

                message
        );
    }
}
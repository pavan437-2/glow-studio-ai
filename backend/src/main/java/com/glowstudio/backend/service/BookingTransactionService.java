package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.AvailabilityResponse;
import com.glowstudio.backend.dto.AvailableSlot;
import com.glowstudio.backend.dto.BookingExpectation;
import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;

import com.glowstudio.backend.exception.BookingConflictException;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.BookingSource;
import com.glowstudio.backend.model.SlotReservation;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.SlotReservationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class BookingTransactionService {

    private final AvailabilityManager availabilityManager;

    private final AppointmentRepository appointmentRepository;

    private final SlotReservationRepository reservationRepository;

    private final BookingTokenService bookingTokenService;

    public BookingTransactionService(

            AvailabilityManager availabilityManager,

            AppointmentRepository appointmentRepository,

            SlotReservationRepository reservationRepository,

            BookingTokenService bookingTokenService

    ) {

        this.availabilityManager = availabilityManager;

        this.appointmentRepository = appointmentRepository;

        this.reservationRepository = reservationRepository;

        this.bookingTokenService = bookingTokenService;
    }

    // Existing booking method.
    // Preserves compatibility with normal website bookings.

    @Transactional
    public BookingResponse createBooking(

            BookingRequest request,

            BookingSource source

    ) {

        return createBookingInternal(

                request,

                source,

                null,

                UUID.randomUUID().toString()
        );
    }

    // New booking method for confirmed AI appointment actions.

    @Transactional
    public BookingResponse createBooking(

            BookingRequest request,

            BookingSource source,

            BookingExpectation expectation,

            String appointmentId

    ) {

        if (expectation == null) {

            throw new IllegalArgumentException(
                    "Booking expectation is required"
            );
        }

        if (appointmentId == null
                || appointmentId.isBlank()) {

            throw new IllegalArgumentException(
                    "Appointment ID is required"
            );
        }

        return createBookingInternal(

                request,

                source,

                expectation,

                appointmentId
        );
    }

    // Shared booking implementation.
    // Both website and AI bookings use this logic.

    private BookingResponse createBookingInternal(

            BookingRequest request,

            BookingSource source,

            BookingExpectation expectation,

            String appointmentId

    ) {

        // 1. Convert requested time to salon date.

        LocalDate date = request.startTime()
                .atZone(
                        AvailabilityManager.SALON_ZONE
                )
                .toLocalDate();

        // 2. Revalidate current availability.

        AvailabilityResponse availability =
                availabilityManager.getAvailability(

                        request.serviceId(),

                        request.stylistId(),

                        date
                );

        // 3. Find exact requested slot.

        AvailableSlot selectedSlot =
                availability.slots()
                        .stream()
                        .filter(slot ->
                                slot.startTime().equals(
                                        request.startTime()
                                )
                        )
                        .findFirst()
                        .orElseThrow(() ->
                                new BookingConflictException(
                                        request
                                )
                        );

        // 4. Validate the originally reviewed booking details.
        // Required for AI appointment confirmation.

        if (expectation != null) {

            validateBookingExpectation(

                    expectation,

                    availability,

                    selectedSlot
            );
        }

        Instant now = Instant.now();

        // 5. Create appointment document.

        Appointment appointment =
                new Appointment();

        appointment.setId(
                appointmentId
        );

        appointment.setCustomerName(
                request.customerName().trim()
        );

        appointment.setCustomerPhone(
                request.customerPhone().trim()
        );

        appointment.setCustomerEmail(
                request.customerEmail()
        );

        appointment.setServiceId(
                availability.serviceId()
        );

        appointment.setServiceName(
                availability.serviceName()
        );

        appointment.setStylistId(
                availability.stylistId()
        );

        appointment.setStylistName(
                availability.stylistName()
        );

        appointment.setDurationMinutes(
                availability.durationMinutes()
        );

        appointment.setPrice(
                availability.price()
        );

        appointment.setStartTime(
                selectedSlot.startTime()
        );

        appointment.setEndTime(
                selectedSlot.endTime()
        );

        appointment.setStatus(
                AppointmentStatus.CONFIRMED
        );

        appointment.setSource(
                source
        );

        appointment.setNotes(
                request.notes()
        );

        appointment.setCreatedAt(
                now
        );

        appointment.setUpdatedAt(
                now
        );

        // Generate secure booking management token.

        String managementToken =
                bookingTokenService.generateToken();

        // Store only the hashed token in MongoDB.

        appointment.setManagementTokenHash(
                bookingTokenService.hashToken(
                        managementToken
                )
        );

        // 6. Generate all reservation units.

        List<SlotReservation> reservations =
                new ArrayList<>();

        Instant current =
                selectedSlot.startTime();

        while (current.isBefore(
                selectedSlot.endTime())) {

            SlotReservation reservation =
                    new SlotReservation(

                            appointmentId,

                            availability.stylistId(),

                            current
                    );

            reservations.add(
                    reservation
            );

            current = current.plus(

                    AvailabilityManager.SLOT_INTERVAL,

                    ChronoUnit.MINUTES
            );
        }

        // 7. Insert all reservations.

        reservationRepository.insert(
                reservations
        );

        // 8. Insert appointment.

        Appointment savedAppointment =
                appointmentRepository.insert(
                        appointment
                );

        // 9. Build confirmation response.

        return BookingResponse.from(

                savedAppointment,

                managementToken
        );
    }

    // Validate that the appointment details have not
    // changed since the customer reviewed them.

    private void validateBookingExpectation(

            BookingExpectation expectation,

            AvailabilityResponse availability,

            AvailableSlot selectedSlot

    ) {

        // Validate price.

        if (expectation.price() == null
                || availability.price() == null
                || expectation.price().compareTo(
                        availability.price()
                ) != 0) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "The service price has changed. "
                            + "Please review and prepare "
                            + "a new appointment."
            );
        }

        // Validate service duration.

        if (expectation.durationMinutes()
                != availability.durationMinutes()) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "The service duration has changed. "
                            + "Please review and prepare "
                            + "a new appointment."
            );
        }

        // Validate appointment end time.

        if (expectation.endTime() == null
                || !expectation.endTime().equals(
                        selectedSlot.endTime()
                )) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "The appointment timing has changed. "
                            + "Please review and prepare "
                            + "a new appointment."
            );
        }
    }
}
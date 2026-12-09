package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.AppointmentChangeExpectation;
import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.AvailableSlot;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.SlotReservation;
import com.glowstudio.backend.model.VerifiedAppointment;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.SlotReservationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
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

            BookingTokenService bookingTokenService

    ) {

        this.appointmentRepository =
                appointmentRepository;

        this.reservationRepository =
                reservationRepository;

        this.availabilityManager =
                availabilityManager;

        this.bookingTokenService =
                bookingTokenService;
    }

    // =============================================
    // WEBSITE APPOINTMENT AUTHORIZATION
    // =============================================

    private Appointment findAuthorizedAppointment(

            String appointmentId,

            String managementToken

    ) {

        Appointment appointment =
                appointmentRepository.findById(
                        appointmentId
                )

                .orElseThrow(() ->
                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Appointment not found"
                        )
                );

        if (!bookingTokenService.matches(

                managementToken,

                appointment.getManagementTokenHash()

        )) {

            throw new ResponseStatusException(

                    HttpStatus.NOT_FOUND,

                    "Appointment not found"
            );
        }

        return appointment;
    }

    // =============================================
    // AI APPOINTMENT AUTHORIZATION
    // =============================================

    private Appointment findVerifiedAppointment(
            VerifiedAppointment verified
    ) {

        if (verified == null

                || verified.expiresAt() == null

                || !verified.expiresAt()
                        .isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Please verify your appointment again"
            );
        }

        Appointment appointment =
                appointmentRepository.findById(
                        verified.appointmentId()
                )

                .orElseThrow(() ->
                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Appointment not found"
                        )
                );

        String storedHash =
                appointment.getManagementTokenHash();

        if (storedHash == null
                || storedHash.isBlank()) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Appointment verification is invalid"
            );
        }

        String currentFingerprint =
                bookingTokenService.hashToken(
                        storedHash
                );

        if (!secureEquals(

                verified.credentialFingerprint(),

                currentFingerprint

        )) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Appointment credentials have changed. "
                            + "Please verify again."
            );
        }

        return appointment;
    }

    // =============================================
    // SHARED VALIDATION
    // =============================================

    private void validateModifiable(
            Appointment appointment
    ) {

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

    // Verify that the appointment has not changed
    // since the customer reviewed the AI action.

    private void validateChangeExpectation(

            Appointment appointment,

            AppointmentChangeExpectation expectation

    ) {

        if (expectation == null) {

            throw new IllegalArgumentException(
                    "Appointment change expectation is required"
            );
        }

        boolean unchanged =

                Objects.equals(

                        appointment.getStartTime(),

                        expectation.originalStartTime()
                )

                && Objects.equals(

                        appointment.getEndTime(),

                        expectation.originalEndTime()
                )

                && Objects.equals(

                        appointment.getUpdatedAt(),

                        expectation.originalUpdatedAt()
                );

        if (!unchanged) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "The appointment has changed. "
                            + "Please review and prepare a new action."
            );
        }
    }

    // =============================================
    // WEBSITE APPOINTMENT LOOKUP
    // =============================================

    public AppointmentDetailsResponse getAppointment(

            String appointmentId,

            String managementToken

    ) {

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

    // =============================================
    // AI APPOINTMENT LOOKUP
    // =============================================

    public AppointmentDetailsResponse getVerifiedAppointment(
            VerifiedAppointment verified
    ) {

        Appointment appointment =
                findVerifiedAppointment(
                        verified
                );

        return buildResponse(

                appointment,

                "Verified appointment retrieved successfully"
        );
    }

    // =============================================
    // WEBSITE RESCHEDULING AVAILABILITY
    // =============================================

    public List<AvailableSlot> getRescheduleAvailability(

            String appointmentId,

            String managementToken,

            LocalDate date

    ) {

        Appointment appointment =
                findAuthorizedAppointment(

                        appointmentId,

                        managementToken
                );

        return getAvailabilityInternal(

                appointment,

                date
        );
    }

    // =============================================
    // AI RESCHEDULING AVAILABILITY
    // =============================================

    public List<AvailableSlot> getVerifiedRescheduleAvailability(

            VerifiedAppointment verified,

            LocalDate date

    ) {

        Appointment appointment =
                findVerifiedAppointment(
                        verified
                );

        return getAvailabilityInternal(

                appointment,

                date
        );
    }

    private List<AvailableSlot> getAvailabilityInternal(

            Appointment appointment,

            LocalDate date

    ) {

        validateModifiable(appointment);

        return availabilityManager.getRescheduleSlots(

                appointment,

                date
        );
    }

    // =============================================
    // WEBSITE CANCELLATION
    // =============================================

    @Transactional
    public AppointmentDetailsResponse cancelAppointment(

            String appointmentId,

            String managementToken

    ) {

        Appointment appointment =
                findAuthorizedAppointment(

                        appointmentId,

                        managementToken
                );

        return cancelInternal(
                appointment
        );
    }

    // =============================================
    // AI CANCELLATION
    // =============================================

    @Transactional
    public AppointmentDetailsResponse cancelVerifiedAppointment(

            VerifiedAppointment verified,

            AppointmentChangeExpectation expectation

    ) {

        Appointment appointment =
                findVerifiedAppointment(
                        verified
                );

        validateChangeExpectation(

                appointment,

                expectation
        );

        validateModifiable(appointment);

        return cancelInternal(
                appointment
        );
    }

    // =============================================
    // SHARED CANCELLATION LOGIC
    // =============================================

    private AppointmentDetailsResponse cancelInternal(
            Appointment appointment
    ) {

        // Repeated website cancellation is safe.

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
                appointment.getId()
        );

        return buildResponse(

                saved,

                "Appointment cancelled successfully"
        );
    }

    // =============================================
    // WEBSITE RESCHEDULING
    // =============================================

    @Transactional
    public AppointmentDetailsResponse rescheduleAppointment(

            String appointmentId,

            String managementToken,

            Instant newStartTime

    ) {

        Appointment appointment =
                findAuthorizedAppointment(

                        appointmentId,

                        managementToken
                );

        return rescheduleInternal(

                appointment,

                newStartTime,

                null
        );
    }

    // =============================================
    // AI RESCHEDULING
    // =============================================

    @Transactional
    public AppointmentDetailsResponse rescheduleVerifiedAppointment(

            VerifiedAppointment verified,

            AppointmentChangeExpectation expectation,

            Instant newStartTime,

            Instant expectedNewEndTime

    ) {

        Appointment appointment =
                findVerifiedAppointment(
                        verified
                );

        validateChangeExpectation(

                appointment,

                expectation
        );

        if (expectedNewEndTime == null) {

            throw new IllegalArgumentException(
                    "Expected appointment end time is required"
            );
        }

        return rescheduleInternal(

                appointment,

                newStartTime,

                expectedNewEndTime
        );
    }

    // =============================================
    // SHARED RESCHEDULING LOGIC
    // =============================================

    private AppointmentDetailsResponse rescheduleInternal(

            Appointment appointment,

            Instant newStartTime,

            Instant expectedNewEndTime

    ) {

        validateModifiable(appointment);

        if (newStartTime == null
                || !newStartTime.isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "New appointment time must be in the future"
            );
        }

        String appointmentId =
                appointment.getId();

        // 1. Check whether appointment time is unchanged.

        if (appointment.getStartTime()
                .equals(newStartTime)) {

            validateExpectedEndTime(

                    expectedNewEndTime,

                    appointment.getEndTime()
            );

            return buildResponse(

                    appointment,

                    "Appointment time is unchanged"
            );
        }

        // 2. Calculate salon date.

        LocalDate date =
                newStartTime

                .atZone(
                        AvailabilityManager.SALON_ZONE
                )

                .toLocalDate();

        // 3. Revalidate new availability.

        List<AvailableSlot> availableSlots =
                availabilityManager.getRescheduleSlots(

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

        // Validate the timing reviewed by the AI customer.

        validateExpectedEndTime(

                expectedNewEndTime,

                selectedSlot.endTime()
        );

        // 4. Retrieve existing reservations.

        List<SlotReservation> oldReservations =
                reservationRepository.findByAppointmentId(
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

        // 5. Calculate required new reservation units.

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

        // 6. Identify newly required reservations.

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

        // 7. Reserve new slots.

        if (!newReservations.isEmpty()) {

            reservationRepository.insert(
                    newReservations
            );
        }

        // 8. Release slots no longer needed.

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

        // 9. Update appointment time.

        appointment.setStartTime(
                selectedSlot.startTime()
        );

        appointment.setEndTime(
                selectedSlot.endTime()
        );

        appointment.setUpdatedAt(
                Instant.now()
        );

        // 10. Save appointment.

        Appointment saved =
                appointmentRepository.save(
                        appointment
                );

        return buildResponse(

                saved,

                "Appointment rescheduled successfully"
        );
    }

    // =============================================
    // ADDITIONAL VALIDATION
    // =============================================

    private void validateExpectedEndTime(

            Instant expectedEndTime,

            Instant actualEndTime

    ) {

        if (expectedEndTime != null

                && !expectedEndTime.equals(
                        actualEndTime
                )) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "The appointment timing has changed. "
                            + "Please prepare a new rescheduling action."
            );
        }
    }

    private boolean secureEquals(

            String first,

            String second

    ) {

        if (first == null || second == null) {

            return false;
        }

        return MessageDigest.isEqual(

                first.getBytes(
                        StandardCharsets.UTF_8
                ),

                second.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }

    // =============================================
    // SAFE RESPONSE DTO
    // =============================================

    private AppointmentDetailsResponse buildResponse(

            Appointment appointment,

            String message

    ) {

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
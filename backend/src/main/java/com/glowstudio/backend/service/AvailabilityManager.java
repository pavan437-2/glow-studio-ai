package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.AvailableSlot;
import com.glowstudio.backend.dto.AvailabilityResponse;

import com.glowstudio.backend.model.BreakPeriod;
import com.glowstudio.backend.model.SalonService;
import com.glowstudio.backend.model.Stylist;
import com.glowstudio.backend.model.WorkingDay;
import com.glowstudio.backend.model.SlotReservation;

import com.glowstudio.backend.repository.SalonServiceRepository;
import com.glowstudio.backend.repository.StylistRepository;
import com.glowstudio.backend.repository.SlotReservationRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;

import java.time.format.DateTimeFormatter;

import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AvailabilityManager {

    public static final ZoneId SALON_ZONE =
            ZoneId.of("Asia/Kolkata");

    public static final int SLOT_INTERVAL = 15;

    private static final int MAX_BOOKING_DAYS = 60;

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final SalonServiceRepository serviceRepository;

    private final StylistRepository stylistRepository;

    private final SlotReservationRepository reservationRepository;

    private final HolidayManager holidayManager;

    public AvailabilityManager(
            SalonServiceRepository serviceRepository,
            StylistRepository stylistRepository,
            SlotReservationRepository reservationRepository,
            HolidayManager holidayManager) {

        this.serviceRepository = serviceRepository;
        this.stylistRepository = stylistRepository;
        this.reservationRepository = reservationRepository;
        this.holidayManager = holidayManager;
    }

    public AvailabilityResponse getAvailability(
            String serviceId,
            String stylistId,
            LocalDate date) {

        // 1. Validate requested date
        validateDate(date);

        // 2. Find selected service
        SalonService service = serviceRepository
                .findById(serviceId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Service not found"
                        )
                );

        if (!service.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Service is inactive"
            );
        }

        // 3. Find selected stylist
        Stylist stylist = stylistRepository
                .findById(stylistId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Stylist not found"
                        )
                );

        if (!stylist.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Stylist is inactive"
            );
        }

        // 4. Check stylist service eligibility
        if (stylist.getServiceIds() == null
                || !stylist.getServiceIds()
                        .contains(serviceId)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Stylist cannot perform this service"
            );
        }

        // 5. Validate service duration
        int duration = service.getDurationMinutes();

        if (duration <= 0
                || duration % SLOT_INTERVAL != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid service duration"
            );
        }

        // 6. Check holidays
        if (holidayManager.isHoliday(stylistId, date)) {

            return buildResponse(
                    service,
                    stylist,
                    date,
                    "Stylist or salon is on holiday",
                    List.of()
            );
        }

        // 7. Check whether schedule exists
        List<WorkingDay> weeklySchedule =
                stylist.getWeeklySchedule();

        if (weeklySchedule == null
                || weeklySchedule.isEmpty()) {

            return buildResponse(
                    service,
                    stylist,
                    date,
                    "Stylist schedule is not configured",
                    List.of()
            );
        }

        // 8. Find schedule for requested weekday
        WorkingDay workingDay = weeklySchedule
                .stream()
                .filter(day ->
                        day.dayOfWeek()
                                == date.getDayOfWeek()
                )
                .findFirst()
                .orElse(null);

        if (workingDay == null
                || !Boolean.TRUE.equals(
                        workingDay.working())) {

            return buildResponse(
                    service,
                    stylist,
                    date,
                    "Stylist has a weekly off",
                    List.of()
            );
        }

        // 9. Convert working hours to local date-time
        LocalDateTime workStart = date.atTime(
                LocalTime.parse(
                        workingDay.startTime()
                )
        );

        LocalDateTime workEnd = date.atTime(
                LocalTime.parse(
                        workingDay.endTime()
                )
        );

        // 10. Calculate UTC boundaries for requested date
        Instant dayStart = date
                .atStartOfDay(SALON_ZONE)
                .toInstant();

        Instant dayEnd = date
                .plusDays(1)
                .atStartOfDay(SALON_ZONE)
                .toInstant();

        // 11. Retrieve all occupied reservation units
        Set<Instant> occupiedSlots =
                reservationRepository
                    .findByStylistIdAndSlotStartGreaterThanEqualAndSlotStartLessThan(
                        stylistId,
                        dayStart,
                        dayEnd
                    )
                    .stream()
                    .map(SlotReservation::getSlotStart)
                    .collect(Collectors.toSet());

        List<AvailableSlot> availableSlots =
                new ArrayList<>();

        Instant now = Instant.now();

        // 12. Generate candidate appointment slots
        LocalDateTime candidateStart = workStart;

        while (!candidateStart
                    .plusMinutes(duration)
                    .isAfter(workEnd)) {

            LocalDateTime candidateEnd =
                    candidateStart.plusMinutes(duration);

            Instant startInstant = candidateStart
                    .atZone(SALON_ZONE)
                    .toInstant();

            Instant endInstant = candidateEnd
                    .atZone(SALON_ZONE)
                    .toInstant();

            // Skip past appointment times
            boolean isFuture =
                    startInstant.isAfter(now);

            // Check break overlap
            boolean overlapsBreak =
                    overlapsAnyBreak(
                            candidateStart,
                            candidateEnd,
                            date,
                            workingDay.breaks()
                    );

            // Check existing reservation overlap
            boolean overlapsBooking =
                    hasOccupiedSlot(
                            startInstant,
                            endInstant,
                            occupiedSlots
                    );

            if (isFuture
                    && !overlapsBreak
                    && !overlapsBooking) {

                availableSlots.add(
                        new AvailableSlot(
                                startInstant,
                                endInstant,
                                candidateStart
                                        .format(TIME_FORMAT),
                                candidateEnd
                                        .format(TIME_FORMAT)
                        )
                );
            }

            // Move to next 15-minute start time
            candidateStart = candidateStart
                    .plusMinutes(SLOT_INTERVAL);
        }

        String message = availableSlots.isEmpty()
                ? "No available slots for selected date"
                : "Available slots retrieved successfully";

        return buildResponse(
                service,
                stylist,
                date,
                message,
                availableSlots
        );
    }

    // Validate booking date
    private void validateDate(LocalDate date) {

        LocalDate today = LocalDate.now(SALON_ZONE);

        if (date == null || date.isBefore(today)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking date cannot be in the past"
            );
        }

        if (date.isAfter(
                today.plusDays(MAX_BOOKING_DAYS))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bookings are allowed up to 60 days ahead"
            );
        }
    }

    // Check if appointment overlaps any break
    private boolean overlapsAnyBreak(
            LocalDateTime appointmentStart,
            LocalDateTime appointmentEnd,
            LocalDate date,
            List<BreakPeriod> breaks) {

        if (breaks == null || breaks.isEmpty()) {
            return false;
        }

        for (BreakPeriod period : breaks) {

            LocalDateTime breakStart = date.atTime(
                    LocalTime.parse(
                            period.startTime()
                    )
            );

            LocalDateTime breakEnd = date.atTime(
                    LocalTime.parse(
                            period.endTime()
                    )
            );

            if (appointmentStart.isBefore(breakEnd)
                    && appointmentEnd.isAfter(breakStart)) {

                return true;
            }
        }

        return false;
    }

    // Check all 15-minute units of an appointment
    private boolean hasOccupiedSlot(
            Instant start,
            Instant end,
            Set<Instant> occupiedSlots) {

        Instant current = start;

        while (current.isBefore(end)) {

            if (occupiedSlots.contains(current)) {
                return true;
            }

            current = current.plus(
                    SLOT_INTERVAL,
                    ChronoUnit.MINUTES
            );
        }

        return false;
    }

    // Build consistent API response
    private AvailabilityResponse buildResponse(
            SalonService service,
            Stylist stylist,
            LocalDate date,
            String message,
            List<AvailableSlot> slots) {

        return new AvailabilityResponse(
                service.getId(),
                service.getName(),
                stylist.getId(),
                stylist.getName(),
                date.toString(),
                SALON_ZONE.getId(),
                service.getDurationMinutes(),
                service.getPrice(),
                message,
                slots
        );
    }
}
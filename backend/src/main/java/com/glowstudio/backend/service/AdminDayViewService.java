package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.DayViewResponse;
import com.glowstudio.backend.dto.DayViewStatsResponse;
import com.glowstudio.backend.dto.DayViewAppointmentResponse;
import com.glowstudio.backend.dto.DayViewSlotResponse;
import com.glowstudio.backend.dto.StylistDayViewResponse;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.BreakPeriod;
import com.glowstudio.backend.model.DayViewSlotStatus;
import com.glowstudio.backend.model.SlotReservation;
import com.glowstudio.backend.model.Stylist;
import com.glowstudio.backend.model.WorkingDay;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.StylistRepository;
import com.glowstudio.backend.repository.SlotReservationRepository;

import com.glowstudio.backend.model.Holiday;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class AdminDayViewService {

    private static final ZoneId SALON_ZONE =
            AvailabilityManager.SALON_ZONE;

    private static final int SLOT_INTERVAL =
            AvailabilityManager.SLOT_INTERVAL;

    private static final int MAX_BOOKING_DAYS = 60;

    private final AppointmentRepository appointmentRepository;

    private final StylistRepository stylistRepository;

    private final SlotReservationRepository reservationRepository;

    private final HolidayManager holidayManager;

    public AdminDayViewService(

            AppointmentRepository appointmentRepository,

            StylistRepository stylistRepository,

            SlotReservationRepository reservationRepository,

            HolidayManager holidayManager) {

        this.appointmentRepository =
                appointmentRepository;

        this.stylistRepository =
                stylistRepository;

        this.reservationRepository =
                reservationRepository;

        this.holidayManager =
                holidayManager;
    }

    // 1. Retrieve complete day view

    public DayViewResponse getDayView(

            LocalDate date,

            String stylistId) {

        if (date == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date is required"
            );
        }

        Instant dayStart = date
                .atStartOfDay(SALON_ZONE)
                .toInstant();

        Instant dayEnd = date
                .plusDays(1)
                .atStartOfDay(SALON_ZONE)
                .toInstant();

        Instant now = Instant.now();

        // Retrieve all appointments overlapping the day.

        List<Appointment> allAppointments =
                appointmentRepository
                    .findByStartTimeLessThanAndEndTimeGreaterThanOrderByStartTimeAsc(
                            dayEnd,
                            dayStart
                    );

        // Retrieve stylists dynamically.

        List<Stylist> stylists =
                new ArrayList<>(
                        stylistRepository.findAll()
                );

        // Keep active stylists and inactive stylists
        // who have appointments on the selected date.

        stylists.removeIf(stylist ->

                !stylist.isActive()

                && allAppointments.stream()
                        .noneMatch(appointment ->

                                Objects.equals(
                                        appointment.getStylistId(),
                                        stylist.getId()
                                )
                        )
        );

        // Optional stylist filter.

        if (stylistId != null
                && !stylistId.isBlank()) {

            Stylist selectedStylist =
                    stylistRepository
                            .findById(stylistId)
                            .orElseThrow(() ->
                                    new ResponseStatusException(
                                            HttpStatus.NOT_FOUND,
                                            "Stylist not found"
                                    )
                            );

            stylists = new ArrayList<>(
                    List.of(selectedStylist)
            );
        }

        // Sort stylists alphabetically.

        stylists.sort(
                Comparator.comparing(
                        Stylist::getName,
                        Comparator.nullsLast(
                                String.CASE_INSENSITIVE_ORDER
                        )
                )
        );

        List<StylistDayViewResponse> stylistResponses =
                new ArrayList<>();

        for (Stylist stylist : stylists) {

            List<Appointment> stylistAppointments =
                    allAppointments.stream()

                            .filter(appointment ->
                                    Objects.equals(
                                            appointment.getStylistId(),
                                            stylist.getId()
                                    )
                            )

                            .toList();

            stylistResponses.add(
                    buildStylistDayView(
                            stylist,
                            date,
                            dayStart,
                            dayEnd,
                            now,
                            stylistAppointments
                    )
            );
        }

        // Statistics follow the selected stylist filter.

        List<Appointment> statisticsAppointments =
                allAppointments.stream()

                        .filter(appointment ->

                                stylistId == null

                                || stylistId.isBlank()

                                || Objects.equals(
                                        stylistId,
                                        appointment.getStylistId()
                                )
                        )

                        .toList();

        DayViewStatsResponse stats =
                buildStatistics(
                        statisticsAppointments
                );

        // Salon-wide closure detection will be connected
        // after verifying the existing HolidayManager API.

    // Retrieve salon-wide holiday information.

Optional<Holiday> salonHoliday =
        holidayManager.getSalonHoliday(date);

boolean salonClosed =
        salonHoliday.isPresent();

String closureReason =
        salonHoliday
                .map(Holiday::getReason)
                .orElse(null);

return new DayViewResponse(

        date,

        SALON_ZONE.getId(),

        SLOT_INTERVAL,

        salonClosed,

        closureReason,

        stats,

        stylistResponses
);
    }

    // 2. Build daily schedule for one stylist

    private StylistDayViewResponse buildStylistDayView(

            Stylist stylist,

            LocalDate date,

            Instant dayStart,

            Instant dayEnd,

            Instant now,

            List<Appointment> appointments) {

        // Find the stylist's schedule for this weekday.

        List<WorkingDay> weeklySchedule =
                stylist.getWeeklySchedule();

        WorkingDay workingDay = null;

        if (weeklySchedule != null) {

            workingDay = weeklySchedule.stream()

                    .filter(Objects::nonNull)

                    .filter(day ->
                            day.dayOfWeek()
                                    == date.getDayOfWeek()
                    )

                    .findFirst()

                    .orElse(null);
        }

        // Existing holiday validation.

        boolean holiday =
                holidayManager.isHoliday(
                        stylist.getId(),
                        date
                );

        boolean scheduleConfigured =
                weeklySchedule != null
                        && !weeklySchedule.isEmpty();

        boolean scheduledWorking =
                workingDay != null
                        && Boolean.TRUE.equals(
                                workingDay.working()
                        );

        LocalDateTime workStart = null;

        LocalDateTime workEnd = null;

        List<BreakPeriod> breaks = List.of();

        if (scheduledWorking) {

            workStart = date.atTime(
                    LocalTime.parse(
                            workingDay.startTime()
                    )
            );

            workEnd = date.atTime(
                    LocalTime.parse(
                            workingDay.endTime()
                    )
            );

            if (workingDay.breaks() != null) {

                breaks = workingDay.breaks();
            }
        }

        boolean working =
                stylist.isActive()

                && !holiday

                && scheduledWorking;

        String unavailableReason = null;

        if (!stylist.isActive()) {

            unavailableReason =
                    "Stylist is inactive";

        } else if (holiday) {

            unavailableReason =
                    "Stylist or salon is on holiday";

        } else if (!scheduleConfigured) {

            unavailableReason =
                    "Stylist schedule is not configured";

        } else if (!scheduledWorking) {

            unavailableReason =
                    "Stylist has a weekly off";
        }

        // Retrieve occupied reservation units.

        List<SlotReservation> reservations =
                reservationRepository
                    .findByStylistIdAndSlotStartGreaterThanEqualAndSlotStartLessThan(
                            stylist.getId(),
                            dayStart,
                            dayEnd
                    );

        Map<Instant, String> occupiedSlots =
                new HashMap<>();

        for (SlotReservation reservation : reservations) {

            occupiedSlots.put(
                    reservation.getSlotStart(),
                    reservation.getAppointmentId()
            );
        }

        // Generate the complete 24-hour schedule.

        List<DayViewSlotResponse> slots =
                new ArrayList<>();

        Instant slotStart = dayStart;

        while (slotStart.isBefore(dayEnd)) {

            Instant slotEnd =
                    slotStart.plus(
                            SLOT_INTERVAL,
                            ChronoUnit.MINUTES
                    );

            DayViewSlotResponse slot =
                    classifySlot(

                            stylist,

                            date,

                            slotStart,

                            slotEnd,

                            now,

                            holiday,

                            scheduleConfigured,

                            scheduledWorking,

                            workStart,

                            workEnd,

                            breaks,

                            appointments,

                            occupiedSlots
                    );

            slots.add(slot);

            slotStart = slotEnd;
        }

        List<DayViewAppointmentResponse> appointmentResponses =
                appointments.stream()

                        .map(this::mapAppointment)

                        .toList();

        return new StylistDayViewResponse(

                stylist.getId(),

                stylist.getName(),

                working,

                unavailableReason,

                slots,

                appointmentResponses
        );
    }

    // 3. Classify each 15-minute slot

    private DayViewSlotResponse classifySlot(

            Stylist stylist,

            LocalDate date,

            Instant slotStart,

            Instant slotEnd,

            Instant now,

            boolean holiday,

            boolean scheduleConfigured,

            boolean scheduledWorking,

            LocalDateTime workStart,

            LocalDateTime workEnd,

            List<BreakPeriod> breaks,

            List<Appointment> appointments,

            Map<Instant, String> occupiedSlots) {

        // Confirmed appointments have the highest priority.

        Appointment confirmedAppointment =
                findOverlappingAppointment(

                        appointments,

                        slotStart,

                        slotEnd,

                        AppointmentStatus.CONFIRMED
                );

        if (confirmedAppointment != null) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.BOOKED,

                    confirmedAppointment.getId(),

                    confirmedAppointment.getServiceName()
            );
        }

        // Check existing reservation units.
        // This also protects against inconsistent data.

        for (Map.Entry<Instant, String> entry
                : occupiedSlots.entrySet()) {

            Instant reservationStart =
                    entry.getKey();

            Instant reservationEnd =
                    reservationStart.plus(
                            SLOT_INTERVAL,
                            ChronoUnit.MINUTES
                    );

            if (slotStart.isBefore(reservationEnd)

                    && slotEnd.isAfter(reservationStart)) {

                Appointment reservedAppointment =
                        appointments.stream()

                                .filter(appointment ->
                                        Objects.equals(
                                                appointment.getId(),
                                                entry.getValue()
                                        )
                                )

                                .findFirst()

                                .orElse(null);

                DayViewSlotStatus reservationStatus =
                        DayViewSlotStatus.BOOKED;

                if (reservedAppointment != null) {

                    if (reservedAppointment.getStatus()
                            == AppointmentStatus.COMPLETED) {

                        reservationStatus =
                                DayViewSlotStatus.COMPLETED;

                    } else if (
                            reservedAppointment.getStatus()
                                    == AppointmentStatus.NO_SHOW) {

                        reservationStatus =
                                DayViewSlotStatus.NO_SHOW;
                    }
                }

                return createSlot(

                        slotStart,

                        slotEnd,

                        reservationStatus,

                        entry.getValue(),

                        "Existing slot reservation"
                );
            }
        }

        // Display historical completed and no-show
        // appointments without blocking future free slots.

        if (!slotStart.isAfter(now)) {

            Appointment completedAppointment =
                    findOverlappingAppointment(

                            appointments,

                            slotStart,

                            slotEnd,

                            AppointmentStatus.COMPLETED
                    );

            if (completedAppointment != null) {

                return createSlot(

                        slotStart,

                        slotEnd,

                        DayViewSlotStatus.COMPLETED,

                        completedAppointment.getId(),

                        completedAppointment.getServiceName()
                );
            }

            Appointment noShowAppointment =
                    findOverlappingAppointment(

                            appointments,

                            slotStart,

                            slotEnd,

                            AppointmentStatus.NO_SHOW
                    );

            if (noShowAppointment != null) {

                return createSlot(

                        slotStart,

                        slotEnd,

                        DayViewSlotStatus.NO_SHOW,

                        noShowAppointment.getId(),

                        noShowAppointment.getServiceName()
                );
            }
        }

        // Check stylist active status.

        if (!stylist.isActive()) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.INACTIVE,

                    null,

                    "Stylist is inactive"
            );
        }

        // Check holidays.

        if (holiday) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.HOLIDAY,

                    null,

                    "Stylist or salon is on holiday"
            );
        }

        // Check whether schedule exists.

        if (!scheduleConfigured) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.SCHEDULE_NOT_CONFIGURED,

                    null,

                    "Weekly schedule is not configured"
            );
        }

        // Check weekly off.

        if (!scheduledWorking) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.WEEKLY_OFF,

                    null,

                    "Stylist has a weekly off"
            );
        }

        LocalDateTime localStart =
                LocalDateTime.ofInstant(
                        slotStart,
                        SALON_ZONE
                );

        LocalDateTime localEnd =
                LocalDateTime.ofInstant(
                        slotEnd,
                        SALON_ZONE
                );

        // Check working hours.

        if (localStart.isBefore(workStart)

                || localEnd.isAfter(workEnd)) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.OUTSIDE_WORKING_HOURS,

                    null,

                    "Outside stylist working hours"
            );
        }

        // Match the booking system's 15-minute
        // grid anchored to the stylist's work start.

        long minutesFromWorkStart =
                ChronoUnit.MINUTES.between(
                        workStart,
                        localStart
                );

        if (minutesFromWorkStart % SLOT_INTERVAL != 0

                || localStart.getSecond()
                        != workStart.getSecond()

                || localStart.getNano()
                        != workStart.getNano()) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.OUTSIDE_WORKING_HOURS,

                    null,

                    "Not aligned with stylist booking intervals"
            );
        }

        // Check scheduled breaks.

        if (overlapsAnyBreak(

                localStart,

                localEnd,

                date,

                breaks)) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.BREAK,

                    null,

                    "Stylist scheduled break"
            );
        }

        // Check past slots.

        if (!slotStart.isAfter(now)) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.PAST,

                    null,

                    "Time slot has already started"
            );
        }

        // Match existing advance booking limit.

        LocalDate today =
                now.atZone(SALON_ZONE)
                        .toLocalDate();

        if (date.isAfter(
                today.plusDays(MAX_BOOKING_DAYS))) {

            return createSlot(

                    slotStart,

                    slotEnd,

                    DayViewSlotStatus.OUTSIDE_BOOKING_WINDOW,

                    null,

                    "Bookings are allowed up to 60 days ahead"
            );
        }

        // All conditions satisfied.

        return createSlot(

                slotStart,

                slotEnd,

                DayViewSlotStatus.AVAILABLE,

                null,

                "Available schedule unit"
        );
    }

    // 4. Find overlapping appointment

    private Appointment findOverlappingAppointment(

            List<Appointment> appointments,

            Instant slotStart,

            Instant slotEnd,

            AppointmentStatus status) {

        return appointments.stream()

                .filter(appointment ->
                        appointment.getStatus() == status
                )

                .filter(appointment ->

                        appointment.getStartTime() != null

                        && appointment.getEndTime() != null
                )

                .filter(appointment ->

                        appointment.getStartTime()
                                .isBefore(slotEnd)

                        && appointment.getEndTime()
                                .isAfter(slotStart)
                )

                .findFirst()

                .orElse(null);
    }

    // 5. Check break overlap

    private boolean overlapsAnyBreak(

            LocalDateTime slotStart,

            LocalDateTime slotEnd,

            LocalDate date,

            List<BreakPeriod> breaks) {

        if (breaks == null || breaks.isEmpty()) {

            return false;
        }

        for (BreakPeriod period : breaks) {

            LocalDateTime breakStart =
                    date.atTime(
                            LocalTime.parse(
                                    period.startTime()
                            )
                    );

            LocalDateTime breakEnd =
                    date.atTime(
                            LocalTime.parse(
                                    period.endTime()
                            )
                    );

            if (slotStart.isBefore(breakEnd)

                    && slotEnd.isAfter(breakStart)) {

                return true;
            }
        }

        return false;
    }

    // 6. Create slot response

    private DayViewSlotResponse createSlot(

            Instant startTime,

            Instant endTime,

            DayViewSlotStatus status,

            String appointmentId,

            String reason) {

        return new DayViewSlotResponse(

                startTime,

                endTime,

                status,

                appointmentId,

                reason
        );
    }

    // 7. Calculate daily statistics

    private DayViewStatsResponse buildStatistics(

            List<Appointment> appointments) {

        long confirmed = 0;

        long completed = 0;

        long cancelled = 0;

        long other = 0;

        BigDecimal expectedRevenue =
                BigDecimal.ZERO;

        BigDecimal completedServiceValue =
                BigDecimal.ZERO;

        for (Appointment appointment : appointments) {

            BigDecimal price =
                    appointment.getPrice() != null

                            ? appointment.getPrice()

                            : BigDecimal.ZERO;

            if (appointment.getStatus()
                    == AppointmentStatus.CONFIRMED) {

                confirmed++;

                expectedRevenue =
                        expectedRevenue.add(price);

            } else if (appointment.getStatus()
                    == AppointmentStatus.COMPLETED) {

                completed++;

                completedServiceValue =
                        completedServiceValue.add(price);

                expectedRevenue =
                        expectedRevenue.add(price);

            } else if (appointment.getStatus()
                    == AppointmentStatus.CANCELLED) {

                cancelled++;

            } else {

                other++;
            }
        }

        return new DayViewStatsResponse(

                appointments.size(),

                confirmed,

                completed,

                cancelled,

                other,

                expectedRevenue,

                completedServiceValue
        );
    }

    // 8. Map appointment to safe admin DTO

    private DayViewAppointmentResponse mapAppointment(

            Appointment appointment) {

        return new DayViewAppointmentResponse(

                appointment.getId(),

                appointment.getCustomerName(),

                appointment.getCustomerPhone(),

                appointment.getCustomerEmail(),

                appointment.getServiceId(),

                appointment.getServiceName(),

                appointment.getStylistId(),

                appointment.getStylistName(),

                appointment.getDurationMinutes(),

                appointment.getPrice(),

                appointment.getStartTime(),

                appointment.getEndTime(),

                appointment.getStatus(),

                appointment.getSource(),

                appointment.getNotes()
        );
    }

    // 9. Retrieve individual appointment details

    public DayViewAppointmentResponse getAppointment(

            String appointmentId) {

        Appointment appointment =
                appointmentRepository

                        .findById(appointmentId)

                        .orElseThrow(() ->
                                new ResponseStatusException(

                                        HttpStatus.NOT_FOUND,

                                        "Appointment not found"
                                )
                        );

        return mapAppointment(appointment);
    }
}
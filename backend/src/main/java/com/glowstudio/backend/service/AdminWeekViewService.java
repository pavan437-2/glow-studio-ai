package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.DayViewAppointmentResponse;
import com.glowstudio.backend.dto.WeekViewDayResponse;
import com.glowstudio.backend.dto.WeekViewResponse;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.Holiday;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.StylistRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AdminWeekViewService {

    private static final ZoneId SALON_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final AppointmentRepository
            appointmentRepository;

    private final StylistRepository
            stylistRepository;

    private final HolidayManager
            holidayManager;


    public AdminWeekViewService(

            AppointmentRepository appointmentRepository,

            StylistRepository stylistRepository,

            HolidayManager holidayManager

    ) {

        this.appointmentRepository =
                appointmentRepository;

        this.stylistRepository =
                stylistRepository;

        this.holidayManager =
                holidayManager;
    }


    public WeekViewResponse getWeekView(

            LocalDate selectedDate,

            String stylistId

    ) {

        if (selectedDate == null) {

            selectedDate =
                    LocalDate.now(SALON_ZONE);
        }


        // Calculate Monday and Sunday.

        LocalDate weekStart = selectedDate.with(

                TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                )
        );

        LocalDate weekEnd =
                weekStart.plusDays(6);


        // Convert salon dates into UTC instants.

        Instant startInstant = weekStart

                .atStartOfDay(SALON_ZONE)

                .toInstant();

        Instant endInstant = weekEnd

                .plusDays(1)

                .atStartOfDay(SALON_ZONE)

                .toInstant();


        // Validate optional stylist filter.

        String selectedStylistId =

                stylistId == null

                        ? ""

                        : stylistId.trim();


        if (!selectedStylistId.isEmpty()

                && !stylistRepository.existsById(
                        selectedStylistId
                )) {

            throw new ResponseStatusException(

                    HttpStatus.NOT_FOUND,

                    "Stylist not found"
            );
        }


        // Fetch all appointments for the week
        // using a single database query.

        List<Appointment> appointments =
                appointmentRepository

                        .findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(

                                startInstant,

                                endInstant
                        );


        // Apply stylist filter.

        if (!selectedStylistId.isEmpty()) {

            appointments = appointments.stream()

                    .filter(appointment ->

                            selectedStylistId.equals(
                                    appointment.getStylistId()
                            )
                    )

                    .toList();
        }


        List<WeekViewDayResponse> days =
                new ArrayList<>();


        // Build seven calendar days.

        for (int index = 0; index < 7; index++) {

            LocalDate date =
                    weekStart.plusDays(index);


            List<Appointment> dayAppointments =
                    appointments.stream()

                            .filter(appointment ->

                                    appointment.getStartTime()

                                            .atZone(SALON_ZONE)

                                            .toLocalDate()

                                            .equals(date)
                            )

                            .sorted(

                                    Comparator.comparing(
                                            Appointment::getStartTime
                                    )
                            )

                            .toList();


            Optional<Holiday> holiday =
                    holidayManager.getSalonHoliday(date);


            List<DayViewAppointmentResponse>
                    appointmentResponses =

                    dayAppointments.stream()

                            .map(this::mapAppointment)

                            .toList();


            days.add(

                    new WeekViewDayResponse(

                            date,

                            holiday.isPresent(),

                            holiday.map(Holiday::getReason)
                                    .orElse(null),

                            dayAppointments.size(),

                            countStatus(
                                    dayAppointments,
                                    AppointmentStatus.CONFIRMED
                            ),

                            countStatus(
                                    dayAppointments,
                                    AppointmentStatus.COMPLETED
                            ),

                            countStatus(
                                    dayAppointments,
                                    AppointmentStatus.CANCELLED
                            ),

                            countStatus(
                                    dayAppointments,
                                    AppointmentStatus.NO_SHOW
                            ),

                            appointmentResponses
                    )
            );
        }


        // Return complete weekly calendar.

        return new WeekViewResponse(

                weekStart,

                weekEnd,

                SALON_ZONE.getId(),

                appointments.size(),

                countStatus(
                        appointments,
                        AppointmentStatus.CONFIRMED
                ),

                countStatus(
                        appointments,
                        AppointmentStatus.COMPLETED
                ),

                countStatus(
                        appointments,
                        AppointmentStatus.CANCELLED
                ),

                countStatus(
                        appointments,
                        AppointmentStatus.NO_SHOW
                ),

                days
        );
    }


    private long countStatus(

            List<Appointment> appointments,

            AppointmentStatus status

    ) {

        return appointments.stream()

                .filter(appointment ->

                        appointment.getStatus() == status
                )

                .count();
    }


    private DayViewAppointmentResponse mapAppointment(

            Appointment appointment

    ) {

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
}
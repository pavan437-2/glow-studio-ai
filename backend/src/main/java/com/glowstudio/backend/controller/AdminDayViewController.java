package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.DayViewResponse;
import com.glowstudio.backend.dto.DayViewAppointmentResponse;

import com.glowstudio.backend.service.AdminDayViewService;
import com.glowstudio.backend.service.AvailabilityManager;

import org.springframework.context.annotation.Profile;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Profile("dev")
@RestController
@RequestMapping("/api/admin/appointments")
public class AdminDayViewController {

    private final AdminDayViewService adminDayViewService;

    public AdminDayViewController(

            AdminDayViewService adminDayViewService) {

        this.adminDayViewService =
                adminDayViewService;
    }

    // Retrieve daily appointment schedule.

    @GetMapping("/day-view")
    public DayViewResponse getDayView(

            @RequestParam(required = false)
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date,

            @RequestParam(required = false)
            String stylistId) {

        LocalDate selectedDate =
                date != null

                        ? date

                        : LocalDate.now(
                                AvailabilityManager.SALON_ZONE
                        );

        return adminDayViewService.getDayView(

                selectedDate,

                stylistId
        );
    }

    // Retrieve individual appointment details.

    @GetMapping("/{appointmentId}")
    public DayViewAppointmentResponse getAppointment(

            @PathVariable String appointmentId) {

        return adminDayViewService.getAppointment(
                appointmentId
        );
    }
}
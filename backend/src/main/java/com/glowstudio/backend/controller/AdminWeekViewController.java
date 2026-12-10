package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.WeekViewResponse;
import com.glowstudio.backend.service.AdminWeekViewService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/appointments")
public class AdminWeekViewController {

    private final AdminWeekViewService adminWeekViewService;

    public AdminWeekViewController(
            AdminWeekViewService adminWeekViewService
    ) {
        this.adminWeekViewService = adminWeekViewService;
    }

    @GetMapping("/week-view")
    public WeekViewResponse getWeekView(

            @RequestParam(
                    name = "date",
                    required = false
            )
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date,

            @RequestParam(
                    name = "stylistId",
                    required = false
            )
            String stylistId

    ) {

        return adminWeekViewService.getWeekView(
                date,
                stylistId
        );
    }
}
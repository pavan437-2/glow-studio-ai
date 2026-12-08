package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.ScheduleRequest;
import com.glowstudio.backend.model.WorkingDay;
import com.glowstudio.backend.service.ScheduleManager;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stylists/{stylistId}/schedule")
public class ScheduleController {

    private final ScheduleManager scheduleManager;

    public ScheduleController(
            ScheduleManager scheduleManager) {

        this.scheduleManager = scheduleManager;
    }

    @GetMapping
    public List<WorkingDay> getSchedule(
            @PathVariable String stylistId) {

        return scheduleManager.getSchedule(stylistId);
    }

    @PutMapping
    public List<WorkingDay> updateSchedule(
            @PathVariable String stylistId,
            @Valid @RequestBody ScheduleRequest request) {

        return scheduleManager.updateSchedule(
                stylistId,
                request
        );
    }
}
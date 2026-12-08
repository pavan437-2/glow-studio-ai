package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.HolidayRequest;
import com.glowstudio.backend.model.Holiday;
import com.glowstudio.backend.service.HolidayManager;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/holidays")
public class HolidayController {

    private final HolidayManager holidayManager;

    public HolidayController(
            HolidayManager holidayManager) {

        this.holidayManager = holidayManager;
    }

    @PostMapping
    public ResponseEntity<Holiday> createHoliday(
            @Valid @RequestBody HolidayRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(holidayManager.createHoliday(request));
    }

    @GetMapping
    public List<Holiday> getAllHolidays() {

        return holidayManager.getAllHolidays();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteHoliday(
            @PathVariable String id) {

        holidayManager.deleteHoliday(id);

        return ResponseEntity.noContent().build();
    }
} 
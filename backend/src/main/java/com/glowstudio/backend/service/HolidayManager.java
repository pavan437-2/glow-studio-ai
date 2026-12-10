package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.HolidayRequest;
import com.glowstudio.backend.model.Holiday;
import com.glowstudio.backend.repository.HolidayRepository;
import com.glowstudio.backend.repository.StylistRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class HolidayManager {

    private final HolidayRepository holidayRepository;

    private final StylistRepository stylistRepository;

    public HolidayManager(
            HolidayRepository holidayRepository,
            StylistRepository stylistRepository) {

        this.holidayRepository = holidayRepository;
        this.stylistRepository = stylistRepository;
    }

    // CREATE
    public Holiday createHoliday(HolidayRequest request) {

        validateDate(request.date());

        String stylistId = request.stylistId();

        if (stylistId != null) {

            if (stylistId.isBlank()
                    || !stylistRepository.existsById(stylistId)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid stylist ID"
                );
            }
        }

        if (holidayRepository.existsByDateAndStylistId(
                request.date(),
                stylistId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Holiday already exists"
            );
        }

        Holiday holiday = new Holiday();

        holiday.setDate(request.date());
        holiday.setReason(request.reason().trim());
        holiday.setStylistId(stylistId);

        return holidayRepository.save(holiday);
    }

    // GET ALL
    public List<Holiday> getAllHolidays() {

        return holidayRepository
                .findAllByOrderByDateAsc();
    }

    // DELETE
    public void deleteHoliday(String id) {

        if (!holidayRepository.existsById(id)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Holiday not found"
            );
        }

        holidayRepository.deleteById(id);
    }

    // CHECK WHETHER A STYLIST HAS A HOLIDAY
    public boolean isHoliday(
            String stylistId,
            LocalDate date) {

        return holidayRepository
                .findByDate(date.toString())
                .stream()
                .anyMatch(holiday ->
                        holiday.getStylistId() == null
                        || Objects.equals(
                            holiday.getStylistId(),
                            stylistId
                        )
                );
    }

    // NEW: Retrieve holidays for a selected date.

    public List<Holiday> getHolidaysForDate(
            LocalDate date) {

        return holidayRepository.findByDate(
                date.toString()
        );
    }

    // NEW: Retrieve salon-wide holiday.

    public Optional<Holiday> getSalonHoliday(
            LocalDate date) {

        return getHolidaysForDate(date)
                .stream()
                .filter(holiday ->
                        holiday.getStylistId() == null
                )
                .findFirst();
    }

    // NEW: Check whether the entire salon is closed.

    public boolean isSalonHoliday(
            LocalDate date) {

        return getSalonHoliday(date)
                .isPresent();
    }

    private void validateDate(String date) {

        try {

            LocalDate.parse(date);

        } catch (DateTimeParseException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid holiday date"
            );
        }
    }
}
package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.ScheduleRequest;
import com.glowstudio.backend.model.BreakPeriod;
import com.glowstudio.backend.model.Stylist;
import com.glowstudio.backend.model.WorkingDay;
import com.glowstudio.backend.repository.StylistRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ScheduleManager {

    private final StylistRepository stylistRepository;

    public ScheduleManager(
            StylistRepository stylistRepository) {

        this.stylistRepository = stylistRepository;
    }

    // GET WEEKLY SCHEDULE
    public List<WorkingDay> getSchedule(String stylistId) {

        Stylist stylist = findStylist(stylistId);

        return stylist.getWeeklySchedule() == null
                ? List.of()
                : stylist.getWeeklySchedule();
    }

    // UPDATE WEEKLY SCHEDULE
    public List<WorkingDay> updateSchedule(
            String stylistId,
            ScheduleRequest request) {

        Stylist stylist = findStylist(stylistId);

        validateSchedule(request.weeklySchedule());

        List<WorkingDay> sortedSchedule =
                request.weeklySchedule()
                        .stream()
                        .sorted(
                            Comparator.comparing(
                                WorkingDay::dayOfWeek
                            )
                        )
                        .toList();

        stylist.setWeeklySchedule(sortedSchedule);

        stylistRepository.save(stylist);

        return sortedSchedule;
    }

    // FIND STYLIST
    private Stylist findStylist(String stylistId) {

        return stylistRepository.findById(stylistId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Stylist not found"
                        ));
    }

    // VALIDATE COMPLETE WEEK
    private void validateSchedule(
            List<WorkingDay> schedule) {

        Set<DayOfWeek> uniqueDays = new HashSet<>();

        for (WorkingDay day : schedule) {

            if (!uniqueDays.add(day.dayOfWeek())) {

                throw badRequest(
                        "Duplicate day: " + day.dayOfWeek()
                );
            }

            validateWorkingDay(day);
        }

        if (uniqueDays.size() != 7) {

            throw badRequest(
                    "All seven days must be configured"
            );
        }
    }

    // VALIDATE ONE DAY
    private void validateWorkingDay(WorkingDay day) {

        // Weekly off
        if (!day.working()) {

            if (day.startTime() != null
                    || day.endTime() != null
                    || !day.breaks().isEmpty()) {

                throw badRequest(
                    "Non-working days cannot have working hours or breaks"
                );
            }

            return;
        }

        LocalTime start = parseTime(day.startTime());
        LocalTime end = parseTime(day.endTime());

        if (!start.isBefore(end)) {

            throw badRequest(
                "Working start time must be before end time"
            );
        }

        validateBreaks(day.breaks(), start, end);
    }

    // VALIDATE BREAKS
    private void validateBreaks(
            List<BreakPeriod> breaks,
            LocalTime workStart,
            LocalTime workEnd) {

        List<BreakPeriod> sortedBreaks =
                new ArrayList<>(breaks);

        sortedBreaks.sort(
                Comparator.comparing(
                    period -> parseTime(period.startTime())
                )
        );

        LocalTime previousEnd = workStart;

        for (BreakPeriod period : sortedBreaks) {

            LocalTime breakStart =
                    parseTime(period.startTime());

            LocalTime breakEnd =
                    parseTime(period.endTime());

            if (!breakStart.isBefore(breakEnd)) {

                throw badRequest(
                    "Break start must be before break end"
                );
            }

            if (breakStart.isBefore(workStart)
                    || breakEnd.isAfter(workEnd)) {

                throw badRequest(
                    "Break must be within working hours"
                );
            }

            if (breakStart.isBefore(previousEnd)) {

                throw badRequest(
                    "Break periods cannot overlap"
                );
            }

            previousEnd = breakEnd;
        }
    }

    // CONVERT STRING TO LOCALTIME
    private LocalTime parseTime(String value) {

        if (value == null
                || !value.matches("\\d{2}:\\d{2}")) {

            throw badRequest(
                    "Time must use HH:mm format"
            );
        }

        try {

            LocalTime time = LocalTime.parse(value);

            if (time.getMinute() % 15 != 0) {

                throw badRequest(
                    "Time must align with 15-minute intervals"
                );
            }

            return time;

        } catch (DateTimeParseException exception) {

            throw badRequest("Invalid time: " + value);
        }
    }

    private ResponseStatusException badRequest(
            String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
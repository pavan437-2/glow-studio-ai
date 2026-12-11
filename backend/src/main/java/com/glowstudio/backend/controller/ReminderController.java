package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.*;

import com.glowstudio.backend.model.ReminderStatus;

import com.glowstudio.backend.service.ReminderService;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/reminders")
public class ReminderController {

    private final ReminderService reminderService;


    public ReminderController(
            ReminderService reminderService
    ) {

        this.reminderService = reminderService;
    }


    // 1. Retrieve upcoming confirmed appointments.

    @GetMapping("/upcoming")
    public ResponseEntity<List<ReminderAppointmentResponse>>
            getUpcomingAppointments(

                    @RequestParam(
                            name = "days",
                            defaultValue = "2"
                    )
                    int days

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(

                        reminderService
                                .getUpcomingAppointments(days)
                );
    }


    // 2. Retrieve reminder statistics.

    @GetMapping("/stats")
    public ResponseEntity<ReminderStatsResponse>
            getStats(

                    @RequestParam(
                            name = "days",
                            defaultValue = "2"
                    )
                    int days

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(
                        reminderService.getStats(days)
                );
    }


    // 3. Retrieve reminder history.

    @GetMapping
    public ResponseEntity<List<ReminderLogResponse>>
            getReminders(

                    @RequestParam(
                            name = "status",
                            required = false
                    )
                    ReminderStatus status,

                    @RequestParam(
                            name = "appointmentId",
                            required = false
                    )
                    String appointmentId

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(

                        reminderService.getReminders(

                                status,

                                appointmentId
                        )
                );
    }


    // 4. Retrieve one reminder.

    @GetMapping("/{reminderId}")
    public ResponseEntity<ReminderLogResponse>
            getReminder(

                    @PathVariable("reminderId")
                    String reminderId

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(

                        reminderService.getReminder(
                                reminderId
                        )
                );
    }


    // 5. Generate reminder draft.

    @PostMapping("/generate")
    public ResponseEntity<ReminderLogResponse>
            generateReminder(

                    @Valid
                    @RequestBody
                    GenerateReminderRequest request,

                    Authentication authentication

            ) {

        ReminderLogResponse response =
                reminderService.generateReminder(

                        request,

                        authentication.getName()
                );

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(response);
    }


    // 6. Edit reminder draft.

    @PatchMapping("/{reminderId}/message")
    public ResponseEntity<ReminderLogResponse>
            updateMessage(

                    @PathVariable("reminderId")
                    String reminderId,

                    @Valid
                    @RequestBody
                    UpdateReminderRequest request

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(

                        reminderService.updateMessage(

                                reminderId,

                                request
                        )
                );
    }


    // 7. Mark reminder as manually sent.

    @PatchMapping("/{reminderId}/mark-sent")
    public ResponseEntity<ReminderLogResponse>
            markAsSent(

                    @PathVariable("reminderId")
                    String reminderId,

                    @Valid
                    @RequestBody
                    MarkReminderSentRequest request,

                    Authentication authentication

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(

                        reminderService.markAsSent(

                                reminderId,

                                request,

                                authentication.getName()
                        )
                );
    }


    // 8. Discard reminder draft.

    @PatchMapping("/{reminderId}/discard")
    public ResponseEntity<ReminderLogResponse>
            discardReminder(

                    @PathVariable("reminderId")
                    String reminderId

            ) {

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(

                        reminderService.discardReminder(
                                reminderId
                        )
                );
    }
}
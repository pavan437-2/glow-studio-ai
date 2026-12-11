package com.glowstudio.backend.service;

import com.glowstudio.backend.ai.client.GeminiClient;
import com.glowstudio.backend.ai.prompt.ReminderPrompt;

import com.glowstudio.backend.dto.*;

import com.glowstudio.backend.model.*;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.ReminderLogRepository;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class ReminderService {

    private static final Logger logger =
            LoggerFactory.getLogger(ReminderService.class);

    private static final ZoneId SALON_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final int MAX_REMINDER_DAYS = 30;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMMM yyyy",
                    Locale.ENGLISH
            );

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern(
                    "hh:mm a",
                    Locale.ENGLISH
            );

    private final AppointmentRepository appointmentRepository;

    private final ReminderLogRepository reminderRepository;

    private final GeminiClient geminiClient;

    private final ObjectMapper objectMapper;


    public ReminderService(

            AppointmentRepository appointmentRepository,

            ReminderLogRepository reminderRepository,

            GeminiClient geminiClient,

            ObjectMapper objectMapper

    ) {

        this.appointmentRepository = appointmentRepository;

        this.reminderRepository = reminderRepository;

        this.geminiClient = geminiClient;

        this.objectMapper = objectMapper;
    }


    // 1. Retrieve upcoming confirmed appointments.

    private List<Appointment> findUpcomingAppointments(
            int days
    ) {

        if (days < 1 || days > MAX_REMINDER_DAYS) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Reminder window must be between 1 and 30 days"
            );
        }

        Instant now = Instant.now();

        Instant end = LocalDate.now(SALON_ZONE)

                .plusDays(days)

                .atStartOfDay(SALON_ZONE)

                .toInstant();

        return appointmentRepository

                .findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                        now,
                        end
                )

                .stream()

                .filter(appointment ->

                        appointment.getStatus()
                                == AppointmentStatus.CONFIRMED
                )

                .toList();
    }


    public List<ReminderAppointmentResponse>
            getUpcomingAppointments(int days) {

        return findUpcomingAppointments(days)

                .stream()

                .map(this::mapUpcomingAppointment)

                .toList();
    }


    // 2. Convert appointment into frontend response.

    private ReminderAppointmentResponse mapUpcomingAppointment(
            Appointment appointment
    ) {

        List<ReminderLog> logs = reminderRepository

                .findByAppointmentIdOrderByCreatedAtDesc(
                        appointment.getId()
                );

        boolean draftExists = logs.stream()

                .anyMatch(log ->

                        log.getStatus() == ReminderStatus.DRAFT

                        && matchesAppointment(log, appointment)
                );

        boolean reminderMarkedSent = logs.stream()

                .anyMatch(log ->

                        log.getStatus() == ReminderStatus.SENT

                        && matchesAppointment(log, appointment)
                );

        return new ReminderAppointmentResponse(

                appointment.getId(),

                appointment.getCustomerName(),

                appointment.getCustomerPhone(),

                appointment.getCustomerEmail(),

                appointment.getServiceName(),

                appointment.getStylistName(),

                appointment.getStartTime(),

                appointment.getEndTime(),

                draftExists,

                reminderMarkedSent
        );
    }


    // 3. Retrieve reminder statistics.

    public ReminderStatsResponse getStats(int days) {

        long upcomingAppointments =
                findUpcomingAppointments(days).size();

        long drafts = reminderRepository.countByStatus(
                ReminderStatus.DRAFT
        );

        long sent = reminderRepository.countByStatus(
                ReminderStatus.SENT
        );

        long discarded = reminderRepository.countByStatus(
                ReminderStatus.DISCARDED
        );

        return new ReminderStatsResponse(

                upcomingAppointments,

                drafts,

                sent,

                discarded
        );
    }


    // 4. Generate a new reminder draft.

    public ReminderLogResponse generateReminder(

            GenerateReminderRequest request,

            String adminEmail

    ) {

        Appointment appointment = getEligibleAppointment(
                request.appointmentId()
        );


        // Reuse an existing draft when its appointment
        // details, language and channel still match.

        Optional<ReminderLog> existingDraft =
                reminderRepository

                        .findByAppointmentIdOrderByCreatedAtDesc(
                                appointment.getId()
                        )

                        .stream()

                        .filter(log ->

                                log.getStatus()
                                        == ReminderStatus.DRAFT

                                && matchesAppointment(
                                        log,
                                        appointment
                                )

                                && log.getLanguage()
                                        == request.language()

                                && log.getChannel()
                                        == request.channel()
                        )

                        .findFirst();

        if (existingDraft.isPresent()) {

            return mapReminder(
                    existingDraft.get()
            );
        }


        String message;

        boolean aiGenerated = false;

        try {

            message = generateAiMessage(

                    appointment,

                    request.language(),

                    request.channel()
            );

            if (message.isBlank()
                    || message.length() > 2000) {

                message = generateFallbackMessage(

                        appointment,

                        request.language()
                );

            } else {

                aiGenerated = true;
            }

        } catch (Exception exception) {

            logger.warn(

                    "Reminder AI generation failed: {}",

                    exception.getClass().getSimpleName()
            );

            message = generateFallbackMessage(

                    appointment,

                    request.language()
            );
        }


        // Recheck appointment after Gemini returns.

        Appointment latestAppointment =
                getEligibleAppointment(
                        appointment.getId()
                );

        if (!sameAppointmentDetails(
                appointment,
                latestAppointment
        )) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Appointment changed during reminder generation. Please try again."
            );
        }


        Instant now = Instant.now();

        ReminderLog log = new ReminderLog();

        log.setAppointmentId(appointment.getId());

        log.setCustomerName(
                appointment.getCustomerName()
        );

        log.setServiceName(
                appointment.getServiceName()
        );

        log.setStylistName(
                appointment.getStylistName()
        );

        log.setAppointmentStartTime(
                appointment.getStartTime()
        );

        log.setMessage(message);

        log.setLanguage(request.language());

        log.setChannel(request.channel());

        log.setStatus(ReminderStatus.DRAFT);

        log.setAiGenerated(aiGenerated);

        log.setManuallyEdited(false);

        log.setCreatedBy(adminEmail);

        log.setCreatedAt(now);

        log.setUpdatedAt(now);

        return mapReminder(
                saveReminder(log)
        );
    }


    // 5. Generate reminder using Gemini.

    private String generateAiMessage(

            Appointment appointment,

            ReminderLanguage language,

            ReminderChannel channel

    ) {

        // Customer contact information is not sent
        // to the AI provider.

        Map<String, Object> appointmentDetails = Map.of(

                "salonName",
                "Glow Studio",

                "customerFirstName",
                getFirstName(
                        appointment.getCustomerName()
                ),

                "service",
                Objects.requireNonNullElse(
                        appointment.getServiceName(),
                        "Salon service"
                ),

                "stylist",
                Objects.requireNonNullElse(
                        appointment.getStylistName(),
                        "Your stylist"
                ),

                "appointmentDate",
                formatAppointmentDate(
                        appointment.getStartTime()
                ),

                "appointmentTime",
                formatAppointmentTime(
                        appointment.getStartTime()
                ),

                "timeZone",
                "IST"
        );

        String detailsJson =
                objectMapper.writeValueAsString(
                        appointmentDetails
                );

        String userPrompt =
                ReminderPrompt.buildUserPrompt(

                        detailsJson,

                        language,

                        channel
                );

        Map<String, Object> response =
                geminiClient.generateText(

                        ReminderPrompt.SYSTEM_INSTRUCTION,

                        userPrompt
                );

        return extractGeneratedText(response);
    }


    // 6. Extract Gemini response.

    private String extractGeneratedText(
            Map<String, Object> response
    ) {

        if (response == null) {

            return "";
        }

        Object candidatesObject =
                response.get("candidates");

        if (!(candidatesObject
                instanceof List<?> candidates)

                || candidates.isEmpty()) {

            return "";
        }

        Object candidateObject =
                candidates.getFirst();

        if (!(candidateObject
                instanceof Map<?, ?> candidate)) {

            return "";
        }

        Object finishReason =
                candidate.get("finishReason");

        if (finishReason != null

                && !"STOP".equals(finishReason)) {

            return "";
        }

        Object contentObject =
                candidate.get("content");

        if (!(contentObject
                instanceof Map<?, ?> content)) {

            return "";
        }

        Object partsObject =
                content.get("parts");

        if (!(partsObject
                instanceof List<?> parts)) {

            return "";
        }

        StringBuilder message =
                new StringBuilder();

        for (Object partObject : parts) {

            if (partObject instanceof Map<?, ?> part) {

                if (Boolean.TRUE.equals(
                        part.get("thought")
                )) {

                    continue;
                }

                Object textObject =
                        part.get("text");

                if (textObject instanceof String text

                        && !text.isBlank()) {

                    message.append(text)
                            .append("\n");
                }
            }
        }

        return message.toString().trim();
    }


    // 7. Generate fallback reminder without Gemini.

    private String generateFallbackMessage(

            Appointment appointment,

            ReminderLanguage language

    ) {

        String name = getFirstName(
                appointment.getCustomerName()
        );

        String service = Objects.requireNonNullElse(

                appointment.getServiceName(),

                "Salon service"
        );

        String stylist = Objects.requireNonNullElse(

                appointment.getStylistName(),

                "Your stylist"
        );

        String date = formatAppointmentDate(
                appointment.getStartTime()
        );

        String time = formatAppointmentTime(
                appointment.getStartTime()
        );

        return switch (language) {

            case ENGLISH -> """

                    Hi %s! This is a friendly reminder from Glow Studio.

                    Your %s appointment is scheduled for %s at %s IST with %s.

                    We look forward to seeing you!

                    """.formatted(

                    name,
                    service,
                    date,
                    time,
                    stylist

            ).trim();


            case HINDI -> """

                    नमस्ते %s!

                    Glow Studio की ओर से आपके अपॉइंटमेंट की याद दिलाना चाहते हैं।

                    आपका %s अपॉइंटमेंट %s को %s IST पर %s के साथ निर्धारित है।

                    हमें आपका इंतजार रहेगा!

                    """.formatted(

                    name,
                    service,
                    date,
                    time,
                    stylist

            ).trim();


            case HINGLISH -> """

                    Hi %s!

                    Glow Studio ki taraf se ek friendly reminder.

                    Aapka %s appointment %s ko %s IST par %s ke saath scheduled hai.

                    See you soon!

                    """.formatted(

                    name,
                    service,
                    date,
                    time,
                    stylist

            ).trim();
        };
    }


    // 8. Retrieve reminder history.

    public List<ReminderLogResponse> getReminders(

            ReminderStatus status,

            String appointmentId

    ) {

        List<ReminderLog> logs;

        if (appointmentId != null
                && !appointmentId.isBlank()) {

            logs = reminderRepository

                    .findByAppointmentIdOrderByCreatedAtDesc(
                            appointmentId.trim()
                    );

        } else if (status != null) {

            logs = reminderRepository

                    .findByStatusOrderByCreatedAtDesc(
                            status
                    );

        } else {

            logs = reminderRepository
                    .findAllByOrderByCreatedAtDesc();
        }

        return logs.stream()

                .filter(log ->

                        status == null

                        || log.getStatus() == status
                )

                .map(this::mapReminder)

                .toList();
    }


    // 9. Retrieve a single reminder.

    public ReminderLogResponse getReminder(
            String reminderId
    ) {

        return mapReminder(
                findReminder(reminderId)
        );
    }


    // 10. Edit a reminder draft.

    public ReminderLogResponse updateMessage(

            String reminderId,

            UpdateReminderRequest request

    ) {

        ReminderLog log =
                findReminder(reminderId);

        requireDraft(log);

        validateCurrentAppointment(log);

        String updatedMessage =
                request.message().trim();

        if (updatedMessage.isBlank()
                || updatedMessage.length() > 2000) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Reminder message must contain 1 to 2000 characters"
            );
        }

        if (!Objects.equals(
                log.getMessage(),
                updatedMessage
        )) {

            log.setMessage(updatedMessage);

            log.setManuallyEdited(true);

            log.setUpdatedAt(Instant.now());

            log = saveReminder(log);
        }

        return mapReminder(log);
    }


    // 11. Mark reminder as manually sent.

    public ReminderLogResponse markAsSent(

            String reminderId,

            MarkReminderSentRequest request,

            String adminEmail

    ) {

        if (!request.sentManually()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Please confirm that the reminder was sent manually"
            );
        }

        ReminderLog log =
                findReminder(reminderId);


        // Repeated confirmation must not overwrite
        // the original sending history.

        if (log.getStatus() == ReminderStatus.SENT) {

            if (log.getChannel() != request.channel()) {

                throw new ResponseStatusException(

                        HttpStatus.CONFLICT,

                        "Reminder was already marked as sent using another channel"
                );
            }

            return mapReminder(log);
        }

        requireDraft(log);

        validateCurrentAppointment(log);

        Instant now = Instant.now();

        log.setStatus(ReminderStatus.SENT);

        log.setChannel(request.channel());

        log.setSentBy(adminEmail);

        log.setSentAt(now);

        log.setUpdatedAt(now);

        return mapReminder(
                saveReminder(log)
        );
    }


    // 12. Discard a reminder draft.

    public ReminderLogResponse discardReminder(
            String reminderId
    ) {

        ReminderLog log =
                findReminder(reminderId);

        if (log.getStatus()
                == ReminderStatus.DISCARDED) {

            return mapReminder(log);
        }

        requireDraft(log);

        log.setStatus(
                ReminderStatus.DISCARDED
        );

        log.setUpdatedAt(
                Instant.now()
        );

        return mapReminder(
                saveReminder(log)
        );
    }


    // 13. Validate appointment eligibility.

    private Appointment getEligibleAppointment(
            String appointmentId
    ) {

        Appointment appointment =
                appointmentRepository

                        .findById(appointmentId)

                        .orElseThrow(() ->

                                new ResponseStatusException(

                                        HttpStatus.NOT_FOUND,

                                        "Appointment not found"
                                )
                        );

        if (appointment.getStatus()
                != AppointmentStatus.CONFIRMED) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Reminders are only available for confirmed appointments"
            );
        }

        if (appointment.getStartTime() == null

                || !appointment.getStartTime()
                        .isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Appointment has already started or passed"
            );
        }

        return appointment;
    }


    // 14. Detect outdated reminder drafts.

    private void validateCurrentAppointment(
            ReminderLog log
    ) {

        Appointment appointment =
                getEligibleAppointment(
                        log.getAppointmentId()
                );

        if (!matchesAppointment(log, appointment)) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Appointment details have changed. Discard this draft and generate a new reminder."
            );
        }
    }


    private boolean matchesAppointment(

            ReminderLog log,

            Appointment appointment

    ) {

        return Objects.equals(

                log.getAppointmentStartTime(),

                appointment.getStartTime()

        ) && Objects.equals(

                log.getCustomerName(),

                appointment.getCustomerName()

        ) && Objects.equals(

                log.getServiceName(),

                appointment.getServiceName()

        ) && Objects.equals(

                log.getStylistName(),

                appointment.getStylistName()
        );
    }


    private boolean sameAppointmentDetails(

            Appointment original,

            Appointment latest

    ) {

        return Objects.equals(

                original.getStartTime(),

                latest.getStartTime()

        ) && Objects.equals(

                original.getCustomerName(),

                latest.getCustomerName()

        ) && Objects.equals(

                original.getServiceName(),

                latest.getServiceName()

        ) && Objects.equals(

                original.getStylistName(),

                latest.getStylistName()
        );
    }


    // 15. Retrieve reminder from MongoDB.

    private ReminderLog findReminder(
            String reminderId
    ) {

        return reminderRepository

                .findById(reminderId)

                .orElseThrow(() ->

                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Reminder not found"
                        )
                );
    }


    // 16. Ensure reminder is editable.

    private void requireDraft(
            ReminderLog log
    ) {

        if (log.getStatus()
                != ReminderStatus.DRAFT) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Only reminder drafts can be modified"
            );
        }
    }


    // 17. Save reminder safely.

    private ReminderLog saveReminder(
            ReminderLog log
    ) {

        try {

            return reminderRepository.save(log);

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Reminder was updated by another request. Please refresh and try again."
            );
        }
    }


    // 18. Format customer name.

    private String getFirstName(String name) {

        if (name == null || name.isBlank()) {

            return "Customer";
        }

        return name.trim()
                .split("\\s+")[0];
    }


    // 19. Format appointment date and time.

    private String formatAppointmentDate(
            Instant startTime
    ) {

        return startTime

                .atZone(SALON_ZONE)

                .format(DATE_FORMAT);
    }


    private String formatAppointmentTime(
            Instant startTime
    ) {

        return startTime

                .atZone(SALON_ZONE)

                .format(TIME_FORMAT);
    }


    // 20. Convert database model into response DTO.

    private ReminderLogResponse mapReminder(
            ReminderLog log
    ) {

        return new ReminderLogResponse(

                log.getId(),

                log.getAppointmentId(),

                log.getCustomerName(),

                log.getServiceName(),

                log.getStylistName(),

                log.getAppointmentStartTime(),

                log.getMessage(),

                log.getLanguage(),

                log.getChannel(),

                log.getStatus(),

                log.isAiGenerated(),

                log.isManuallyEdited(),

                log.getCreatedBy(),

                log.getSentBy(),

                log.getCreatedAt(),

                log.getUpdatedAt(),

                log.getSentAt()
        );
    }
}
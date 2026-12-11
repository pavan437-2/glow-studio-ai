package com.glowstudio.backend.service;

import com.glowstudio.backend.ai.client.GeminiClient;
import com.glowstudio.backend.ai.prompt.MorningBriefingPrompt;

import com.glowstudio.backend.dto.DayViewResponse;
import com.glowstudio.backend.dto.DayViewStatsResponse;
import com.glowstudio.backend.dto.DayViewAppointmentResponse;
import com.glowstudio.backend.dto.StylistDayViewResponse;
import com.glowstudio.backend.dto.MorningBriefingStats;
import com.glowstudio.backend.dto.MorningBriefingResponse;
import com.glowstudio.backend.dto.StylistBriefingResponse;

import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.DayViewSlotStatus;
import com.glowstudio.backend.model.HandoverStatus;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.HandoverRequestRepository;

import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class MorningBriefingService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    MorningBriefingService.class
            );

    private static final ZoneId SALON_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final AdminDayViewService adminDayViewService;

    private final AppointmentRepository appointmentRepository;

    private final HandoverRequestRepository handoverRepository;

    private final GeminiClient geminiClient;

    private final ObjectMapper objectMapper;


    public MorningBriefingService(

            AdminDayViewService adminDayViewService,

            AppointmentRepository appointmentRepository,

            HandoverRequestRepository handoverRepository,

            GeminiClient geminiClient,

            ObjectMapper objectMapper

    ) {

        this.adminDayViewService =
                adminDayViewService;

        this.appointmentRepository =
                appointmentRepository;

        this.handoverRepository =
                handoverRepository;

        this.geminiClient =
                geminiClient;

        this.objectMapper =
                objectMapper;
    }


    // 1. Retrieve today's actual salon statistics.

    public MorningBriefingStats getTodayStats() {

        LocalDate today =
                LocalDate.now(SALON_ZONE);

        DayViewResponse dayView =
                adminDayViewService.getDayView(
                        today,
                        null
                );

        DayViewStatsResponse dayStats =
                dayView.stats();


        // Calculate individual stylist workload.

        List<StylistBriefingResponse> stylistBriefings =
                new ArrayList<>();

        long availableSlotUnits = 0;

        for (StylistDayViewResponse stylist
                : dayView.stylists()) {

            StylistBriefingResponse briefing =
                    buildStylistBriefing(
                            stylist,
                            dayView.slotDurationMinutes()
                    );

            stylistBriefings.add(briefing);

            availableSlotUnits += stylist.slots()
                    .stream()
                    .filter(slot ->
                            slot.status()
                                    == DayViewSlotStatus.AVAILABLE
                    )
                    .count();
        }


        // Count working and unavailable stylists.

        long totalStylists =
                stylistBriefings.size();

        long workingStylists =
                stylistBriefings.stream()
                        .filter(
                                StylistBriefingResponse::workingToday
                        )
                        .count();

        long unavailableStylists =
                totalStylists - workingStylists;


        // Identify busiest stylist by booked duration.
        // Return all tied stylists if necessary.

        int maximumBookedMinutes =
                stylistBriefings.stream()
                        .mapToInt(
                                StylistBriefingResponse::bookedMinutes
                        )
                        .max()
                        .orElse(0);

        String busiestStylist = null;

        if (maximumBookedMinutes > 0) {

            busiestStylist =
                    stylistBriefings.stream()

                            .filter(stylist ->
                                    stylist.bookedMinutes()
                                            == maximumBookedMinutes
                            )

                            .map(
                                    StylistBriefingResponse::stylistName
                            )

                            .filter(Objects::nonNull)

                            .collect(
                                    Collectors.joining(", ")
                            );
        }


        // Count no-show appointments explicitly.

        Instant dayStart = today
                .atStartOfDay(SALON_ZONE)
                .toInstant();

        Instant dayEnd = today
                .plusDays(1)
                .atStartOfDay(SALON_ZONE)
                .toInstant();

        long noShowAppointments =
                appointmentRepository

                        .findByStartTimeLessThanAndEndTimeGreaterThanOrderByStartTimeAsc(
                                dayEnd,
                                dayStart
                        )

                        .stream()

                        .filter(appointment ->
                                appointment.getStatus()
                                        == AppointmentStatus.NO_SHOW
                        )

                        .count();


        // Count unresolved customer handovers.

        long openHandovers =
                handoverRepository.countByStatus(
                        HandoverStatus.OPEN
                );

        long inProgressHandovers =
                handoverRepository.countByStatus(
                        HandoverStatus.IN_PROGRESS
                );

        long pendingHandovers =
                openHandovers + inProgressHandovers;


        // Return verified salon statistics.

        return new MorningBriefingStats(

                today,

                SALON_ZONE.getId(),

                dayView.salonClosed(),

                dayView.closureReason(),

                dayStats.totalAppointments(),

                dayStats.confirmedAppointments(),

                dayStats.completedAppointments(),

                dayStats.cancelledAppointments(),

                noShowAppointments,

                dayStats.expectedRevenue(),

                totalStylists,

                workingStylists,

                unavailableStylists,

                busiestStylist,

                availableSlotUnits,

                openHandovers,

                inProgressHandovers,

                pendingHandovers,

                List.copyOf(stylistBriefings)
        );
    }


    // 2. Calculate workload for one stylist.

    private StylistBriefingResponse buildStylistBriefing(

            StylistDayViewResponse stylist,

            int slotDurationMinutes

    ) {

        List<DayViewAppointmentResponse> appointments =
                stylist.appointments();

        long confirmedAppointments =
                appointments.stream()

                        .filter(appointment ->
                                appointment.status()
                                        == AppointmentStatus.CONFIRMED
                        )

                        .count();

        long completedAppointments =
                appointments.stream()

                        .filter(appointment ->
                                appointment.status()
                                        == AppointmentStatus.COMPLETED
                        )

                        .count();


        // Count confirmed and completed service duration.

        int bookedMinutes =
                appointments.stream()

                        .filter(appointment ->

                                appointment.status()
                                        == AppointmentStatus.CONFIRMED

                                || appointment.status()
                                        == AppointmentStatus.COMPLETED
                        )

                        .mapToInt(
                                DayViewAppointmentResponse::durationMinutes
                        )

                        .sum();


        // Count remaining available schedule minutes.

        int availableMinutes =
                (int) stylist.slots()

                        .stream()

                        .filter(slot ->
                                slot.status()
                                        == DayViewSlotStatus.AVAILABLE
                        )

                        .count()

                        * slotDurationMinutes;


        String availabilityStatus =
                stylist.working()

                        ? "WORKING"

                        : Objects.requireNonNullElse(
                                stylist.unavailableReason(),
                                "UNAVAILABLE"
                        );


        return new StylistBriefingResponse(

                stylist.stylistId(),

                stylist.stylistName(),

                stylist.working(),

                availabilityStatus,

                appointments.size(),

                confirmedAppointments,

                completedAppointments,

                bookedMinutes,

                availableMinutes
        );
    }


    // 3. Generate AI morning briefing.

    public MorningBriefingResponse generateBriefing() {

        MorningBriefingStats stats =
                getTodayStats();

        try {

            // Only aggregate operational data is sent.
            // No customer phone numbers or emails.

            String statisticsJson =
                    objectMapper.writeValueAsString(
                            stats
                    );

            String userPrompt =
                    MorningBriefingPrompt.buildUserPrompt(
                            statisticsJson
                    );

            Map<String, Object> response =
                    geminiClient.generateText(

                            MorningBriefingPrompt.SYSTEM_INSTRUCTION,

                            userPrompt
                    );

            String summary =
                    extractGeneratedText(response);

            if (summary.isBlank()) {

                return createFallbackResponse(
                        stats
                );
            }

            return new MorningBriefingResponse(

                    stats,

                    summary,

                    true,

                    "AI morning briefing generated successfully",

                    Instant.now()
            );

        } catch (Exception exception) {

            // Preserve dashboard functionality if AI fails.

            logger.warn(

                    "Morning briefing AI generation failed: {}",

                    exception.getClass().getSimpleName()
            );

            return createFallbackResponse(
                    stats
            );
        }
    }


    // 4. Extract generated text from Gemini response.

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


        // Reject incomplete or blocked responses.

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

        StringBuilder result =
                new StringBuilder();

        for (Object partObject : parts) {

            if (partObject
                    instanceof Map<?, ?> part) {

                // Ignore internal thought parts.

                if (Boolean.TRUE.equals(
                        part.get("thought")
                )) {

                    continue;
                }

                Object textObject =
                        part.get("text");

                if (textObject
                        instanceof String text

                        && !text.isBlank()) {

                    result.append(text)
                            .append("\n");
                }
            }
        }

        return result.toString().trim();
    }


    // 5. Generate fallback briefing without Gemini.

    private MorningBriefingResponse createFallbackResponse(

            MorningBriefingStats stats

    ) {

        StringBuilder summary =
                new StringBuilder();

        summary.append(
                "Good morning, Anjali!\n\n"
        );

        summary.append(
                "Today's Summary:\n"
        );

        if (stats.salonClosed()) {

            summary.append(
                    "The salon is marked as closed today."
            );

            if (stats.closureReason() != null

                    && !stats.closureReason().isBlank()) {

                summary.append(" Reason: ")

                        .append(stats.closureReason())

                        .append(".");
            }

            summary.append("\n");

        } else if (stats.totalAppointments() == 0) {

            summary.append(
                    "There are currently no appointments recorded for today.\n"
            );

        } else {

            summary.append(
                    "There are "
            )

                    .append(stats.totalAppointments())

                    .append(" appointments recorded today, including ")

                    .append(stats.confirmedAppointments())

                    .append(" confirmed and ")

                    .append(stats.completedAppointments())

                    .append(" completed appointments.\n");
        }

        summary.append(
                "Expected revenue: ₹"
        )

                .append(
                        stats.expectedRevenue().toPlainString()
                )

                .append(".\n\n");


        // Stylist workload.

        summary.append(
                "Stylist Workload:\n"
        );

        summary.append(
                stats.workingStylists()
        )

                .append(" of ")

                .append(stats.totalStylists())

                .append(" listed stylists are scheduled to work today.\n");

        if (stats.busiestStylist() != null

                && !stats.busiestStylist().isBlank()) {

            summary.append(
                    "Highest booked workload: "
            )

                    .append(stats.busiestStylist())

                    .append(".\n");
        }

        summary.append(
                "Remaining available 15-minute schedule units: "
        )

                .append(stats.availableSlotUnits())

                .append(".\n\n");


        // Recommended actions.

        summary.append(
                "Recommended Actions:\n"
        );

        int actionNumber = 1;

        if (stats.pendingHandovers() > 0) {

            summary.append(actionNumber++)

                    .append(". Review ")

                    .append(stats.pendingHandovers())

                    .append(" pending customer handover requests.\n");
        }

        if (stats.salonClosed()

                && stats.confirmedAppointments() > 0) {

            summary.append(actionNumber++)

                    .append(". Review confirmed appointments affected by the salon closure.\n");

        } else if (stats.confirmedAppointments() > 0) {

            summary.append(actionNumber++)

                    .append(". Review confirmed appointments and prepare the required services.\n");
        }

        if (!stats.salonClosed()

                && stats.availableSlotUnits() > 0) {

            summary.append(actionNumber++)

                    .append(". Review available stylist capacity for additional bookings.\n");
        }

        if (actionNumber == 1) {

            summary.append(
                    "1. Review the appointment calendar and monitor new customer requests.\n"
            );
        }


        return new MorningBriefingResponse(

                stats,

                summary.toString().trim(),

                false,

                "AI summary unavailable. Showing a summary based on verified salon statistics.",

                Instant.now()
        );
    }
}
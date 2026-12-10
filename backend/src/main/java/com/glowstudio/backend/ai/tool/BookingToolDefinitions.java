package com.glowstudio.backend.ai.tool;

import com.glowstudio.backend.ai.rag.tool.KnowledgeToolDefinitions;

import java.util.List;
import java.util.Map;

public final class BookingToolDefinitions {

    private BookingToolDefinitions() {
    }

    // Read-only tools for development testing.

    public static List<Map<String, Object>> getTools() {

        return List.of(

                Map.of(

                        "functionDeclarations",

                        List.of(

                                getServicesTool(),

                                getEligibleStylistsTool(),

                                getAvailabilityTool(),

                                KnowledgeToolDefinitions.searchKnowledge()
                        )
                )
        );
    }

    // Existing session tools without appointment access.

    public static List<Map<String, Object>> getSessionTools() {

        return getSessionTools(false);
    }

    // Session tools based on appointment authorization.

    public static List<Map<String, Object>> getSessionTools(

            boolean appointmentVerified

    ) {

        if (!appointmentVerified) {

            return List.of(

                    Map.of(

                            "functionDeclarations",

                            List.of(

                                    getServicesTool(),

                                    getEligibleStylistsTool(),

                                    getAvailabilityTool(),

                                    prepareBookingTool(),

                                    KnowledgeToolDefinitions.searchKnowledge(),

                                    HandoverToolDefinitions.prepareHandover()
                            )
                    )
            );
        }

        return List.of(

                Map.of(

                        "functionDeclarations",

                        List.of(

                                getServicesTool(),

                                getEligibleStylistsTool(),

                                getAvailabilityTool(),

                                prepareBookingTool(),

                                getVerifiedAppointmentTool(),

                                getRescheduleAvailabilityTool(),

                                prepareCancellationTool(),

                                prepareRescheduleTool(),

                                KnowledgeToolDefinitions.searchKnowledge(),

                                HandoverToolDefinitions.prepareHandover()
                        )
                )
        );
    }

    // 1. Retrieve active salon services.

    private static Map<String, Object> getServicesTool() {

        return Map.of(

                "name", "get_services",

                "description",
                "Retrieve active salon services, prices and durations.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of()
                )
        );
    }

    // 2. Retrieve eligible stylists.

    private static Map<String, Object>
            getEligibleStylistsTool() {

        return Map.of(

                "name", "get_eligible_stylists",

                "description",
                "Retrieve active stylists eligible to perform a service.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of(

                                "serviceId", Map.of(

                                        "type", "STRING",

                                        "description",
                                        "Actual service ID returned by get_services"
                                )
                        ),

                        "required", List.of("serviceId")
                )
        );
    }

    // 3. Retrieve available appointment slots.

    private static Map<String, Object>
            getAvailabilityTool() {

        return Map.of(

                "name", "get_availability",

                "description",
                "Retrieve available appointment slots for a service and stylist.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of(

                                "serviceId", Map.of(
                                        "type", "STRING"
                                ),

                                "stylistId", Map.of(
                                        "type", "STRING"
                                ),

                                "date", Map.of(

                                        "type", "STRING",

                                        "description",
                                        "Salon date in yyyy-MM-dd format"
                                )
                        ),

                        "required", List.of(

                                "serviceId",

                                "stylistId",

                                "date"
                        )
                )
        );
    }

    // 4. Prepare a new appointment.

    private static Map<String, Object>
            prepareBookingTool() {

        return Map.of(

                "name", "prepare_booking",

                "description",
                "Prepare a new appointment for explicit customer confirmation. "
                        + "This tool does not create an appointment.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of(

                                "customerName", Map.of(
                                        "type", "STRING"
                                ),

                                "customerPhone", Map.of(
                                        "type", "STRING"
                                ),

                                "customerEmail", Map.of(
                                        "type", "STRING"
                                ),

                                "serviceId", Map.of(
                                        "type", "STRING"
                                ),

                                "stylistId", Map.of(
                                        "type", "STRING"
                                ),

                                "startTime", Map.of(

                                        "type", "STRING",

                                        "description",
                                        "Exact ISO-8601 start time returned by availability"
                                ),

                                "notes", Map.of(
                                        "type", "STRING"
                                )
                        ),

                        "required", List.of(

                                "customerName",

                                "customerPhone",

                                "serviceId",

                                "stylistId",

                                "startTime"
                        )
                )
        );
    }

    // 5. Retrieve the verified appointment.

    private static Map<String, Object>
            getVerifiedAppointmentTool() {

        return Map.of(

                "name", "get_verified_appointment",

                "description",
                "Retrieve the appointment already verified "
                        + "for the current chat session. "
                        + "Do not request appointment credentials.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of()
                )
        );
    }

    // 6. Retrieve alternative rescheduling slots.

    private static Map<String, Object>
            getRescheduleAvailabilityTool() {

        return Map.of(

                "name", "get_reschedule_availability",

                "description",
                "Retrieve alternative available slots for the "
                        + "verified appointment, keeping its existing "
                        + "service, stylist and duration.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of(

                                "date", Map.of(

                                        "type", "STRING",

                                        "description",
                                        "Requested salon date in yyyy-MM-dd format"
                                )
                        ),

                        "required", List.of("date")
                )
        );
    }

    // 7. Prepare appointment cancellation.

    private static Map<String, Object>
            prepareCancellationTool() {

        return Map.of(

                "name", "prepare_cancellation",

                "description",
                "Prepare cancellation of the verified appointment "
                        + "for explicit customer confirmation. "
                        + "Does not cancel the appointment.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of()
                )
        );
    }

    // 8. Prepare appointment rescheduling.

    private static Map<String, Object>
            prepareRescheduleTool() {

        return Map.of(

                "name", "prepare_reschedule",

                "description",
                "Prepare rescheduling of the verified appointment. "
                        + "Use an exact available start time returned "
                        + "by get_reschedule_availability. "
                        + "Does not modify the appointment.",

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of(

                                "startTime", Map.of(

                                        "type", "STRING",

                                        "description",
                                        "Exact ISO-8601 start time from availability"
                                )
                        ),

                        "required", List.of("startTime")
                )
        );
    }
}
package com.glowstudio.backend.ai.tool;

import java.util.List;
import java.util.Map;

public final class BookingToolDefinitions {

    private BookingToolDefinitions() {
    }

    public static List<Map<String, Object>> getTools() {

        return List.of(

                Map.of(
                        "functionDeclarations",
                        List.of(
                                getServicesTool(),
                                getEligibleStylistsTool(),
                                getAvailabilityTool()
                        )
                )
        );
    }

    // 1. Retrieve active salon services

    private static Map<String, Object> getServicesTool() {

        return Map.of(

                "name", "get_services",

                "description",
                """
                Retrieve all active services offered by Glow Studio,
                including service IDs, names, descriptions,
                duration in minutes and prices in INR.
                Use this tool before selecting a service.
                """,

                "parameters",
                Map.of(
                        "type", "OBJECT",
                        "properties", Map.of()
                )
        );
    }

    // 2. Retrieve eligible stylists

    private static Map<String, Object> getEligibleStylistsTool() {

        return Map.of(

                "name", "get_eligible_stylists",

                "description",
                """
                Retrieve active stylists who are qualified to
                perform the selected salon service.
                Use an actual service ID returned by get_services.
                Never invent service IDs.
                """,

                "parameters",
                Map.of(

                        "type", "OBJECT",

                        "properties",
                        Map.of(

                                "serviceId",
                                Map.of(
                                        "type", "STRING",
                                        "description",
                                        "Actual ID of the selected service"
                                )
                        ),

                        "required",
                        List.of("serviceId")
                )
        );
    }

    // 3. Retrieve available appointment slots

    private static Map<String, Object> getAvailabilityTool() {

        return Map.of(

                "name", "get_availability",

                "description",
                """
                Retrieve real available appointment slots
                for a selected service, stylist and date.

                Availability considers working hours, weekly offs,
                breaks, holidays and existing reservations.

                Interpret dates using Asia/Kolkata timezone.
                Never invent available appointment slots.
                """,

                "parameters",
                Map.of(

                        "type", "OBJECT",

                        "properties",
                        Map.of(

                                "serviceId",
                                Map.of(
                                        "type", "STRING",
                                        "description",
                                        "Actual selected service ID"
                                ),

                                "stylistId",
                                Map.of(
                                        "type", "STRING",
                                        "description",
                                        "Actual eligible stylist ID"
                                ),

                                "date",
                                Map.of(
                                        "type", "STRING",
                                        "description",
                                        "Appointment date in YYYY-MM-DD format"
                                )
                        ),

                        "required",
                        List.of(
                                "serviceId",
                                "stylistId",
                                "date"
                        )
                )
        );
    }
}
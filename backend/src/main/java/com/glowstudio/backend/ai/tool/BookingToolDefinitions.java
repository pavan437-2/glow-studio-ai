package com.glowstudio.backend.ai.tool;

import java.util.List;
import java.util.Map;

public final class BookingToolDefinitions {

    private BookingToolDefinitions() {
    }

    // Read-only tools for the existing test-tools endpoint.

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

    // Tools available for persistent chat sessions.

    public static List<Map<String, Object>> getSessionTools() {

        return List.of(
                Map.of(
                        "functionDeclarations",
                        List.of(
                                getServicesTool(),
                                getEligibleStylistsTool(),
                                getAvailabilityTool(),
                                prepareBookingTool()
                        )
                )
        );
    }

    // Tool 1: Retrieve active salon services.

    private static Map<String, Object> getServicesTool() {

        return Map.of(

                "name",
                "get_services",

                "description",
                """
                Retrieve all active salon services with their
                actual service IDs, names, descriptions,
                prices and durations.
                Use this tool when customers ask about
                available services, prices or service duration.
                """,

                "parameters",
                Map.of(
                        "type", "OBJECT",
                        "properties", Map.of()
                )
        );
    }

    // Tool 2: Retrieve eligible stylists for a service.

    private static Map<String, Object> getEligibleStylistsTool() {

        return Map.of(

                "name",
                "get_eligible_stylists",

                "description",
                """
                Retrieve active stylists who are qualified
                to perform the selected salon service.
                Use the actual service ID returned by
                get_services.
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
                                        "Actual service ID returned by get_services"
                                )
                        ),

                        "required",
                        List.of("serviceId")
                )
        );
    }

    // Tool 3: Retrieve live appointment availability.

    private static Map<String, Object> getAvailabilityTool() {

        return Map.of(

                "name",
                "get_availability",

                "description",
                """
                Retrieve actual available appointment slots
                for a selected service, stylist and date.

                Availability considers working hours,
                weekly offs, breaks, holidays and
                existing appointment reservations.

                Use this tool before suggesting appointment
                times or preparing a booking.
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
                                        "Actual service ID returned by get_services"
                                ),

                                "stylistId",
                                Map.of(
                                        "type", "STRING",
                                        "description",
                                        "Actual stylist ID returned by get_eligible_stylists"
                                ),

                                "date",
                                Map.of(
                                        "type", "STRING",
                                        "description",
                                        "Appointment date in YYYY-MM-DD format using Asia/Kolkata timezone"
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

    // Tool 4: Prepare an appointment for confirmation.
    // This tool does not create an actual appointment.

    private static Map<String, Object> prepareBookingTool() {

        Map<String, Object> properties =
                Map.of(

                        "customerName",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Customer's full name"
                        ),

                        "customerPhone",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Customer's phone number"
                        ),

                        "customerEmail",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Optional customer email address"
                        ),

                        "serviceId",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Actual service ID returned by get_services"
                        ),

                        "stylistId",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Actual stylist ID returned by get_eligible_stylists"
                        ),

                        "startTime",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Exact ISO-8601 startTime returned by get_availability"
                        ),

                        "notes",
                        Map.of(
                                "type", "STRING",
                                "description",
                                "Optional appointment notes"
                        )
                );

        return Map.of(

                "name",
                "prepare_booking",

                "description",
                """
                Prepare an appointment for explicit customer confirmation.

                This tool does not create an appointment.

                Use only after retrieving live availability
                and collecting all required customer information.

                Never invent customer details, service IDs,
                stylist IDs or appointment times.

                The customer must explicitly confirm the
                prepared action through the application.
                """,

                "parameters",
                Map.of(

                        "type", "OBJECT",

                        "properties", properties,

                        "required",
                        List.of(
                                "customerName",
                                "customerPhone",
                                "serviceId",
                                "stylistId",
                                "startTime"
                        )
                )
        );
    }
}
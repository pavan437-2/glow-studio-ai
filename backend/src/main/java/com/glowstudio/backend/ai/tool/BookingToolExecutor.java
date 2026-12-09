package com.glowstudio.backend.ai.tool;

import com.glowstudio.backend.ai.service.PendingActionManager;

import com.glowstudio.backend.dto.AvailabilityResponse;
import com.glowstudio.backend.dto.BookingRequest;

import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.SalonService;

import com.glowstudio.backend.service.SalonServiceManager;
import com.glowstudio.backend.service.StylistManager;
import com.glowstudio.backend.service.AvailabilityManager;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BookingToolExecutor {

    private final SalonServiceManager salonServiceManager;

    private final StylistManager stylistManager;

    private final AvailabilityManager availabilityManager;

    private final PendingActionManager pendingActionManager;

    public BookingToolExecutor(

            SalonServiceManager salonServiceManager,

            StylistManager stylistManager,

            AvailabilityManager availabilityManager,

            PendingActionManager pendingActionManager

    ) {

        this.salonServiceManager = salonServiceManager;

        this.stylistManager = stylistManager;

        this.availabilityManager = availabilityManager;

        this.pendingActionManager = pendingActionManager;
    }

    // Existing read-only tool execution method.

    public Map<String, Object> execute(

            String toolName,

            Map<String, Object> arguments

    ) {

        if (toolName == null || toolName.isBlank()) {

            return error("Tool name is required");
        }

        Map<String, Object> safeArguments =
                arguments == null
                        ? Map.of()
                        : arguments;

        try {

            return switch (toolName) {

                case "get_services" ->
                        getServices();

                case "get_eligible_stylists" ->
                        getEligibleStylists(safeArguments);

                case "get_availability" ->
                        getAvailability(safeArguments);

                default ->
                        error("Unknown or unsupported tool");
            };

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().is4xxClientError()) {

                return error(
                        exception.getReason() == null
                                ? "Invalid tool request"
                                : exception.getReason()
                );
            }

            return error(
                    "Unable to retrieve information at this time"
            );

        } catch (IllegalArgumentException exception) {

            return error(
                    exception.getMessage() == null
                            ? "Invalid tool arguments"
                            : exception.getMessage()
            );

        } catch (RuntimeException exception) {

            return error(
                    "Unable to execute tool at this time"
            );
        }
    }

    // New session-based tool execution method.

    public Map<String, Object> execute(

            String toolName,

            Map<String, Object> arguments,

            ToolExecutionContext context

    ) {

        // Existing read-only tools continue using
        // the original execution method.

        if (!"prepare_booking".equals(toolName)) {

            return execute(toolName, arguments);
        }

        // Booking preparation requires a chat context.

        if (context == null) {

            return error(
                    "Booking preparation requires a valid chat session"
            );
        }

        // Prevent multiple pending actions in one request.

        if (context.hasPendingAction()) {

            return error(
                    "An appointment action has already been prepared"
            );
        }

        try {

            return prepareBooking(

                    arguments == null
                            ? Map.of()
                            : arguments,

                    context
            );

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().is4xxClientError()) {

                return error(
                        exception.getReason() == null
                                ? "Unable to prepare booking"
                                : exception.getReason()
                );
            }

            return error(
                    "Unable to prepare booking at this time"
            );

        } catch (IllegalArgumentException exception) {

            return error(
                    exception.getMessage() == null
                            ? "Invalid booking details"
                            : exception.getMessage()
            );

        } catch (RuntimeException exception) {

            return error(
                    "Unable to prepare booking at this time"
            );
        }
    }

    // Tool 1: Retrieve active salon services.

    private Map<String, Object> getServices() {

        List<SalonService> services =
                salonServiceManager.getActiveServices();

        List<Map<String, Object>> result =
                services.stream()
                        .map(service -> {

                            Map<String, Object> item =
                                    new LinkedHashMap<>();

                            item.put(
                                    "id",
                                    service.getId()
                            );

                            item.put(
                                    "name",
                                    service.getName()
                            );

                            item.put(
                                    "description",
                                    service.getDescription()
                            );

                            item.put(
                                    "durationMinutes",
                                    service.getDurationMinutes()
                            );

                            item.put(
                                    "price",
                                    service.getPrice()
                            );

                            item.put(
                                    "currency",
                                    "INR"
                            );

                            return item;

                        })
                        .toList();

        return success("services", result);
    }

    // Tool 2: Retrieve eligible stylists.

    private Map<String, Object> getEligibleStylists(

            Map<String, Object> arguments

    ) {

        String serviceId =
                requireString(
                        arguments,
                        "serviceId"
                );

        var stylists =
                stylistManager.getEligibleStylists(
                        serviceId
                );

        List<Map<String, Object>> result =
                stylists.stream()
                        .map(stylist -> {

                            Map<String, Object> item =
                                    new LinkedHashMap<>();

                            item.put(
                                    "id",
                                    stylist.getId()
                            );

                            item.put(
                                    "name",
                                    stylist.getName()
                            );

                            return item;

                        })
                        .toList();

        return success("stylists", result);
    }

    // Tool 3: Retrieve live appointment availability.

    private Map<String, Object> getAvailability(

            Map<String, Object> arguments

    ) {

        String serviceId =
                requireString(
                        arguments,
                        "serviceId"
                );

        String stylistId =
                requireString(
                        arguments,
                        "stylistId"
                );

        String dateValue =
                requireString(
                        arguments,
                        "date"
                );

        LocalDate date;

        try {

            date = LocalDate.parse(dateValue);

        } catch (DateTimeParseException exception) {

            return error(
                    "Invalid date format. Use YYYY-MM-DD."
            );
        }

        AvailabilityResponse availability =
                availabilityManager.getAvailability(
                        serviceId,
                        stylistId,
                        date
                );

        List<Map<String, Object>> slots =
                availability.slots()
                        .stream()
                        .map(slot -> {

                            Map<String, Object> item =
                                    new LinkedHashMap<>();

                            item.put(
                                    "startTime",
                                    slot.startTime().toString()
                            );

                            item.put(
                                    "endTime",
                                    slot.endTime().toString()
                            );

                            item.put(
                                    "localStartTime",
                                    slot.localStartTime()
                            );

                            item.put(
                                    "localEndTime",
                                    slot.localEndTime()
                            );

                            return item;

                        })
                        .toList();

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put(
                "serviceId",
                availability.serviceId()
        );

        result.put(
                "serviceName",
                availability.serviceName()
        );

        result.put(
                "stylistId",
                availability.stylistId()
        );

        result.put(
                "stylistName",
                availability.stylistName()
        );

        result.put(
                "date",
                availability.date()
        );

        result.put(
                "timezone",
                availability.timezone()
        );

        result.put(
                "durationMinutes",
                availability.durationMinutes()
        );

        result.put(
                "price",
                availability.price()
        );

        result.put(
                "message",
                availability.message()
        );

        result.put(
                "slots",
                slots
        );

        return success("availability", result);
    }

    // Tool 4: Prepare an appointment for confirmation.
    // This method does NOT create an appointment.

    private Map<String, Object> prepareBooking(

            Map<String, Object> arguments,

            ToolExecutionContext context

    ) {

        String customerName =
                requireString(
                        arguments,
                        "customerName"
                );

        String customerPhone =
                requireString(
                        arguments,
                        "customerPhone"
                );

        String customerEmail =
                optionalString(
                        arguments,
                        "customerEmail"
                );

        String serviceId =
                requireString(
                        arguments,
                        "serviceId"
                );

        String stylistId =
                requireString(
                        arguments,
                        "stylistId"
                );

        String startTimeValue =
                requireString(
                        arguments,
                        "startTime"
                );

        String notes =
                optionalString(
                        arguments,
                        "notes"
                );

        Instant startTime;

        try {

            startTime =
                    Instant.parse(startTimeValue);

        } catch (DateTimeParseException exception) {

            return error(
                    "Invalid appointment start time. "
                            + "Use the exact startTime "
                            + "from get_availability."
            );
        }

        // Construct our existing booking request DTO.

        BookingRequest bookingRequest =
                new BookingRequest(

                        customerName,

                        customerPhone,

                        customerEmail,

                        serviceId,

                        stylistId,

                        startTime,

                        notes
                );

        // Validate the booking and prepare a pending action.

        PendingAction action =
                pendingActionManager.prepareBooking(
                        bookingRequest
                );

        // Store the action in this request's context.

        context.setPendingAction(action);

        // Return a safe tool response.

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put(
                "success",
                true
        );

        result.put(
                "status",
                "PENDING_CONFIRMATION"
        );

        result.put(
                "summary",
                action.summary()
        );

        result.put(
                "expiresAt",
                action.expiresAt().toString()
        );

        result.put(
                "message",
                "Appointment prepared. "
                        + "The customer must explicitly confirm it. "
                        + "No appointment has been created yet."
        );

        return result;
    }

    // Helper: Extract a required string argument.

    private String requireString(

            Map<String, Object> arguments,

            String key

    ) {

        Object value =
                arguments.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalArgumentException(
                    key + " is required"
            );
        }

        String trimmedValue =
                text.trim();

        if (trimmedValue.length() > 200) {

            throw new IllegalArgumentException(
                    key + " cannot exceed 200 characters"
            );
        }

        return trimmedValue;
    }

    // Helper: Extract an optional string argument.

    private String optionalString(

            Map<String, Object> arguments,

            String key

    ) {

        Object value =
                arguments.get(key);

        if (value == null) {

            return null;
        }

        if (!(value instanceof String text)) {

            throw new IllegalArgumentException(
                    key + " must be a string"
            );
        }

        return text.isBlank()
                ? null
                : text.trim();
    }

    // Helper: Build a successful tool response.

    private Map<String, Object> success(

            String key,

            Object value

    ) {

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put(
                "success",
                true
        );

        response.put(
                key,
                value
        );

        return response;
    }

    // Helper: Build an unsuccessful tool response.

    private Map<String, Object> error(

            String message

    ) {

        return Map.of(

                "success",
                false,

                "error",
                message == null
                        ? "An unexpected error occurred"
                        : message
        );
    }
}
package com.glowstudio.backend.ai.tool;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import org.springframework.web.server.ResponseStatusException;

import com.glowstudio.backend.service.SalonServiceManager;
import com.glowstudio.backend.service.StylistManager;
import com.glowstudio.backend.service.AvailabilityManager;

@Service
public class BookingToolExecutor {

    private final SalonServiceManager salonServiceManager;

    private final StylistManager stylistManager;

    private final AvailabilityManager availabilityManager;

    public BookingToolExecutor(

            SalonServiceManager salonServiceManager,

            StylistManager stylistManager,

            AvailabilityManager availabilityManager

    ) {

        this.salonServiceManager = salonServiceManager;

        this.stylistManager = stylistManager;

        this.availabilityManager = availabilityManager;
    }

    // 1. Execute the requested tool

    public Map<String, Object> execute(

            String toolName,

            Map<String, Object> arguments

    ) {

        try {

            if (toolName == null || toolName.isBlank()) {

                return error("Tool name is required");
            }

            if (arguments == null) {

                arguments = Map.of();
            }

            return switch (toolName) {

                case "get_services" ->
                        getServices();

                case "get_eligible_stylists" ->
                        getEligibleStylists(arguments);

                case "get_availability" ->
                        getAvailability(arguments);

                default ->
                        error("Unknown or unsupported tool");
            };

        } catch (ResponseStatusException exception) {

            int status = exception.getStatusCode().value();

            if (status >= 400 && status < 500) {

                return error(
                        exception.getReason() != null
                                ? exception.getReason()
                                : "Invalid tool request"
                );
            }

            return error(
                    "Salon service is temporarily unavailable"
            );

        } catch (IllegalArgumentException exception) {

            return error(exception.getMessage());

        } catch (RuntimeException exception) {

            return error(
                    "Unable to complete the requested operation"
            );
        }
    }

    // 2. Retrieve active services

    private Map<String, Object> getServices() {

        var services = salonServiceManager.getActiveServices();

        List<Map<String, Object>> result = services.stream()

                .map(service -> {

                    Map<String, Object> item =
                            new LinkedHashMap<>();

                    item.put("id", service.getId());

                    item.put("name", service.getName());

                    item.put(
                            "description",
                            service.getDescription()
                    );

                    item.put(
                            "durationMinutes",
                            service.getDurationMinutes()
                    );

                    item.put("price", service.getPrice());

                    item.put("currency", "INR");

                    return item;
                })

                .toList();

        return success(
                "services",
                result
        );
    }

    // 3. Retrieve eligible stylists

    private Map<String, Object> getEligibleStylists(
            Map<String, Object> arguments
    ) {

        String serviceId = requireString(
                arguments,
                "serviceId"
        );

        var stylists =
                stylistManager.getEligibleStylists(serviceId);

        List<Map<String, Object>> result = stylists.stream()

                .map(stylist -> {

                    Map<String, Object> item =
                            new LinkedHashMap<>();

                    item.put("id", stylist.getId());

                    item.put("name", stylist.getName());

                    return item;
                })

                .toList();

        return success(
                "stylists",
                result
        );
    }

    // 4. Retrieve available slots

    private Map<String, Object> getAvailability(
            Map<String, Object> arguments
    ) {

        String serviceId = requireString(
                arguments,
                "serviceId"
        );

        String stylistId = requireString(
                arguments,
                "stylistId"
        );

        String dateValue = requireString(
                arguments,
                "date"
        );

        LocalDate date;

        try {

            date = LocalDate.parse(dateValue);

        } catch (DateTimeParseException exception) {

            return error(
                    "Date must use YYYY-MM-DD format"
            );
        }

        var availability =
                availabilityManager.getAvailability(

                        serviceId,

                        stylistId,

                        date
                );

        List<Map<String, Object>> slots =
                availability.slots().stream()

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

        return success(
                "availability",
                result
        );
    }

    // 5. Validate tool arguments

    private String requireString(

            Map<String, Object> arguments,

            String key

    ) {

        Object value = arguments.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalArgumentException(
                    key + " is required"
            );
        }

        if (text.length() > 200) {

            throw new IllegalArgumentException(
                    key + " exceeds maximum length"
            );
        }

        return text.trim();
    }

    // 6. Successful tool response

    private Map<String, Object> success(

            String key,

            Object value

    ) {

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("success", true);

        response.put(key, value);

        return response;
    }

    // 7. Failed tool response

    private Map<String, Object> error(
            String message
    ) {

        return Map.of(

                "success", false,

                "error",
                message != null
                        ? message
                        : "Tool execution failed"
        );
    }
}
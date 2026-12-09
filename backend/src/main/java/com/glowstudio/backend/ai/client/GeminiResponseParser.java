package com.glowstudio.backend.ai.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;

import org.springframework.web.server.ResponseStatusException;

public final class GeminiResponseParser {

    private GeminiResponseParser() {
    }

    public record FunctionCall(

            String name,

            Map<String, Object> arguments,

            String id

    ) {
    }

    // 1. Extract the complete model content

    public static Map<String, Object> getModelContent(
            Map<String, Object> response
    ) {

        Object candidatesValue =
                response.get("candidates");

        if (!(candidatesValue instanceof List<?> candidates)
                || candidates.isEmpty()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_GATEWAY,

                    "AI assistant returned no response"
            );
        }

        Map<String, Object> candidate =
                asMap(candidates.getFirst());

        Map<String, Object> content =
                asMap(candidate.get("content"));

        if (content.isEmpty()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_GATEWAY,

                    "AI assistant returned empty content"
            );
        }

        return content;
    }

    // 2. Extract function calls

    public static List<FunctionCall> getFunctionCalls(
            Map<String, Object> content
    ) {

        List<FunctionCall> calls =
                new ArrayList<>();

        Object partsValue = content.get("parts");

        if (!(partsValue instanceof List<?> parts)) {

            return calls;
        }

        for (Object partValue : parts) {

            Map<String, Object> part =
                    asMap(partValue);

            Map<String, Object> functionCall =
                    asMap(part.get("functionCall"));

            if (functionCall.isEmpty()) {

                continue;
            }

            Object nameValue =
                    functionCall.get("name");

            if (!(nameValue instanceof String name)
                    || name.isBlank()) {

                continue;
            }

            Map<String, Object> arguments =
                    asMap(functionCall.get("args"));

            String id =
                    functionCall.get("id") instanceof String value
                            ? value
                            : null;

            calls.add(
                    new FunctionCall(
                            name,
                            arguments,
                            id
                    )
            );
        }

        return calls;
    }

    // 3. Extract visible text

    public static String getText(
            Map<String, Object> content
    ) {

        StringBuilder text =
                new StringBuilder();

        Object partsValue =
                content.get("parts");

        if (!(partsValue instanceof List<?> parts)) {

            return "";
        }

        for (Object partValue : parts) {

            Map<String, Object> part =
                    asMap(partValue);

            if (Boolean.TRUE.equals(part.get("thought"))) {

                continue;
            }

            if (part.get("text") instanceof String value) {

                text.append(value);
            }
        }

        return text.toString().trim();
    }

    // 4. Safely convert objects into maps

    private static Map<String, Object> asMap(
            Object value
    ) {

        Map<String, Object> result =
                new LinkedHashMap<>();

        if (value instanceof Map<?, ?> source) {

            source.forEach((key, item) -> {

                if (key instanceof String stringKey) {

                    result.put(stringKey, item);
                }
            });
        }

        return result;
    }
}
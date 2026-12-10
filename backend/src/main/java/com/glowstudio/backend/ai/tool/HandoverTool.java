package com.glowstudio.backend.ai.tool;

import com.glowstudio.backend.dto.HandoverSuggestionResponse;

import com.glowstudio.backend.model.HandoverReason;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class HandoverTool {

    private static final int MAX_SUMMARY_LENGTH = 1000;

    public HandoverSuggestionResponse execute(

            Map<String, Object> arguments

    ) {

        if (arguments == null) {

            throw new IllegalArgumentException(
                    "Handover arguments are required."
            );
        }

        Object reasonValue =
                arguments.get("reason");

        Object summaryValue =
                arguments.get("summary");

        if (!(reasonValue instanceof String reasonText)) {

            throw new IllegalArgumentException(
                    "A valid handover reason is required."
            );
        }

        if (!(summaryValue instanceof String summaryText)) {

            throw new IllegalArgumentException(
                    "A handover summary is required."
            );
        }

        HandoverReason reason;

        try {

            reason = HandoverReason.valueOf(
                    reasonText.trim()
            );

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid handover reason."
            );
        }

        String summary = summaryText.trim();

        if (summary.length() < 5) {

            throw new IllegalArgumentException(
                    "Handover summary is too short."
            );
        }

        if (summary.length() > MAX_SUMMARY_LENGTH) {

            throw new IllegalArgumentException(
                    "Handover summary is too long."
            );
        }

        return new HandoverSuggestionResponse(

                reason,

                summary
        );
    }
}
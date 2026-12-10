package com.glowstudio.backend.ai.tool;

import com.glowstudio.backend.model.HandoverReason;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class HandoverToolDefinitions {

    private HandoverToolDefinitions() {
    }

    public static Map<String, Object> prepareHandover() {

        List<String> allowedReasons =

                Arrays.stream(HandoverReason.values())

                        .map(HandoverReason::name)

                        .toList();

        return Map.of(

                "name", "prepare_handover",

                "description",
                """
                Prepare a human assistance suggestion when
                the customer explicitly requests salon staff
                or accepts an offer of human assistance.

                This tool does not create a support request.

                The customer must review the suggestion,
                provide contact details and submit the
                handover form with explicit consent.
                """,

                "parameters", Map.of(

                        "type", "OBJECT",

                        "properties", Map.of(

                                "reason", Map.of(

                                        "type", "STRING",

                                        "enum", allowedReasons,

                                        "description",
                                        "Category of human assistance"
                                ),

                                "summary", Map.of(

                                        "type", "STRING",

                                        "description",
                                        """
                                        Brief factual summary of the
                                        customer's issue.

                                        Do not include phone numbers,
                                        email addresses, passwords,
                                        payment details or appointment
                                        management tokens.
                                        """
                                )
                        ),

                        "required", List.of(

                                "reason",

                                "summary"
                        )
                )
        );
    }
}
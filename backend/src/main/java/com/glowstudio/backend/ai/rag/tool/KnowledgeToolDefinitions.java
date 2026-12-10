package com.glowstudio.backend.ai.rag.tool;

import java.util.List;
import java.util.Map;

public final class KnowledgeToolDefinitions {

    private KnowledgeToolDefinitions() {
    }

    public static Map<String, Object> searchKnowledge() {

        return Map.of(

                "name",
                "search_knowledge",

                "description",
                """
                Search Glow Studio's uploaded knowledge
                documents for salon policies, frequently
                asked questions, payment methods, preparation
                instructions and general salon information.

                Use this tool before answering factual
                questions about salon policies or FAQs.

                Do not use this tool as the authoritative
                source for current service prices, stylist
                availability or appointment details.
                """,

                "parameters",
                Map.of(

                        "type",
                        "OBJECT",

                        "properties",
                        Map.of(

                                "query",
                                Map.of(

                                        "type",
                                        "STRING",

                                        "description",
                                        """
                                        A clear standalone question
                                        describing the salon information
                                        required. Include relevant context
                                        from the conversation.
                                        Do not include unnecessary
                                        personal information.
                                        """
                                )
                        ),

                        "required",
                        List.of("query")
                )
        );
    }
}
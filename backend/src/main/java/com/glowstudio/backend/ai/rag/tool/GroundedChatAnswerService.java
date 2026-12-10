package com.glowstudio.backend.ai.rag.tool;

import com.glowstudio.backend.dto.KnowledgeCitation;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GroundedChatAnswerService {

    private final KnowledgeCitationService citationService;

    public GroundedChatAnswerService(

            KnowledgeCitationService citationService

    ) {

        this.citationService = citationService;
    }

    public GroundedChatAnswer validate(

            String reply,

            KnowledgeEvidenceRegistry registry

    ) {

        if (reply == null || reply.isBlank()) {

            return new GroundedChatAnswer(

                    "I'm unable to respond right now. "
                            + "Please try again.",

                    List.of(),

                    false
            );
        }

        List<KnowledgeEvidence> evidence =
                registry == null
                        ? List.of()
                        : registry.getAll();

        boolean invalidCitations =
                citationService.hasInvalidCitations(

                        reply,

                        evidence
                );

        if (invalidCitations) {

            return new GroundedChatAnswer(

                    "I couldn't verify part of my response. "
                            + "Please check the booking details "
                            + "or ask our salon staff for assistance.",

                    List.of(),

                    false
            );
        }

        List<KnowledgeCitation> citations =
                citationService.extractCitations(

                        reply,

                        evidence
                );

        return new GroundedChatAnswer(

                reply,

                citations,

                true
        );
    }
}
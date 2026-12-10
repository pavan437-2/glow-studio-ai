package com.glowstudio.backend.ai.rag.tool;

import com.glowstudio.backend.dto.KnowledgeCitation;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class KnowledgeCitationService {

    private static final Pattern CITATION_PATTERN =
            Pattern.compile("\\[(S\\d+)\\]");

    public List<KnowledgeCitation> extractCitations(

            String answer,

            List<KnowledgeEvidence> evidence

    ) {

        if (answer == null

                || evidence == null

                || evidence.isEmpty()) {

            return List.of();
        }

        List<KnowledgeCitation> citations =
                new ArrayList<>();

        Set<String> usedSources =
                new HashSet<>();

        Matcher matcher =
                CITATION_PATTERN.matcher(answer);

        while (matcher.find()) {

            String sourceId = matcher.group(1);

            if (!usedSources.add(sourceId)) {

                continue;
            }

            evidence.stream()

                    .filter(source ->
                            source.sourceId().equals(sourceId)
                    )

                    .findFirst()

                    .ifPresent(source ->

                            citations.add(

                                    new KnowledgeCitation(

                                            source.sourceId(),

                                            source.documentId(),

                                            source.title(),

                                            source.fileName(),

                                            source.pageNumber()
                                    )
                            )
                    );
        }

        return List.copyOf(citations);
    }

    public boolean hasInvalidCitations(

            String answer,

            List<KnowledgeEvidence> evidence

    ) {

        if (answer == null) {

            return false;
        }

        Set<String> validIds = new HashSet<>();

        if (evidence != null) {

            for (KnowledgeEvidence source : evidence) {

                validIds.add(source.sourceId());
            }
        }

        Matcher matcher =
                CITATION_PATTERN.matcher(answer);

        while (matcher.find()) {

            if (!validIds.contains(matcher.group(1))) {

                return true;
            }
        }

        return false;
    }
}
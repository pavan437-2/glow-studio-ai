package com.glowstudio.backend.ai.rag.chunking;

import com.glowstudio.backend.ai.config.RagProperties;

import com.glowstudio.backend.ai.rag.extraction.ExtractedDocument;
import com.glowstudio.backend.ai.rag.extraction.ExtractedSection;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class TextChunkingService {

    private static final int MAX_CHUNKS = 100;

    private final RagProperties properties;

    public TextChunkingService(
            RagProperties properties) {

        this.properties = properties;
    }

    public List<TextChunk> chunk(
            ExtractedDocument document) {

        List<TextChunk> chunks =
                new ArrayList<>();

        for (ExtractedSection section :
                document.sections()) {

            splitSection(section, chunks);
        }

        if (chunks.isEmpty()) {

            throw new ResponseStatusException(

                    HttpStatus.UNPROCESSABLE_CONTENT,

                    "Document does not contain searchable text"
            );
        }

        return List.copyOf(chunks);
    }

    private void splitSection(

            ExtractedSection section,

            List<TextChunk> chunks

    ) {

        String text = section.content();

        if (text == null || text.isBlank()) {

            return;
        }

        int chunkSize =
                properties.chunkSize();

        int overlap =
                properties.chunkOverlap();

        int start = 0;

        while (start < text.length()) {

            int end = Math.min(

                    start + chunkSize,

                    text.length()
            );

            if (end < text.length()) {

                end = findNaturalBoundary(

                        text,

                        start,

                        end
                );

                end = avoidSurrogateSplit(
                        text,
                        end
                );
            }

            if (end <= start) {

                end = Math.min(

                        start + chunkSize,

                        text.length()
                );
            }

            String content =
                    text.substring(start, end).trim();

            if (!content.isBlank()) {

                if (chunks.size() >= MAX_CHUNKS) {

                    throw new ResponseStatusException(

                            HttpStatus.BAD_REQUEST,

                            "Document generates too many knowledge chunks"
                    );
                }

                chunks.add(

                        new TextChunk(

                                chunks.size(),

                                content,

                                section.pageNumber()
                        )
                );
            }

            if (end >= text.length()) {

                break;
            }

            int nextStart = Math.max(

                    start + 1,

                    end - overlap
            );

            // Prefer starting at a word boundary.

            while (

                    nextStart > 0

                    && nextStart < end

                    && !Character.isWhitespace(
                            text.charAt(nextStart - 1)
                    )

            ) {

                nextStart++;
            }

            if (nextStart >= end) {

                nextStart = end;
            }

            while (

                    nextStart < text.length()

                    && Character.isWhitespace(
                            text.charAt(nextStart)
                    )

            ) {

                nextStart++;
            }

            if (nextStart < text.length()

                    && Character.isLowSurrogate(
                            text.charAt(nextStart)
                    )) {

                nextStart++;
            }

            start = nextStart;
        }
    }

    private int findNaturalBoundary(

            String text,

            int start,

            int proposedEnd

    ) {

        int minimumEnd = start +

                Math.max(

                        properties.chunkSize() / 2,

                        properties.chunkOverlap() + 1
                );

        int paragraphBoundary =

                text.lastIndexOf(

                        "\n\n",

                        proposedEnd - 2
                );

        if (paragraphBoundary >= minimumEnd) {

            return paragraphBoundary + 2;
        }

        for (int i = proposedEnd - 1;
                i >= minimumEnd;
                i--) {

            char character = text.charAt(i);

            if (character == '.'

                    || character == '?'

                    || character == '!') {

                if (i + 1 == text.length()

                        || Character.isWhitespace(
                                text.charAt(i + 1)
                        )) {

                    return i + 1;
                }
            }
        }

        for (int i = proposedEnd - 1;
                i >= minimumEnd;
                i--) {

            if (Character.isWhitespace(
                    text.charAt(i))) {

                return i + 1;
            }
        }

        return proposedEnd;
    }

    private int avoidSurrogateSplit(

            String text,

            int position

    ) {

        if (position > 0

                && position < text.length()

                && Character.isHighSurrogate(
                        text.charAt(position - 1)
                )

                && Character.isLowSurrogate(
                        text.charAt(position)
                )) {

            return position - 1;
        }

        return position;
    }
}
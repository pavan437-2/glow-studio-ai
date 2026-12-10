import { useState } from "react";

import {
    FileText,
    BookOpen,
    ChevronDown,
    ChevronUp,
} from "lucide-react";

import type {
    KnowledgeCitation,
} from "../types/knowledge";

import "./ChatCitations.css";

interface ChatCitationsProps {
    citations?: KnowledgeCitation[] | null;
}

export default function ChatCitations({
    citations,
}: ChatCitationsProps) {

    const [expanded, setExpanded] =
        useState(true);

    if (!citations || citations.length === 0) {
        return null;
    }

    return (

        <section
            className="chat-citations"
            aria-label="Knowledge sources"
        >

            <button
                type="button"
                className="chat-citations-toggle"
                aria-expanded={expanded}
                onClick={() =>
                    setExpanded((previous) => !previous)
                }
            >

                <BookOpen size={16} />

                <span>
                    Knowledge Sources ({citations.length})
                </span>

                {expanded ? (
                    <ChevronUp size={16} />
                ) : (
                    <ChevronDown size={16} />
                )}

            </button>

            {expanded && (

                <div className="chat-citations-list">

                    {citations.map((citation) => (

                        <article
                            key={`${citation.documentId}-${citation.sourceId}`}
                            className="chat-citation-card"
                        >

                            <div className="chat-citation-icon">

                                <FileText size={19} />

                            </div>

                            <div className="chat-citation-info">

                                <strong>
                                    {citation.title}
                                </strong>

                                <span>
                                    {citation.fileName}
                                </span>

                                {citation.pageNumber != null && (

                                    <small>
                                        Page {citation.pageNumber}
                                    </small>

                                )}

                            </div>

                            <span className="chat-citation-id">
                                {citation.sourceId}
                            </span>

                        </article>

                    ))}

                </div>

            )}

        </section>
    );
}
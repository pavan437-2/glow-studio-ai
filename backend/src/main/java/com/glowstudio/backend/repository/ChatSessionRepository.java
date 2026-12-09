package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.ChatSession;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChatSessionRepository
        extends MongoRepository<ChatSession, String> {
}
package com.glowstudio.backend.controller;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final MongoTemplate mongoTemplate;

    public HealthController(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {

        return Map.of(
            "status", "UP",
            "message", "Glow Studio backend is running"
        );
    }

    @GetMapping("/api/health/database")
    public Map<String, String> databaseHealth() {

        mongoTemplate.executeCommand(
            new Document("ping", 1)
        );

        return Map.of(
            "status", "UP",
            "database", "MongoDB connected successfully"
        );
    }
}
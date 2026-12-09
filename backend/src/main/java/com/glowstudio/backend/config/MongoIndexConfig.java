package com.glowstudio.backend.config;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.SlotReservation;

import org.springframework.boot.ApplicationRunner;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import com.glowstudio.backend.model.ChatSession;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.index.Index;

import java.time.Duration;
@Configuration
public class MongoIndexConfig {

    @Bean
    public ApplicationRunner createMongoIndexes(
            MongoTemplate mongoTemplate) {

        return args -> {

            // Prevent duplicate stylist reservations
            mongoTemplate
                    .indexOps(SlotReservation.class)
                    .createIndex(
                        new Index()
                            .on(
                                "stylistId",
                                Sort.Direction.ASC
                            )
                            .on(
                                "slotStart",
                                Sort.Direction.ASC
                            )
                            .unique()
                            .named(
                                "unique_stylist_slot"
                            )
                    );

            // Find reservations by appointment
            mongoTemplate
                    .indexOps(SlotReservation.class)
                    .createIndex(
                        new Index()
                            .on(
                                "appointmentId",
                                Sort.Direction.ASC
                            )
                            .named(
                                "reservation_appointment_idx"
                            )
                    );

            // Admin calendar queries
            mongoTemplate
                    .indexOps(Appointment.class)
                    .createIndex(
                        new Index()
                            .on(
                                "startTime",
                                Sort.Direction.ASC
                            )
                            .named(
                                "appointment_start_idx"
                            )
                    );

            // Customer appointment queries
            mongoTemplate
                    .indexOps(Appointment.class)
                    .createIndex(
                        new Index()
                            .on(
                                "customerPhone",
                                Sort.Direction.ASC
                            )
                            .on(
                                "startTime",
                                Sort.Direction.DESC
                            )
                            .named(
                                "customer_appointment_idx"
                            )
                    );
            mongoTemplate.indexOps(ChatSession.class)
        .createIndex(
                new Index()
                        .on("expiresAt", Sort.Direction.ASC)
                        .expire(Duration.ZERO)
                        .named("chat_session_ttl_idx")
        );
        };
    }
}
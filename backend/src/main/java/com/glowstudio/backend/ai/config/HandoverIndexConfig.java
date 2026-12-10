package com.glowstudio.backend.ai.config;

import com.glowstudio.backend.model.HandoverRequest;

import org.springframework.boot.ApplicationRunner;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.domain.Sort;

import org.springframework.data.mongodb.core.MongoTemplate;

import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;

import org.bson.Document;

import java.util.List;

@Configuration
public class HandoverIndexConfig {

    @Bean
    public ApplicationRunner createHandoverIndexes(
            MongoTemplate mongoTemplate
    ) {

        return args -> {

            // Support dashboard filtering and sorting.

            mongoTemplate
                    .indexOps(HandoverRequest.class)
                    .createIndex(

                            new Index()

                                    .on(
                                            "status",
                                            Sort.Direction.ASC
                                    )

                                    .on(
                                            "createdAt",
                                            Sort.Direction.DESC
                                    )

                                    .named(
                                            "handover_status_created_idx"
                                    )
                    );

            // Prevent multiple active handover requests
            // for the same chat session.

            mongoTemplate
                    .indexOps(HandoverRequest.class)
                    .createIndex(

                            new Index()

                                    .on(
                                            "sessionId",
                                            Sort.Direction.ASC
                                    )

                                    .unique()

                                    .partial(

                                            PartialIndexFilter.of(

                                                    new Document(

                                                            "status",

                                                            new Document(
                                                                    "$in",
                                                                    List.of(
                                                                            "OPEN",
                                                                            "IN_PROGRESS"
                                                                    )
                                                            )
                                                    )
                                            )
                                    )

                                    .named(
                                            "unique_active_handover_session"
                                    )
                    );
        };
    }
}
package com.glowstudio.backend.ai.config;

import com.glowstudio.backend.model.KnowledgeDocument;
import com.glowstudio.backend.model.KnowledgeChunk;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class KnowledgeIndexConfig {

    @Bean
    public ApplicationRunner createKnowledgeIndexes(
            MongoTemplate mongoTemplate) {

        return args -> {

            mongoTemplate
                    .indexOps(KnowledgeDocument.class)
                    .createIndex(

                            new Index()

                                    .on(
                                            "contentHash",
                                            Sort.Direction.ASC
                                    )

                                    .unique()

                                    .named(
                                            "unique_knowledge_content_hash"
                                    )
                    );

            mongoTemplate
                    .indexOps(KnowledgeDocument.class)
                    .createIndex(

                            new Index()

                                    .on(
                                            "status",
                                            Sort.Direction.ASC
                                    )

                                    .named(
                                            "knowledge_document_status_idx"
                                    )
                    );

            mongoTemplate
                    .indexOps(KnowledgeChunk.class)
                    .createIndex(

                            new Index()

                                    .on(
                                            "documentId",
                                            Sort.Direction.ASC
                                    )

                                    .on(
                                            "chunkIndex",
                                            Sort.Direction.ASC
                                    )

                                    .unique()

                                    .named(
                                            "unique_document_chunk"
                                    )
                    );
        };
    }
}
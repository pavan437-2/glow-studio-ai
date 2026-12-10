package com.glowstudio.backend.ai.config;

import com.glowstudio.backend.model.AdminUser;

import org.springframework.boot.ApplicationRunner;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class AdminIndexConfig {

    @Bean
    public ApplicationRunner createAdminIndexes(
            MongoTemplate mongoTemplate
    ) {

        return args -> {

            mongoTemplate
                    .indexOps(AdminUser.class)
                    .createIndex(

                            new Index()

                                    .on(
                                            "email",
                                            Sort.Direction.ASC
                                    )

                                    .unique()

                                    .named(
                                            "unique_admin_email"
                                    )
                    );
        };
    }
}
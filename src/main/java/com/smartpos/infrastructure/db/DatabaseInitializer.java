package com.smartpos.infrastructure.db;

import com.smartpos.config.AppProperties;
import org.flywaydb.core.Flyway;

public final class DatabaseInitializer {
    private DatabaseInitializer() {
    }

    public static void migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(
                        AppProperties.get("db.url"),
                        AppProperties.get("db.username"),
                        AppProperties.get("db.password")
                )
                .locations("classpath:db/migration")
                .load();

        flyway.migrate();
    }
}

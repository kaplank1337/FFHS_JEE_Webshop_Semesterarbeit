package com.jee.shop.user.configuration;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

/** Applies User-Service database migrations when the application starts. */
@Singleton
@Startup
public class UserDatabaseMigrator {

    private static final Logger logger = LoggerFactory.getLogger(UserDatabaseMigrator.class);

    @Resource(lookup = "java:app/jdbc/userDS")
    private DataSource dataSource;

    @PostConstruct
    public void migrate() {
        logger.info("Applying User-Service database migrations");
        Flyway.configure()
                .dataSource(dataSource)
                .schemas("app_user")
                .defaultSchema("app_user")
                .locations("classpath:db/migration")
                // Databases created by the former EclipseLink DDL generation already contain
                // the user table; they are baselined at V1 instead of failing on CREATE TABLE.
                .baselineOnMigrate(true)
                .load()
                .migrate();
    }
}

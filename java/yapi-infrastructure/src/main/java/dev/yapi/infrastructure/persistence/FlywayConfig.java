package dev.yapi.infrastructure.persistence;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Flyway 手动配置（Spring Boot 4.0 移除了 FlywayAutoConfiguration）。
 */
@Configuration
public class FlywayConfig {

    private static final Logger LOG = LoggerFactory.getLogger(FlywayConfig.class);

    @Bean(initMethod = "migrate")
    public Flyway flyway(
        DataSource dataSource,
        @Value("${spring.flyway.locations:classpath:db/migration}") String locations,
        @Value("${spring.flyway.baseline-on-migrate:true}") boolean baselineOnMigrate,
        @Value("${spring.flyway.baseline-version:0}") String baselineVersion,
        @Value("${spring.flyway.clean-disabled:true}") boolean cleanDisabled
    ) {
        LOG.info("Initializing Flyway: locations={}, baselineOnMigrate={}", locations, baselineOnMigrate);
        org.flywaydb.core.api.configuration.FluentConfiguration cfg = Flyway.configure()
            .dataSource(dataSource)
            .locations(locations.split(","))
            .baselineOnMigrate(baselineOnMigrate)
            .baselineVersion(baselineVersion)
            .cleanDisabled(cleanDisabled);
        return cfg.load();
    }
}


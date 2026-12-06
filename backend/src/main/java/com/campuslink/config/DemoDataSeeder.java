package com.campuslink.config;

import com.campuslink.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Loads the demo accounts and academic data into an empty database.
 *
 * <p>This exists so hosted deployments (Render, Docker, any fresh MySQL/TiDB
 * instance) can start with the same demo data that ships in
 * {@code database/campuslink_db.sql}, without running that script by hand.
 * It is disabled by default and only runs when
 * {@code CAMPUSLINK_DEMO_SEED=true} and the {@code users} table is empty.</p>
 */
@Component
@Order(2)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final DataSource dataSource;
    private final UserRepository userRepository;
    private final boolean demoSeedEnabled;

    public DemoDataSeeder(DataSource dataSource,
                          UserRepository userRepository,
                          @Value("${app.demo-seed.enabled:false}") boolean demoSeedEnabled) {
        this.dataSource = dataSource;
        this.userRepository = userRepository;
        this.demoSeedEnabled = demoSeedEnabled;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!demoSeedEnabled) {
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Demo data not loaded: user accounts already exist.");
            return;
        }

        log.info("Loading CampusLink demo data into the empty database...");
        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                ScriptUtils.executeSqlScript(connection, new ClassPathResource("demo-data.sql"));
                connection.commit();
                log.info("CampusLink demo data loaded successfully.");
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }
}

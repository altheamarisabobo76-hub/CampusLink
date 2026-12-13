package com.campuslink.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Applies small, idempotent schema fixes that Hibernate's
 * {@code ddl-auto=update} cannot express.
 *
 * <p>Existing databases created before special grades were introduced store
 * {@code grades.remarks} as {@code ENUM('PASSED','FAILED','INCOMPLETE')}.
 * The column is widened to {@code VARCHAR(20)} so {@code DROPPED} (DRP) can be
 * recorded without rebuilding the database.</p>
 */
@Component
@Order(0)
public class SchemaUpgrade implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaUpgrade.class);

    private final JdbcTemplate jdbcTemplate;

    public SchemaUpgrade(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        upgradeGradeRemarks();
        ensureProfilePhotoColumn();
    }

    private void upgradeGradeRemarks() {
        try {
            String dataType = jdbcTemplate.query(
                    "select data_type from information_schema.columns "
                            + "where table_schema = database() and table_name = 'grades' "
                            + "and column_name = 'remarks'",
                    resultSet -> resultSet.next() ? resultSet.getString(1) : null);
            if (dataType != null && !"varchar".equalsIgnoreCase(dataType)
                    && !"text".equalsIgnoreCase(dataType)) {
                jdbcTemplate.execute("alter table grades modify column remarks varchar(20) default null");
                log.info("Upgraded grades.remarks to VARCHAR(20) so INC and DRP grades can be stored.");
            }
        } catch (Exception ex) {
            log.warn("Could not verify the grades.remarks column: {}", ex.getMessage());
        }
    }

    private void ensureProfilePhotoColumn() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "select count(*) from information_schema.columns "
                            + "where table_schema = database() and table_name = 'users' "
                            + "and column_name = 'profile_photo'",
                    Integer.class);
            if (count != null && count == 0) {
                jdbcTemplate.execute("alter table users add column profile_photo mediumtext default null");
                log.info("Added users.profile_photo so every role can upload a profile picture.");
            }
        } catch (Exception ex) {
            log.warn("Could not verify the users.profile_photo column: {}", ex.getMessage());
        }
    }
}

package caspco.ir.scf.util;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Date;

/**
 * Utility class for converting dates using Oracle's native date functions
 * Uses Oracle's TO_CHAR and TO_DATE with NLS_CALENDAR=Persian for accurate conversion
 */
@Component
public class OracleDateConverter {

    private final JdbcTemplate jdbcTemplate;

    public OracleDateConverter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }


    public Date shamsiToGeorgian(String shamsiDateString) {
        if (shamsiDateString == null || shamsiDateString.trim().isEmpty()) {
            throw new IllegalArgumentException("Shamsi date string cannot be null or empty");
        }

        String sql = "SELECT TO_DATE(?, 'YYYY/MM/DD', 'NLS_CALENDAR=Persian') FROM DUAL";
        java.sql.Date date = jdbcTemplate.queryForObject(sql, java.sql.Date.class,
                shamsiDateString.trim());
        return date;
    }


    public String georgianToShamsi(LocalDate georgianDate) {
        if (georgianDate == null) {
            throw new IllegalArgumentException("Georgian date cannot be null");
        }

        String sql = "SELECT TO_CHAR(?, 'YYYY/MM/DD', 'NLS_CALENDAR=Persian') FROM DUAL";
        java.sql.Date sqlDate = java.sql.Date.valueOf(georgianDate);
        return jdbcTemplate.queryForObject(sql, String.class, sqlDate);
    }


    public String getCurrentShamsiDate() {
        String sql = "SELECT TO_CHAR(SYSDATE, 'YYYY/MM/DD', 'NLS_CALENDAR=Persian') FROM DUAL";
        return jdbcTemplate.queryForObject(sql, String.class);
    }
}


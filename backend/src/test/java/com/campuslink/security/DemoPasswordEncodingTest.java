package com.campuslink.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that the BCrypt hashes seeded by database/campuslink_db.sql match the
 * demo passwords documented in the README, so the test accounts keep working.
 */
class DemoPasswordEncodingTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void seededHashesMatchDocumentedDemoPasswords() {
        assertTrue(encoder.matches("Student@123",
                "$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa"));
        assertTrue(encoder.matches("Instructor@123",
                "$2a$10$ZsW2eqpnSJ8A0sFsV95dUuP1QtIDAsWjzpsHj86O2qTN.3bOnvjGG"));
        assertTrue(encoder.matches("Admin@123",
                "$2a$10$tSKTECPaCC8T19cuMle8.O6eqbk11JOVxGdf18alxQg3hMI81ZzSi"));
        assertTrue(encoder.matches("SysAdmin@123",
                "$2a$10$M8UeHW..ztVKszefzLQDMeK2AGpyU2.lNC2bhb6HACTIUzEPHCltK"));
    }

    @Test
    void rejectsIncorrectDemoPasswords() {
        assertFalse(encoder.matches("student@123",
                "$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa"));
        assertFalse(encoder.matches("Admin123",
                "$2a$10$tSKTECPaCC8T19cuMle8.O6eqbk11JOVxGdf18alxQg3hMI81ZzSi"));
    }
}

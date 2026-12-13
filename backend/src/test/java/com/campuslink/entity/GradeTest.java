package com.campuslink.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for the grade computation rules used by the academic records module.
 */
class GradeTest {

    @Test
    void computesWeightedFinalRatingUsingFortySixtySplit() {
        BigDecimal rating = Grade.computeFinalRating(new BigDecimal("2.00"), new BigDecimal("2.33"));
        assertEquals(new BigDecimal("2.20"), rating);
    }

    @Test
    void copiesTheAvailableComponentWhenOnlyOneIsPresent() {
        assertEquals(new BigDecimal("1.75"),
                Grade.computeFinalRating(new BigDecimal("1.75"), null));
        assertEquals(new BigDecimal("2.50"),
                Grade.computeFinalRating(null, new BigDecimal("2.50")));
    }

    @Test
    void returnsNullWhenNoComponentIsPresent() {
        assertNull(Grade.computeFinalRating(null, null));
    }

    @Test
    void marksGradesAtOrBelowThreeAsPassed() {
        assertEquals(Grade.Remarks.PASSED, Grade.computeRemarks(new BigDecimal("1.00")));
        assertEquals(Grade.Remarks.PASSED, Grade.computeRemarks(new BigDecimal("3.00")));
        assertEquals(Grade.Remarks.FAILED, Grade.computeRemarks(new BigDecimal("3.01")));
        assertEquals(Grade.Remarks.FAILED, Grade.computeRemarks(new BigDecimal("5.00")));
        assertEquals(Grade.Remarks.INCOMPLETE, Grade.computeRemarks(null));
    }

    @Test
    void labelsIncompleteAndDroppedGrades() {
        assertEquals("INC", Grade.label(Grade.Remarks.INCOMPLETE, null));
        assertEquals("DRP", Grade.label(Grade.Remarks.DROPPED, null));
        assertEquals("2.60", Grade.label(Grade.Remarks.PASSED, new BigDecimal("2.60")));
        assertEquals("PASSED", Grade.label(Grade.Remarks.PASSED));
        assertEquals("DRP", Grade.label(Grade.Remarks.DROPPED));
    }
}

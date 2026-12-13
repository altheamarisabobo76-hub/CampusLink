package com.campuslink.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "grades", uniqueConstraints = {
        @UniqueConstraint(name = "uk_grade_record",
                columnNames = {"schedule_id", "student_id", "term", "academic_year", "semester"})
})
public class Grade extends BaseEntity {

    public enum Remarks {
        PASSED,
        FAILED,
        INCOMPLETE,
        DROPPED
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "schedule_id", nullable = false)
    private Schedule schedule;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "term", nullable = false, length = 30)
    private String term;

    @Column(name = "academic_year", nullable = false, length = 20)
    private String academicYear;

    @Column(name = "semester", nullable = false, length = 40)
    private String semester;

    @Column(name = "midterm_grade", precision = 5, scale = 2)
    private BigDecimal midtermGrade;

    @Column(name = "final_grade", precision = 5, scale = 2)
    private BigDecimal finalGrade;

    @Column(name = "final_rating", precision = 5, scale = 2)
    private BigDecimal finalRating;

    @Enumerated(EnumType.STRING)
    @Column(name = "remarks", length = 20)
    private Remarks remarks;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by")
    private User submittedBy;

    public Grade() {
    }

    public static BigDecimal computeFinalRating(BigDecimal midterm, BigDecimal finals) {
        if (midterm == null && finals == null) {
            return null;
        }
        BigDecimal mt = midterm != null ? midterm : finals;
        BigDecimal ft = finals != null ? finals : midterm;
        return mt.multiply(new BigDecimal("0.40"))
                .add(ft.multiply(new BigDecimal("0.60")))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static Remarks computeRemarks(BigDecimal finalRating) {
        if (finalRating == null) {
            return Remarks.INCOMPLETE;
        }
        return finalRating.compareTo(new BigDecimal("3.00")) <= 0 ? Remarks.PASSED : Remarks.FAILED;
    }

    /**
     * Human-readable grade for a record: a numeric rating, or INC / DRP for
     * incomplete and dropped subjects.
     */
    public static String label(Remarks remarks, BigDecimal finalRating) {
        if (remarks == Remarks.INCOMPLETE) {
            return "INC";
        }
        if (remarks == Remarks.DROPPED) {
            return "DRP";
        }
        return finalRating != null ? finalRating.toPlainString() : null;
    }

    public static String label(Remarks remarks) {
        if (remarks == Remarks.INCOMPLETE) {
            return "INC";
        }
        if (remarks == Remarks.DROPPED) {
            return "DRP";
        }
        return remarks != null ? remarks.name() : null;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public void setSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public String getTerm() {
        return term;
    }

    public void setTerm(String term) {
        this.term = term;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public String getSemester() {
        return semester;
    }

    public void setSemester(String semester) {
        this.semester = semester;
    }

    public BigDecimal getMidtermGrade() {
        return midtermGrade;
    }

    public void setMidtermGrade(BigDecimal midtermGrade) {
        this.midtermGrade = midtermGrade;
    }

    public BigDecimal getFinalGrade() {
        return finalGrade;
    }

    public void setFinalGrade(BigDecimal finalGrade) {
        this.finalGrade = finalGrade;
    }

    public BigDecimal getFinalRating() {
        return finalRating;
    }

    public void setFinalRating(BigDecimal finalRating) {
        this.finalRating = finalRating;
    }

    public Remarks getRemarks() {
        return remarks;
    }

    public void setRemarks(Remarks remarks) {
        this.remarks = remarks;
    }

    public User getSubmittedBy() {
        return submittedBy;
    }

    public void setSubmittedBy(User submittedBy) {
        this.submittedBy = submittedBy;
    }
}

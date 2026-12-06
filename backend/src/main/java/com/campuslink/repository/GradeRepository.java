package com.campuslink.repository;

import com.campuslink.entity.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    @Query("""
            select g from Grade g
            join fetch g.schedule s join fetch s.subject
            join fetch s.instructor i join fetch i.user
            join fetch s.classroom
            join fetch g.student st join fetch st.user u
            left join fetch g.submittedBy
            where (:studentId is null or st.id = :studentId)
              and (:scheduleId is null or s.id = :scheduleId)
              and (:subjectId is null or s.subject.id = :subjectId)
              and (:instructorId is null or i.id = :instructorId)
              and (:semester is null or g.semester = :semester)
              and (:academicYear is null or g.academicYear = :academicYear)
              and (:remarks is null or g.remarks = :remarks)
            order by u.fullName, s.subject.subjectCode
            """)
    List<Grade> search(@Param("studentId") Long studentId,
                       @Param("scheduleId") Long scheduleId,
                       @Param("subjectId") Long subjectId,
                       @Param("instructorId") Long instructorId,
                       @Param("semester") String semester,
                       @Param("academicYear") String academicYear,
                       @Param("remarks") Grade.Remarks remarks);

    boolean existsByScheduleIdAndStudentIdAndTermAndAcademicYearAndSemester(
            Long scheduleId, Long studentId, String term, String academicYear, String semester);

    Optional<Grade> findByScheduleIdAndStudentIdAndTermAndAcademicYearAndSemester(
            Long scheduleId, Long studentId, String term, String academicYear, String semester);

    long countByStudentId(Long studentId);

    void deleteByStudentId(Long studentId);

    long countBySubmittedById(Long userId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update Grade g set g.submittedBy = null where g.submittedBy.id = :userId")
    int detachSubmittedBy(@Param("userId") Long userId);

    long countByRemarks(Grade.Remarks remarks);

    @Query("""
            select avg(g.finalRating) from Grade g
            where g.student.id = :studentId and g.finalRating is not null
            """)
    Double averageRatingByStudent(@Param("studentId") Long studentId);

    @Query("""
            select g.remarks, count(g) from Grade g group by g.remarks
            """)
    List<Object[]> countByRemarksGrouped();
}

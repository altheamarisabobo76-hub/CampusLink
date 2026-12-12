package com.campuslink.repository;

import com.campuslink.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("""
            select e from Enrollment e
            join fetch e.student st join fetch st.user u
            join fetch e.schedule s join fetch s.subject
            join fetch s.instructor i join fetch i.user
            join fetch s.classroom
            where e.student.id = :studentId
            order by s.dayOfWeek, s.startTime
            """)
    List<Enrollment> findByStudentIdDetailed(@Param("studentId") Long studentId);

    @Query("""
            select e from Enrollment e
            join fetch e.student st join fetch st.user u
            join fetch e.schedule s join fetch s.subject
            join fetch s.instructor i join fetch i.user
            join fetch s.classroom
            where e.schedule.id = :scheduleId
            order by u.fullName
            """)
    List<Enrollment> findByScheduleIdDetailed(@Param("scheduleId") Long scheduleId);

    @Query("""
            select e from Enrollment e
            join fetch e.student st join fetch st.user u
            join fetch e.schedule s join fetch s.subject
            join fetch s.instructor i join fetch i.user
            join fetch s.classroom
            where (:q is null or lower(u.fullName) like lower(concat('%', :q, '%'))
                   or lower(st.studentNumber) like lower(concat('%', :q, '%')))
              and (:scheduleId is null or s.id = :scheduleId)
              and (:studentId is null or st.id = :studentId)
              and (:status is null or e.status = :status)
              and (:instructorId is null or i.id = :instructorId)
            order by s.dayOfWeek, s.startTime, u.fullName
            """)
    List<Enrollment> search(@Param("q") String q,
                            @Param("scheduleId") Long scheduleId,
                            @Param("studentId") Long studentId,
                            @Param("status") Enrollment.Status status,
                            @Param("instructorId") Long instructorId);

    Optional<Enrollment> findByStudentIdAndScheduleId(Long studentId, Long scheduleId);

    boolean existsByStudentIdAndScheduleId(Long studentId, Long scheduleId);

    boolean existsByStudentUserIdAndScheduleId(Long userId, Long scheduleId);

    long countByScheduleId(Long scheduleId);

    long countByScheduleIdAndStatus(Long scheduleId, Enrollment.Status status);

    @Query("select e.student.user.id from Enrollment e where e.schedule.id = :scheduleId")
    List<Long> findStudentUserIdsBySchedule(@Param("scheduleId") Long scheduleId);

    void deleteByStudentId(Long studentId);

    long countByStatus(Enrollment.Status status);
}

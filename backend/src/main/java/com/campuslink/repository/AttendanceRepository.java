package com.campuslink.repository;

import com.campuslink.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    @Query("""
            select a from Attendance a
            join fetch a.schedule s join fetch s.subject
            join fetch s.instructor i join fetch i.user
            join fetch s.classroom
            join fetch a.student st join fetch st.user u
            left join fetch a.recordedBy
            where (:scheduleId is null or s.id = :scheduleId)
              and (:studentId is null or st.id = :studentId)
              and (:instructorId is null or i.id = :instructorId)
              and (:from is null or a.attendanceDate >= :from)
              and (:to is null or a.attendanceDate <= :to)
              and (:status is null or a.status = :status)
            order by a.attendanceDate desc, u.fullName
            """)
    List<Attendance> search(@Param("scheduleId") Long scheduleId,
                            @Param("studentId") Long studentId,
                            @Param("instructorId") Long instructorId,
                            @Param("from") LocalDate from,
                            @Param("to") LocalDate to,
                            @Param("status") Attendance.Status status);

    List<Attendance> findByScheduleIdAndAttendanceDateOrderByStudent_User_FullNameAsc(Long scheduleId, LocalDate date);

    Optional<Attendance> findByScheduleIdAndStudentIdAndAttendanceDate(Long scheduleId, Long studentId, LocalDate date);

    long countByStudentId(Long studentId);

    long countByStudentIdAndStatus(Long studentId, Attendance.Status status);

    void deleteByStudentId(Long studentId);

    long countByStatus(Attendance.Status status);

    @Query("""
            select a.student.id, a.student.studentNumber, a.student.user.fullName, a.status, count(a)
            from Attendance a
            where (:from is null or a.attendanceDate >= :from)
              and (:to is null or a.attendanceDate <= :to)
              and (:scheduleId is null or a.schedule.id = :scheduleId)
              and (:studentId is null or a.student.id = :studentId)
              and (:instructorId is null or a.schedule.instructor.id = :instructorId)
            group by a.student.id, a.student.studentNumber, a.student.user.fullName, a.status
            """)
    List<Object[]> summaryRows(@Param("from") LocalDate from,
                               @Param("to") LocalDate to,
                               @Param("scheduleId") Long scheduleId,
                               @Param("studentId") Long studentId,
                               @Param("instructorId") Long instructorId);

    @Query("""
            select a.attendanceDate, a.status, count(a)
            from Attendance a
            where a.attendanceDate >= :from
              and (:instructorId is null or a.schedule.instructor.id = :instructorId)
            group by a.attendanceDate, a.status
            order by a.attendanceDate
            """)
    List<Object[]> trend(@Param("from") LocalDate from, @Param("instructorId") Long instructorId);
}

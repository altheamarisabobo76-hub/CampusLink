package com.campuslink.repository;

import com.campuslink.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    @Query("""
            select s from Schedule s
            join fetch s.subject
            join fetch s.instructor i
            join fetch i.user
            join fetch s.classroom
            where (:q is null or lower(s.subject.subjectCode) like lower(concat('%', :q, '%'))
                   or lower(s.subject.subjectName) like lower(concat('%', :q, '%'))
                   or lower(s.section) like lower(concat('%', :q, '%')))
              and (:instructorId is null or i.id = :instructorId)
              and (:subjectId is null or s.subject.id = :subjectId)
              and (:classroomId is null or s.classroom.id = :classroomId)
              and (:section is null or s.section = :section)
              and (:semester is null or s.semester = :semester)
              and (:academicYear is null or s.academicYear = :academicYear)
              and (:day is null or s.dayOfWeek = :day)
              and (:status is null or s.status = :status)
            order by s.dayOfWeek, s.startTime
            """)
    List<Schedule> search(@Param("q") String q,
                          @Param("instructorId") Long instructorId,
                          @Param("subjectId") Long subjectId,
                          @Param("classroomId") Long classroomId,
                          @Param("section") String section,
                          @Param("semester") String semester,
                          @Param("academicYear") String academicYear,
                          @Param("day") Schedule.Day day,
                          @Param("status") Schedule.Status status);

    @Query("""
            select s from Schedule s
            join fetch s.subject
            join fetch s.instructor i
            join fetch i.user
            join fetch s.classroom
            where s.id = :id
            """)
    Optional<Schedule> findDetailedById(@Param("id") Long id);

    @Query("""
            select distinct s from Enrollment e
            join e.schedule s
            join fetch s.subject
            join fetch s.instructor i
            join fetch i.user
            join fetch s.classroom
            where e.student.id = :studentId and e.status = :enrollmentStatus
            order by s.dayOfWeek, s.startTime
            """)
    List<Schedule> findByStudentEnrollment(@Param("studentId") Long studentId,
                                           @Param("enrollmentStatus") com.campuslink.entity.Enrollment.Status enrollmentStatus);

    @Query("""
            select s from Schedule s
            join fetch s.subject
            join fetch s.instructor i
            join fetch i.user
            join fetch s.classroom
            where s.status = :status
              and (:day is null or s.dayOfWeek = :day)
            order by s.startTime
            """)
    List<Schedule> findActive(@Param("status") Schedule.Status status, @Param("day") Schedule.Day day);

    @Query("""
            select count(s) > 0 from Schedule s
            where (:excludeId is null or s.id <> :excludeId)
              and s.dayOfWeek = :day
              and s.status = com.campuslink.entity.Schedule.Status.ACTIVE
              and s.startTime < :endTime
              and s.endTime > :startTime
              and (s.instructor.id = :instructorId or s.classroom.id = :classroomId)
            """)
    boolean existsConflict(@Param("excludeId") Long excludeId,
                           @Param("day") Schedule.Day day,
                           @Param("startTime") LocalTime startTime,
                           @Param("endTime") LocalTime endTime,
                           @Param("instructorId") Long instructorId,
                           @Param("classroomId") Long classroomId);

    @Query("""
            select s from Schedule s
            join fetch s.subject
            join fetch s.instructor i
            join fetch i.user
            join fetch s.classroom
            where s.status = com.campuslink.entity.Schedule.Status.ACTIVE
              and s.id <> :excludeId
              and s.dayOfWeek = :day
              and s.startTime < :endTime
              and s.endTime > :startTime
              and (s.instructor.id = :instructorId or s.classroom.id = :classroomId)
            order by s.startTime
            """)
    List<Schedule> findOverlapping(@Param("excludeId") Long excludeId,
                                   @Param("day") Schedule.Day day,
                                   @Param("startTime") LocalTime startTime,
                                   @Param("endTime") LocalTime endTime,
                                   @Param("instructorId") Long instructorId,
                                   @Param("classroomId") Long classroomId);

    long countByInstructorId(Long instructorId);

    long countBySubjectId(Long subjectId);

    long countByClassroomId(Long classroomId);

    long countByStatus(Schedule.Status status);
}

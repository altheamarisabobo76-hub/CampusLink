package com.campuslink.repository;

import com.campuslink.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    Optional<Student> findByStudentNumber(String studentNumber);

    boolean existsByStudentNumber(String studentNumber);

    boolean existsByUserId(Long userId);

    long countByEnrollmentStatus(Student.EnrollmentStatus status);

    @Query("select s from Student s join fetch s.user u order by u.fullName")
    List<Student> findAllDetailed();

    @Query("""
            select s from Student s join fetch s.user u
            where (:q is null or lower(u.fullName) like lower(concat('%', :q, '%'))
                   or lower(s.studentNumber) like lower(concat('%', :q, '%'))
                   or lower(u.email) like lower(concat('%', :q, '%')))
              and (:program is null or s.program = :program)
              and (:yearLevel is null or s.yearLevel = :yearLevel)
            order by u.fullName
            """)
    List<Student> search(@Param("q") String q,
                         @Param("program") String program,
                         @Param("yearLevel") Integer yearLevel);

    @Query("select s.program, count(s) from Student s group by s.program order by s.program")
    List<Object[]> countByProgram();
}

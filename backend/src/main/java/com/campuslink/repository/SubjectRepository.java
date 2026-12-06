package com.campuslink.repository;

import com.campuslink.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    boolean existsBySubjectCode(String subjectCode);

    @Query("""
            select s from Subject s
            where (:q is null or lower(s.subjectCode) like lower(concat('%', :q, '%'))
                   or lower(s.subjectName) like lower(concat('%', :q, '%')))
              and (:program is null or s.program = :program)
              and (:semester is null or s.semester = :semester)
            order by s.subjectCode
            """)
    List<Subject> search(@Param("q") String q,
                         @Param("program") String program,
                         @Param("semester") String semester);

    List<Subject> findAllByOrderBySubjectCodeAsc();
}

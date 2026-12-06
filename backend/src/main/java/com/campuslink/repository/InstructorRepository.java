package com.campuslink.repository;

import com.campuslink.entity.Instructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InstructorRepository extends JpaRepository<Instructor, Long> {

    Optional<Instructor> findByUserId(Long userId);

    Optional<Instructor> findByEmployeeNumber(String employeeNumber);

    boolean existsByEmployeeNumber(String employeeNumber);

    boolean existsByUserId(Long userId);

    @Query("select i from Instructor i join fetch i.user u order by u.fullName")
    List<Instructor> findAllDetailed();

    @Query("""
            select i from Instructor i join fetch i.user u
            where (:q is null or lower(u.fullName) like lower(concat('%', :q, '%'))
                   or lower(i.employeeNumber) like lower(concat('%', :q, '%'))
                   or lower(u.email) like lower(concat('%', :q, '%')))
              and (:department is null or i.department = :department)
            order by u.fullName
            """)
    List<Instructor> search(@Param("q") String q, @Param("department") String department);

    @Query("select i.department, count(i) from Instructor i group by i.department order by i.department")
    List<Object[]> countByDepartment();
}

package com.campuslink.repository;

import com.campuslink.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    @Query("""
            select a from ActivityLog a left join fetch a.user u
            where (:q is null or lower(a.action) like lower(concat('%', :q, '%'))
                   or lower(a.description) like lower(concat('%', :q, '%'))
                   or lower(u.username) like lower(concat('%', :q, '%')))
              and (:action is null or a.action = :action)
              and (:from is null or a.createdAt >= :from)
              and (:to is null or a.createdAt <= :to)
            order by a.createdAt desc
            """)
    List<ActivityLog> search(@Param("q") String q,
                             @Param("action") String action,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to,
                             org.springframework.data.domain.Pageable pageable);

    List<ActivityLog> findTop10ByOrderByCreatedAtDesc();

    long countByCreatedAtAfter(LocalDateTime time);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update ActivityLog a set a.user = null where a.user.id = :userId")
    int detachUser(@Param("userId") Long userId);

    void deleteByUserId(Long userId);
}

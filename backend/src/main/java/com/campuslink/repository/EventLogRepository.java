package com.campuslink.repository;

import com.campuslink.entity.EventLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    Optional<EventLog> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    List<EventLog> findTop100ByOrderByCreatedAtDesc();

    long countByStatus(EventLog.Status status);

    @Query("""
            select e from EventLog e
            where (:q is null or lower(e.eventType) like lower(concat('%', :q, '%'))
                   or lower(e.eventId) like lower(concat('%', :q, '%')))
              and (:status is null or e.status = :status)
            order by e.createdAt desc
            """)
    List<EventLog> search(@Param("q") String q,
                          @Param("status") EventLog.Status status,
                          org.springframework.data.domain.Pageable pageable);

    List<EventLog> findTop10ByStatusOrderByCreatedAtDesc(EventLog.Status status);
}

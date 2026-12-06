package com.campuslink.repository;

import com.campuslink.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("""
            select a from Announcement a
            join fetch a.author
            left join fetch a.schedule s
            left join fetch s.subject
            left join fetch s.instructor i
            left join fetch i.user
            left join fetch s.classroom
            where (:q is null or lower(a.title) like lower(concat('%', :q, '%'))
                   or lower(a.content) like lower(concat('%', :q, '%')))
              and (:audience is null or a.targetAudience = :audience)
              and (:status is null or a.status = :status)
              and (:authorId is null or a.author.id = :authorId)
            order by a.createdAt desc
            """)
    List<Announcement> search(@Param("q") String q,
                              @Param("audience") Announcement.Audience audience,
                              @Param("status") Announcement.Status status,
                              @Param("authorId") Long authorId);

    @Query("""
            select a from Announcement a
            join fetch a.author
            left join fetch a.schedule s
            left join fetch s.subject
            where a.status = :status and a.targetAudience in :audiences
            order by a.priority desc, a.publishedAt desc
            """)
    List<Announcement> findVisible(@Param("status") Announcement.Status status,
                                   @Param("audiences") List<Announcement.Audience> audiences);

    @Query("""
            select a from Announcement a
            join fetch a.author
            left join fetch a.schedule s
            left join fetch s.subject
            where a.status = :status and a.targetAudience in :audiences
            order by a.priority desc, a.publishedAt desc
            """)
    List<Announcement> findVisibleLimited(@Param("status") Announcement.Status status,
                                          @Param("audiences") List<Announcement.Audience> audiences,
                                          org.springframework.data.domain.Pageable pageable);

    long countByStatus(Announcement.Status status);

    long countByAuthorId(Long authorId);
}

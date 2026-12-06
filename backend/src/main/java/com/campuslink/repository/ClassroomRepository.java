package com.campuslink.repository;

import com.campuslink.entity.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {

    boolean existsByRoomCode(String roomCode);

    @Query("""
            select c from Classroom c
            where (:q is null or lower(c.roomCode) like lower(concat('%', :q, '%'))
                   or lower(c.roomName) like lower(concat('%', :q, '%'))
                   or lower(c.building) like lower(concat('%', :q, '%')))
              and (:roomType is null or c.roomType = :roomType)
            order by c.roomCode
            """)
    List<Classroom> search(@Param("q") String q, @Param("roomType") String roomType);

    List<Classroom> findAllByOrderByRoomCodeAsc();
}

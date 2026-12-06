package com.campuslink.repository;

import com.campuslink.entity.Role;
import com.campuslink.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByUsernameOrEmail(String username, String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    long countByRole_Name(Role.RoleName roleName);

    long countByStatus(User.Status status);

    List<User> findByRole_NameAndStatus(Role.RoleName roleName, User.Status status);

    List<User> findByStatus(User.Status status);

    @Query("""
            select u from User u
            where (:q is null or lower(u.username) like lower(concat('%', :q, '%'))
                   or lower(u.fullName) like lower(concat('%', :q, '%'))
                   or lower(u.email) like lower(concat('%', :q, '%')))
              and (:role is null or u.role.name = :role)
              and (:status is null or u.status = :status)
            order by u.createdAt desc
            """)
    List<User> search(@Param("q") String q,
                      @Param("role") Role.RoleName role,
                      @Param("status") User.Status status);
}

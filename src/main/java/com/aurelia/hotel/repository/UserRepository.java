package com.aurelia.hotel.repository;

import com.aurelia.hotel.persistence.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    @Query("""
        SELECT u FROM User u
        WHERE (:search = '' OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(u.role) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:status = '' OR (:status = 'enabled' AND u.enabled = true)
                           OR (:status = 'disabled' AND u.enabled = false))
        """)
    Page<User> search(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );
}

package com.comp.web.repository;

import com.comp.web.model.entity.ERole;
import com.comp.web.model.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByUsernameIgnoreCase(String username);

    Boolean existsByUsername(String username);

    Boolean existsByEmail(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    /**
     * Leaderboard order, optionally narrowed to a country and/or an establishment.
     * Ties are broken by username so pages are stable.
     */
    @Query("SELECT u FROM User u WHERE (CAST(:country AS String) IS NULL OR u.countryCode = CAST(:country AS String)) "
            + "AND (CAST(:establishment AS String) IS NULL OR LOWER(u.establishment) = LOWER(CAST(:establishment AS String))) "
            + "ORDER BY u.totalScore DESC, u.username ASC")
    Page<User> findLeaderboard(@Param("country") String country,
                               @Param("establishment") String establishment,
                               Pageable pageable);

    /** Users strictly ahead of the given score in the same scope: their count plus one is the rank. */
    @Query("SELECT COUNT(u) FROM User u WHERE u.totalScore > :score "
            + "AND (CAST(:country AS String) IS NULL OR u.countryCode = CAST(:country AS String)) "
            + "AND (CAST(:establishment AS String) IS NULL OR LOWER(u.establishment) = LOWER(CAST(:establishment AS String)))")
    long countAhead(@Param("score") int score,
                    @Param("country") String country,
                    @Param("establishment") String establishment);

    @Query("SELECT u FROM User u WHERE (CAST(:q AS String) IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', CAST(:q AS String), '%')) "
            + "OR LOWER(u.email) LIKE LOWER(CONCAT('%', CAST(:q AS String), '%')))")
    Page<User> search(@Param("q") String q, Pageable pageable);

    @Query("SELECT COUNT(DISTINCT u) FROM User u JOIN u.roles r WHERE r.name = :role")
    long countByRole(@Param("role") ERole role);

    @Query("SELECT DISTINCT u.countryCode FROM User u WHERE u.countryCode IS NOT NULL ORDER BY u.countryCode")
    List<String> findDistinctCountries();

    @Query("SELECT DISTINCT u.establishment FROM User u WHERE u.establishment IS NOT NULL ORDER BY u.establishment")
    List<String> findDistinctEstablishments();

    @Modifying
    @Query("UPDATE User u SET u.totalScore = :totalScore WHERE u.id = :userId")
    void updateTotalScore(@Param("userId") Long userId, @Param("totalScore") Integer totalScore);

    @Modifying
    @Query("UPDATE User u SET u.totalScore = COALESCE(u.totalScore, 0) + :points WHERE u.id = :userId")
    void addToTotalScore(@Param("userId") Long userId, @Param("points") int points);
}

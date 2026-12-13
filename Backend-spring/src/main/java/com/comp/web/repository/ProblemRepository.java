package com.comp.web.repository;

import com.comp.web.model.entity.EProblemType;
import com.comp.web.model.entity.Problem;
import com.comp.web.model.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProblemRepository extends JpaRepository<Problem, Long> {

    Page<Problem> findByType(EProblemType type, Pageable pageable);

    Page<Problem> findByDifficultyLevel(Integer difficultyLevel, Pageable pageable);

    @EntityGraph(attributePaths = "createdBy")
    Page<Problem> findByCreatedBy(User createdBy, Pageable pageable);

    List<Problem> findByTypeAndDifficultyLevel(EProblemType type, Integer difficultyLevel);

    /** Problem list with optional filters; every argument may be null. */
    @EntityGraph(attributePaths = "createdBy")
    @Query("SELECT p FROM Problem p WHERE (:type IS NULL OR p.type = :type) "
            + "AND (:difficulty IS NULL OR p.difficultyLevel = :difficulty) "
            + "AND (CAST(:search AS String) IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%')))")
    Page<Problem> search(@Param("type") EProblemType type,
                         @Param("difficulty") Integer difficulty,
                         @Param("search") String search,
                         Pageable pageable);
}

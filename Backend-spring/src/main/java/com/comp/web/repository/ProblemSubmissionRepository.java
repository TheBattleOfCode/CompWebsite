package com.comp.web.repository;

import com.comp.web.model.entity.Problem;
import com.comp.web.model.entity.ProblemSubmission;
import com.comp.web.model.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProblemSubmissionRepository extends JpaRepository<ProblemSubmission, Long> {

    List<ProblemSubmission> findByUserAndProblem(User user, Problem problem);

    @EntityGraph(attributePaths = {"problem", "user"})
    Page<ProblemSubmission> findByUser(User user, Pageable pageable);

    @EntityGraph(attributePaths = {"problem", "user"})
    Page<ProblemSubmission> findByProblem(Problem problem, Pageable pageable);

    /** Highest score first, earliest first among equals: one row even when several submissions tie. */
    @EntityGraph(attributePaths = {"problem", "user"})
    Optional<ProblemSubmission> findFirstByUserAndProblemOrderByScoreDescSubmittedAtAsc(User user, Problem problem);

    boolean existsByUserAndProblemAndIsCorrectTrue(User user, Problem problem);

    long countByUserAndProblem(User user, Problem problem);

    long countByUser(User user);

    long countByIsCorrectTrue();

    @Query("SELECT COUNT(DISTINCT ps.problem.id) FROM ProblemSubmission ps WHERE ps.user = :user AND ps.isCorrect = true")
    Long countSolvedProblemsByUser(@Param("user") User user);

    /** Points are awarded once per problem, so the sum of all submission scores is the user's total. */
    @Query("SELECT COALESCE(SUM(ps.score), 0) FROM ProblemSubmission ps WHERE ps.user = :user")
    Integer getTotalScoreByUser(@Param("user") User user);

    @Query("SELECT DISTINCT ps.problem.id FROM ProblemSubmission ps "
            + "WHERE ps.user.id = :userId AND ps.isCorrect = true AND ps.problem.id IN :problemIds")
    List<Long> findSolvedProblemIds(@Param("userId") Long userId, @Param("problemIds") Collection<Long> problemIds);

    @Query("SELECT ps.problem.id, COUNT(DISTINCT ps.user.id) FROM ProblemSubmission ps "
            + "WHERE ps.isCorrect = true AND ps.problem.id IN :problemIds GROUP BY ps.problem.id")
    List<Object[]> countSolversByProblem(@Param("problemIds") Collection<Long> problemIds);

    /** Per user: [userId, submissions, distinct problems solved]. */
    @Query("SELECT ps.user.id, COUNT(ps), COUNT(DISTINCT CASE WHEN ps.isCorrect = true THEN ps.problem.id END) "
            + "FROM ProblemSubmission ps WHERE ps.user.id IN :userIds GROUP BY ps.user.id")
    List<Object[]> statsByUsers(@Param("userIds") Collection<Long> userIds);

    /** Per user: [userId, sum of scores], for every user with at least one submission. */
    @Query("SELECT ps.user.id, COALESCE(SUM(ps.score), 0) FROM ProblemSubmission ps GROUP BY ps.user.id")
    List<Object[]> totalScoresByUser();

    @Query("SELECT DISTINCT ps.user.id FROM ProblemSubmission ps WHERE ps.problem = :problem")
    List<Long> findUserIdsByProblem(@Param("problem") Problem problem);

    @Query("SELECT COALESCE(SUM(ps.score), 0) FROM ProblemSubmission ps WHERE ps.user.id = :userId")
    Integer sumScoreByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM ProblemSubmission ps WHERE ps.problem = :problem")
    int deleteByProblem(@Param("problem") Problem problem);
}

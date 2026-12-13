package com.comp.web.repository;

import com.comp.web.model.entity.Problem;
import com.comp.web.model.entity.ProblemChallenge;
import com.comp.web.model.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProblemChallengeRepository extends JpaRepository<ProblemChallenge, Long> {

    Optional<ProblemChallenge> findByUserAndProblem(User user, Problem problem);

    @Query("SELECT c FROM ProblemChallenge c WHERE c.user.id = :userId AND c.problem.id = :problemId")
    Optional<ProblemChallenge> findByUserIdAndProblemId(@Param("userId") Long userId,
                                                        @Param("problemId") Long problemId);

    /**
     * Locks the user's challenge for a problem. Submissions take this lock, so two answers from the same
     * user to the same problem are graded one after the other and points cannot be awarded twice.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ProblemChallenge c WHERE c.user.id = :userId AND c.problem.id = :problemId")
    Optional<ProblemChallenge> findForUpdate(@Param("userId") Long userId, @Param("problemId") Long problemId);

    @Modifying
    @Query("DELETE FROM ProblemChallenge c WHERE c.problem = :problem")
    int deleteByProblem(@Param("problem") Problem problem);

    @Modifying
    @Query("DELETE FROM ProblemChallenge c WHERE c.user = :user")
    int deleteByUser(@Param("user") User user);
}

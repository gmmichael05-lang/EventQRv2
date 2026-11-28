package com.eventqr.milestone;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, Long> {
    List<QuizQuestion> findByMilestoneIdOrderByQuestionId(Long milestoneId);

    List<QuizQuestion> findByMilestoneIdInOrderByQuestionId(Collection<Long> milestoneIds);

    @Modifying
    @Query("delete from QuizQuestion q where q.milestoneId = :milestoneId")
    void deleteByMilestoneId(Long milestoneId);
}

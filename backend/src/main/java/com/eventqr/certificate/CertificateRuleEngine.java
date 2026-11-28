package com.eventqr.certificate;

import java.util.List;
import org.springframework.stereotype.Component;

/** Highest type first: Excellence, Completion, Participation, Attendance (SRS 3.1, design section 8). */
@Component
public class CertificateRuleEngine {
    /** minScorePct null: no minimum set for this graded milestone. score null: not completed. */
    public record GradedResult(Integer minScorePct, Integer score, Integer maxScore) {
    }

    public record CertificateInput(int progressPct, int countedCompletions, List<GradedResult> graded) {
    }

    public record Decision(CertificateType type, String ruleApplied) {
    }

    public Decision decide(CertificateInput in, Integer participationThresholdPct, boolean excellenceRequiresCompletion) {
        List<GradedResult> withMinimum = in.graded().stream().filter(g -> g.minScorePct() != null).toList();
        boolean allMet = !withMinimum.isEmpty() && withMinimum.stream().allMatch(CertificateRuleEngine::met);
        if (allMet && (!excellenceRequiresCompletion || in.progressPct() == 100)) {
            return new Decision(CertificateType.EXCELLENCE, excellenceRequiresCompletion
                    ? "Excellence: every minimum score met and all milestones completed"
                    : "Excellence: every minimum score met");
        }
        if (in.progressPct() == 100) {
            return new Decision(CertificateType.COMPLETION, "Completion: all milestones completed (100%)");
        }
        if (participationThresholdPct != null) {
            if (in.progressPct() >= participationThresholdPct) {
                return new Decision(CertificateType.PARTICIPATION,
                        "Participation: reached " + participationThresholdPct + "% progress");
            }
        } else if (in.countedCompletions() >= 1) {
            return new Decision(CertificateType.PARTICIPATION, "Participation: at least one milestone completed");
        }
        return new Decision(CertificateType.ATTENDANCE, participationThresholdPct != null
                ? "Attendance: attended, below " + participationThresholdPct + "% progress"
                : "Attendance: attended without completing a milestone");
    }

    private static boolean met(GradedResult g) {
        if (g.score() == null || g.maxScore() == null || g.maxScore() <= 0) {
            return false;
        }
        return g.score() * 100L >= (long) g.minScorePct() * g.maxScore();
    }
}

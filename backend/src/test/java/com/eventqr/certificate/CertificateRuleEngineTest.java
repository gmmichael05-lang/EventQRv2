package com.eventqr.certificate;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventqr.certificate.CertificateRuleEngine.CertificateInput;
import com.eventqr.certificate.CertificateRuleEngine.GradedResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class CertificateRuleEngineTest {
    final CertificateRuleEngine engine = new CertificateRuleEngine();

    CertificateType decide(int progress, int completed, Integer threshold, boolean requireAll, GradedResult... graded) {
        return engine.decide(new CertificateInput(progress, completed, List.of(graded)), threshold, requireAll).type();
    }

    @Test
    void highestTypeWins() {
        GradedResult aced = new GradedResult(80, 9, 10);
        assertThat(decide(100, 3, null, true, aced)).isEqualTo(CertificateType.EXCELLENCE);
        assertThat(decide(100, 3, null, true, new GradedResult(80, 7, 10))).isEqualTo(CertificateType.COMPLETION);
        assertThat(decide(50, 2, null, true, aced)).isEqualTo(CertificateType.PARTICIPATION);
        assertThat(decide(50, 2, null, false, aced)).isEqualTo(CertificateType.EXCELLENCE);
        assertThat(decide(0, 0, null, true)).isEqualTo(CertificateType.ATTENDANCE);
    }

    @Test
    void aSetPercentageReplacesTheOneMilestoneRule() {
        assertThat(decide(20, 1, 40, true)).isEqualTo(CertificateType.ATTENDANCE);
        assertThat(decide(40, 2, 40, true)).isEqualTo(CertificateType.PARTICIPATION);
        assertThat(decide(20, 1, null, true)).isEqualTo(CertificateType.PARTICIPATION);
    }

    @Test
    void excellenceNeedsAMinimumScoreAndEveryOneMet() {
        assertThat(decide(100, 3, null, true, new GradedResult(null, 10, 10))).isEqualTo(CertificateType.COMPLETION);
        assertThat(decide(100, 3, null, true, new GradedResult(80, 9, 10), new GradedResult(80, null, 10)))
                .isEqualTo(CertificateType.COMPLETION);
        assertThat(decide(100, 3, null, true, new GradedResult(80, 8, 10), new GradedResult(null, 0, 10)))
                .isEqualTo(CertificateType.EXCELLENCE);
        assertThat(decide(100, 3, null, true, new GradedResult(100, 0, 0))).isEqualTo(CertificateType.COMPLETION);
    }
}

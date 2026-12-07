package com.eventqr.certificate;

import static com.eventqr.certificate.CertificateType.ATTENDANCE;
import static com.eventqr.certificate.CertificateType.COMPLETION;
import static com.eventqr.certificate.CertificateType.EXCELLENCE;
import static com.eventqr.certificate.CertificateType.PARTICIPATION;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CertificateTypeTest {
    @Test
    void attendanceOnlyGetsAttendance() {
        assertThat(ATTENDANCE.earned(0)).containsExactly(ATTENDANCE);
    }

    @Test
    void someMilestonesGetAttendanceAndParticipation() {
        assertThat(PARTICIPATION.earned(40)).containsExactly(ATTENDANCE, PARTICIPATION);
    }

    @Test
    void allMilestonesAddCompletion() {
        assertThat(COMPLETION.earned(100)).containsExactly(ATTENDANCE, PARTICIPATION, COMPLETION);
    }

    @Test
    void acedGradedMilestonesAddExcellence() {
        assertThat(EXCELLENCE.earned(100)).isEqualTo(List.of(ATTENDANCE, PARTICIPATION, COMPLETION, EXCELLENCE));
    }

    @Test
    void excellenceWithoutFullCompletionSkipsCompletion() {
        assertThat(EXCELLENCE.earned(60)).containsExactly(ATTENDANCE, PARTICIPATION, EXCELLENCE);
    }
}

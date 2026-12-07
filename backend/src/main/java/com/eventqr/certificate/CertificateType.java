package com.eventqr.certificate;

import java.util.ArrayList;
import java.util.List;

public enum CertificateType {
    EXCELLENCE, COMPLETION, PARTICIPATION, ATTENDANCE;

    /**
     * Every certificate an attendee holds when the highest one decided is this type: attendance always, participation
     * from the second level up, completion only when all milestones are done, excellence on top.
     */
    public List<CertificateType> earned(int progressPct) {
        List<CertificateType> out = new ArrayList<>();
        out.add(ATTENDANCE);
        if (this != ATTENDANCE) {
            out.add(PARTICIPATION);
        }
        if ((this == COMPLETION || this == EXCELLENCE) && progressPct == 100) {
            out.add(COMPLETION);
        }
        if (this == EXCELLENCE) {
            out.add(EXCELLENCE);
        }
        return out;
    }
}

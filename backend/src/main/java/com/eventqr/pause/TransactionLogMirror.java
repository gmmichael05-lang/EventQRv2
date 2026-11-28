package com.eventqr.pause;

import com.eventqr.integration.TransactionLogWriter;
import org.springframework.stereotype.Component;

/** Copies PAUSE and RESUME entries to the existing TRANSACTION_LOG (SDD 4.3, optional). */
@Component
class TransactionLogMirror {
    private final TransactionLogWriter writer;

    TransactionLogMirror(TransactionLogWriter writer) {
        this.writer = writer;
    }

    void mirror(PauseActivityEntry e) {
        if (e.getEntryType() == EntryType.PAUSE || e.getEntryType() == EntryType.RESUME) {
            writer.write(e.getEventId(), e.getRegistrationId(), e.getActorUserId(), e.getEntryType().name(),
                    e.getResult().name(), e.getDetail());
        }
    }
}

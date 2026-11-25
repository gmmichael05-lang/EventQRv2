package com.eventqr.core.log;

import com.eventqr.integration.TransactionLogWriter;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
class TransactionLogService implements TransactionLogWriter {
    private final TransactionLogRepository logs;
    private final Clock clock;

    TransactionLogService(TransactionLogRepository logs, Clock clock) {
        this.logs = logs;
        this.clock = clock;
    }

    @Override
    public void write(Long eventId, Long registrationId, Long actorUserId, String type, String result, String detail) {
        logs.save(new TransactionLog(eventId, registrationId, actorUserId, type, result, detail, clock.instant()));
    }
}

package com.eventqr.integration;

/** Writes to the existing TRANSACTION_LOG, in the caller's transaction. */
public interface TransactionLogWriter {
    void write(Long eventId, Long registrationId, Long actorUserId, String type, String result, String detail);
}

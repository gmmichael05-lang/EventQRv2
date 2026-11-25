package com.eventqr.integration;

import java.time.Instant;

/** Published in the transaction that saves a booth or session visit. */
public record VisitRecorded(Long visitTransactionId, Long registrationId, Long scanPurposeId, Long eventId,
                            Instant visitedAt) {
}

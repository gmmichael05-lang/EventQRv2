package com.eventqr.core.log;

import org.springframework.data.jpa.repository.JpaRepository;

interface TransactionLogRepository extends JpaRepository<TransactionLog, Long> {
}

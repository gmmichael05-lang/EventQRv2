package com.eventqr.core.scan;

import org.springframework.data.jpa.repository.JpaRepository;

interface VisitTransactionRepository extends JpaRepository<VisitTransaction, Long> {
    boolean existsByRegistrationIdAndScanPurposeId(Long registrationId, Long scanPurposeId);
}

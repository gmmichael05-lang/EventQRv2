package com.eventqr.evaluation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface BaselineRecordRepository extends JpaRepository<BaselineRecord, Long> {
    Optional<BaselineRecord> findByEventId(Long eventId);
}

interface EvaluationSampleRepository extends JpaRepository<EvaluationSample, Long> {
    List<EvaluationSample> findByEventIdOrderBySampleId(Long eventId);

    boolean existsByEventId(Long eventId);
}

interface ManualVerificationRepository extends JpaRepository<ManualVerification, Long> {
    Optional<ManualVerification> findBySampleId(Long sampleId);

    List<ManualVerification> findBySampleIdIn(List<Long> sampleIds);
}

interface RelayTestAccountRepository extends JpaRepository<RelayTestAccount, Long> {
    List<RelayTestAccount> findByEventId(Long eventId);

    @Modifying
    @Query("delete from RelayTestAccount r where r.eventId = :eventId")
    void deleteByEventId(Long eventId);
}

interface EvaluationMetricReportRepository extends JpaRepository<EvaluationMetricReport, Long> {
}

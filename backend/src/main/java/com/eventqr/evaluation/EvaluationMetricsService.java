package com.eventqr.evaluation;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.evaluation.AgreementCalculator.Agreement;
import com.eventqr.evaluation.BaselineService.BaselineDto;
import com.eventqr.evaluation.MarshalTimeCalculator.MarshalTimes;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.participation.CsvWriter;
import com.eventqr.participation.PdfWriter;
import com.eventqr.participation.ReportExportService.ReportFile;
import com.eventqr.participation.ReportFormat;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M13. */
@Service
class EvaluationMetricsService {
    record MetricsDto(Ratio progressAccuracy, Ratio certificateAgreement, Ratio relayPrevention, Long avgPauseCheckMs,
                      Long avgResumeMs, int sampled, int entered, BaselineDto baseline, Instant generatedAt) {
    }

    record TestAccountDto(Long registrationId, String attendeeName) {
    }

    private final AgreementCalculator agreement;
    private final RelayPreventionCalculator relay;
    private final MarshalTimeCalculator marshalTime;
    private final BaselineService baselines;
    private final EvaluationMetricReportRepository reports;
    private final RelayTestAccountRepository testAccounts;
    private final RegistrationReader registrations;
    private final MilestoneSettingsService settings;
    private final EventAccessChecker access;
    private final Clock clock;

    EvaluationMetricsService(AgreementCalculator agreement, RelayPreventionCalculator relay,
                             MarshalTimeCalculator marshalTime, BaselineService baselines,
                             EvaluationMetricReportRepository reports, RelayTestAccountRepository testAccounts,
                             RegistrationReader registrations, MilestoneSettingsService settings,
                             EventAccessChecker access, Clock clock) {
        this.agreement = agreement;
        this.relay = relay;
        this.marshalTime = marshalTime;
        this.baselines = baselines;
        this.reports = reports;
        this.testAccounts = testAccounts;
        this.registrations = registrations;
        this.settings = settings;
        this.access = access;
        this.clock = clock;
    }

    /** Each call saves a snapshot (SDD 5.2 sequence). */
    @Transactional
    MetricsDto compute(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        Agreement a = agreement.compute(eventId);
        Ratio r = relay.rate(eventId);
        MarshalTimes t = marshalTime.averages(eventId);
        Instant now = clock.instant();
        reports.save(new EvaluationMetricReport(eventId, pct(a.progressAccuracy()), pct(a.certificateAgreement()), pct(r),
                t.avgPauseCheckMs(), t.avgResumeMs(), user.userId(), now));
        return new MetricsDto(a.progressAccuracy(), a.certificateAgreement(), r, t.avgPauseCheckMs(), t.avgResumeMs(),
                a.sampled(), a.entered(), baselines.find(eventId), now);
    }

    @Transactional
    ReportFile export(Long eventId, ReportFormat format, CurrentUser user) {
        MetricsDto m = compute(eventId, user);
        List<String> header = List.of("Measure", "Numerator", "Denominator", "Value", "Target", "Status");
        List<List<String>> rows = new ArrayList<>();
        rows.add(row("Progress accuracy", m.progressAccuracy()));
        rows.add(row("Certificate-type agreement", m.certificateAgreement()));
        rows.add(row("Relay prevention", m.relayPrevention()));
        rows.add(List.of("Average marshal time per pause check (ms)", "", "", text(m.avgPauseCheckMs()), "No target", ""));
        rows.add(List.of("Average marshal time per resume (ms)", "", "", text(m.avgResumeMs()), "No target", ""));
        BaselineDto b = m.baseline();
        if (b != null) {
            rows.add(List.of("Baseline verification method", "", "", b.verificationMethod(), "", ""));
            rows.add(List.of("Baseline certificate basis", "", "", b.certificateBasis(), "", ""));
            rows.add(List.of("Baseline time spent (min)", "", "", String.valueOf(b.timeSpentMin()), "", ""));
        }
        String base = "evaluation-metrics-" + eventId;
        if (format == ReportFormat.CSV) {
            CsvWriter csv = new CsvWriter().row(header);
            rows.forEach(csv::row);
            return new ReportFile(base + ".csv", "text/csv; charset=UTF-8", csv.bytes());
        }
        return new ReportFile(base + ".pdf", "application/pdf", PdfWriter.report("Evaluation metrics",
                List.of("Sampled attendees: " + m.sampled() + ", entered: " + m.entered()), header, rows));
    }

    @Transactional(readOnly = true)
    List<TestAccountDto> testAccounts(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        return list(eventId);
    }

    @Transactional
    List<TestAccountDto> setTestAccounts(Long eventId, List<Long> registrationIds, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        Set<Long> valid = registrations.listByEvent(eventId).stream().map(RegistrationInfo::registrationId)
                .collect(Collectors.toSet());
        List<Long> ids = registrationIds == null ? List.of() : registrationIds.stream().distinct().toList();
        if (!valid.containsAll(ids)) {
            throw ApiException.invalidField("registrationIds", "Choose attendees registered for this event.");
        }
        testAccounts.deleteByEventId(eventId);
        testAccounts.flush();
        ids.forEach(id -> testAccounts.save(new RelayTestAccount(eventId, id, user.userId(), clock.instant())));
        return list(eventId);
    }

    private List<TestAccountDto> list(Long eventId) {
        return testAccounts.findByEventId(eventId).stream()
                .map(t -> new TestAccountDto(t.getRegistrationId(), registrations.require(t.getRegistrationId()).attendeeName()))
                .toList();
    }

    private static List<String> row(String name, Ratio r) {
        return List.of(name, String.valueOf(r.numerator()), String.valueOf(r.denominator()),
                r.percent() == null ? "No data" : r.percent() + "%", "At least " + (int) r.targetPct() + "%",
                r.met() == null ? "" : r.met() ? "Met" : "Not met");
    }

    private static String text(Long v) {
        return v == null ? "No data" : String.valueOf(v);
    }

    private static BigDecimal pct(Ratio r) {
        return r.percent() == null ? null : BigDecimal.valueOf(r.percent());
    }
}

package com.eventqr.participation;

import com.eventqr.certificate.CertificateDecision;
import com.eventqr.certificate.CertificateDecisionRepository;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.milestone.Milestone;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.participation.MilestoneDashboardService.AttendeeRowDto;
import com.eventqr.participation.MilestoneDashboardService.DashboardDto;
import com.eventqr.pause.LogResult;
import com.eventqr.pause.PauseActivityEntry;
import com.eventqr.pause.PauseActivityLogRepository;
import com.eventqr.pause.PauseHistoryQueryService;
import com.eventqr.pause.PauseHistoryQueryService.AttendeeTotalDto;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CSV: one row per attendee (SDD 2.2 report columns). PDF: the event summary and the same table. */
@Service
public class ReportExportService {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("Asia/Manila"));

    public record ReportFile(String fileName, String contentType, byte[] bytes) {
    }

    private final MilestoneDashboardService dashboard;
    private final MilestoneRepository milestones;
    private final MilestoneCompletionRepository completions;
    private final RegistrationReader registrations;
    private final PauseActivityLogRepository logs;
    private final PauseHistoryQueryService history;
    private final CertificateDecisionRepository decisions;
    private final EventAccessChecker access;
    private final MilestoneSettingsService settings;

    ReportExportService(MilestoneDashboardService dashboard, MilestoneRepository milestones,
                        MilestoneCompletionRepository completions, RegistrationReader registrations,
                        PauseActivityLogRepository logs, PauseHistoryQueryService history,
                        CertificateDecisionRepository decisions, EventAccessChecker access,
                        MilestoneSettingsService settings) {
        this.dashboard = dashboard;
        this.milestones = milestones;
        this.completions = completions;
        this.registrations = registrations;
        this.logs = logs;
        this.history = history;
        this.decisions = decisions;
        this.access = access;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public ReportFile export(Long eventId, ReportFormat format, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        DashboardDto board = dashboard.dashboard(eventId, user);
        List<Milestone> all = milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId);
        Map<Long, Map<Long, MilestoneCompletion>> done = new HashMap<>();
        completions.ofEvent(eventId).forEach(c -> done.computeIfAbsent(c.getRegistrationId(), k -> new HashMap<>())
                .put(c.getMilestoneId(), c));
        List<PauseActivityEntry> log = logs.findByEventIdOrderByLogIdDesc(eventId);
        Map<Long, String> names = registrations.listByEvent(eventId).stream()
                .collect(Collectors.toMap(RegistrationInfo::registrationId, RegistrationInfo::attendeeName));
        Map<Long, AttendeeTotalDto> totals = history.totals(eventId, event, log, names).stream()
                .collect(Collectors.toMap(AttendeeTotalDto::registrationId, Function.identity()));
        Map<Long, CertificateDecision> finals = decisions.ofEvent(eventId).stream()
                .collect(Collectors.toMap(CertificateDecision::getRegistrationId, Function.identity()));

        List<String> header = new ArrayList<>(List.of("Attendee ID", "Attendee name", "Participation status"));
        all.forEach(m -> header.add(m.getName()));
        header.addAll(List.of("Progress %", "Pauses", "Total paused (min)", "Flagged attempts", "Certificate type",
                "Send status", "Organizer manual check"));
        List<List<String>> rows = new ArrayList<>();
        for (AttendeeRowDto a : board.attendees()) {
            List<String> row = new ArrayList<>(List.of(String.valueOf(a.registrationId()), a.attendeeName(), a.status().name()));
            for (Milestone m : all) {
                MilestoneCompletion c = done.getOrDefault(a.registrationId(), Map.of()).get(m.getMilestoneId());
                row.add(c == null ? "" : TIME.format(c.getCompletedAt()) + (c.getScore() == null ? ""
                        : " (" + c.getScore() + "/" + m.getMaxScore() + ")"));
            }
            AttendeeTotalDto t = totals.get(a.registrationId());
            CertificateDecision d = finals.get(a.registrationId());
            row.add(String.valueOf(a.progressPct()));
            row.add(t == null ? "0" : String.valueOf(t.pauses()));
            row.add(t == null ? "0" : String.valueOf(Math.round(t.totalPausedSec() / 60.0)));
            row.add(String.valueOf(log.stream().filter(e -> a.registrationId().equals(e.getRegistrationId())
                    && e.getResult() == LogResult.FLAGGED).count()));
            row.add(d != null ? d.getCertificateType().name() : a.proposedType() == null ? "" : a.proposedType() + " (proposed)");
            row.add(d == null ? "" : d.getSendStatus());
            row.add("");
            rows.add(row);
        }
        String base = "milestone-report-" + eventId;
        if (format == ReportFormat.CSV) {
            CsvWriter csv = new CsvWriter().row(header);
            rows.forEach(csv::row);
            return new ReportFile(base + ".csv", "text/csv; charset=UTF-8", csv.bytes());
        }
        DashboardSummary s = board.summary();
        List<String> summary = List.of(
                "Attendees: " + s.attendees() + "   Active: " + s.active() + "   Paused: " + s.paused()
                        + "   Not started: " + s.notStarted(),
                "Average progress: " + s.averageProgressPct() + "%   Flagged attempts: " + s.flaggedAttempts(),
                "Certificate types: " + s.countByType());
        return new ReportFile(base + ".pdf", "application/pdf",
                PdfWriter.report(event.eventName() + " - Milestone report", summary, header, rows));
    }
}

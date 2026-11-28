package com.eventqr.participation;

import com.eventqr.integration.CurrentUser;
import com.eventqr.participation.AttendeeTimelineBuilder.TimelineItemDto;
import com.eventqr.participation.MilestoneDashboardService.DashboardDto;
import com.eventqr.participation.ReportExportService.ReportFile;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MilestoneDashboardController {
    private final MilestoneDashboardService dashboard;
    private final AttendeeTimelineBuilder timeline;
    private final ReportExportService reports;

    MilestoneDashboardController(MilestoneDashboardService dashboard, AttendeeTimelineBuilder timeline,
                                 ReportExportService reports) {
        this.dashboard = dashboard;
        this.timeline = timeline;
        this.reports = reports;
    }

    @GetMapping("/events/{eventId}/milestone-dashboard")
    DashboardDto dashboard(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return dashboard.dashboard(eventId, user);
    }

    @GetMapping("/registrations/{registrationId}/timeline")
    List<TimelineItemDto> timeline(@PathVariable Long registrationId, @AuthenticationPrincipal CurrentUser user) {
        return timeline.build(registrationId, user);
    }

    /** format: csv or pdf. */
    @GetMapping("/events/{eventId}/milestone-report")
    ResponseEntity<byte[]> report(@PathVariable Long eventId, @RequestParam(defaultValue = "csv") String format,
                                  @AuthenticationPrincipal CurrentUser user) {
        return file(reports.export(eventId, ReportFormat.parse(format), user));
    }

    static ResponseEntity<byte[]> file(ReportFile f) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, f.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.fileName()).build().toString())
                .body(f.bytes());
    }
}

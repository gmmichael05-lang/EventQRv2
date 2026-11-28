package com.eventqr.evaluation;

import com.eventqr.evaluation.BaselineService.BaselineDto;
import com.eventqr.evaluation.BaselineService.BaselineRequest;
import com.eventqr.evaluation.EvaluationMetricsService.MetricsDto;
import com.eventqr.evaluation.EvaluationMetricsService.TestAccountDto;
import com.eventqr.evaluation.ManualVerificationService.ManualRequest;
import com.eventqr.evaluation.SampleDrawingService.ManualDto;
import com.eventqr.evaluation.SampleDrawingService.SamplesDto;
import com.eventqr.integration.CurrentUser;
import com.eventqr.participation.ReportFormat;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}/evaluation")
class EvaluationController {
    record SampleRequest(Integer size) {
    }

    record TestAccountsRequest(List<Long> registrationIds) {
    }

    private final BaselineService baselines;
    private final SampleDrawingService samples;
    private final ManualVerificationService manuals;
    private final EvaluationMetricsService metrics;

    EvaluationController(BaselineService baselines, SampleDrawingService samples, ManualVerificationService manuals,
                         EvaluationMetricsService metrics) {
        this.baselines = baselines;
        this.samples = samples;
        this.manuals = manuals;
        this.metrics = metrics;
    }

    @GetMapping("/baseline")
    /** 204 when no baseline was recorded yet. */
    ResponseEntity<BaselineDto> baseline(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        BaselineDto b = baselines.get(eventId, user);
        return b == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(b);
    }

    @PutMapping("/baseline")
    BaselineDto saveBaseline(@PathVariable Long eventId, @RequestBody BaselineRequest req, @AuthenticationPrincipal CurrentUser user) {
        return baselines.save(eventId, req, user);
    }

    @GetMapping("/samples")
    SamplesDto samples(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return samples.get(eventId, user);
    }

    @PostMapping("/samples")
    SamplesDto draw(@PathVariable Long eventId, @RequestBody SampleRequest req, @AuthenticationPrincipal CurrentUser user) {
        return samples.draw(eventId, req.size(), user);
    }

    @PutMapping("/samples/{sampleId}/manual")
    ManualDto manual(@PathVariable Long eventId, @PathVariable Long sampleId, @RequestBody ManualRequest req,
                     @AuthenticationPrincipal CurrentUser user) {
        return manuals.save(eventId, sampleId, req, user);
    }

    @GetMapping("/relay-test-accounts")
    List<TestAccountDto> testAccounts(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return metrics.testAccounts(eventId, user);
    }

    @PutMapping("/relay-test-accounts")
    List<TestAccountDto> setTestAccounts(@PathVariable Long eventId, @RequestBody TestAccountsRequest req,
                                         @AuthenticationPrincipal CurrentUser user) {
        return metrics.setTestAccounts(eventId, req.registrationIds(), user);
    }

    @GetMapping("/metrics")
    MetricsDto metrics(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return metrics.compute(eventId, user);
    }

    @GetMapping("/metrics/export")
    ResponseEntity<byte[]> export(@PathVariable Long eventId, @RequestParam(defaultValue = "csv") String format,
                                  @AuthenticationPrincipal CurrentUser user) {
        var f = metrics.export(eventId, ReportFormat.parse(format), user);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, f.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.fileName()).build().toString())
                .body(f.bytes());
    }
}

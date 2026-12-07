package com.eventqr.app.core.network

import kotlinx.serialization.Serializable

// Models of the Milestone Verification Extension, from docs/api/openapi.json.

@Serializable enum class MilestoneType { SUBMISSION, QUIZ, OTHER_ACTIVITY }
@Serializable enum class SetStatus { DRAFT, READY }
@Serializable enum class MilestoneState { COMPLETED, OPEN, UPCOMING, CLOSED, LOCKED }
@Serializable enum class ParticipationState { NOT_STARTED, ACTIVE, PAUSED }
@Serializable enum class CertificateType { EXCELLENCE, COMPLETION, PARTICIPATION, ATTENDANCE }
@Serializable enum class EntryType { PAUSE, PAUSE_CHECKED, RESUME, WRONG_CODE, LOCKED_ATTEMPT, UNAUTHORIZED_RESUME, EXIT_WITHOUT_PAUSE, CODE_CHANGED }
@Serializable enum class LogResult { ACCEPTED, REJECTED, FLAGGED }

// ---- Module 1

@Serializable
data class SettingDto(
    val eventId: Long,
    val milestonesEnabled: Boolean,
    val setStatus: SetStatus,
    val milestoneCount: Int,
    val totalWeight: Int,
    val locked: Boolean,
    val eventStarted: Boolean,
)

@Serializable data class UpdateSettingRequest(val enabled: Boolean)

@Serializable
data class QuestionDto(val questionId: Long, val questionText: String, val choices: List<String>, val correctAnswer: String, val points: Int)

@Serializable
data class MilestoneDto(
    val milestoneId: Long,
    val name: String,
    val description: String? = null,
    val milestoneType: MilestoneType,
    val weightPct: Int,
    val openAt: ApiInstant? = null,
    val closeAt: ApiInstant? = null,
    val graded: Boolean = false,
    val maxScore: Int? = null,
    val excellenceMinScorePct: Int? = null,
    val linkedScanPurposeId: Long? = null,
    val displayOrder: Int = 0,
    val questions: List<QuestionDto> = emptyList(),
)

@Serializable
data class MilestoneSetDto(
    val milestones: List<MilestoneDto>,
    val totalWeight: Int,
    val setStatus: SetStatus,
    val milestonesEnabled: Boolean,
    val readOnly: Boolean,
)

@Serializable data class SavedMilestoneDto(val milestone: MilestoneDto, val totalWeight: Int, val setStatus: SetStatus)

@Serializable data class QuestionRequest(val questionText: String, val choices: List<String>, val correctAnswer: String, val points: Int)

@Serializable
data class MilestoneRequest(
    val name: String,
    val description: String?,
    val milestoneType: MilestoneType,
    val weightPct: Int,
    val openAt: ApiInstant?,
    val closeAt: ApiInstant?,
    val graded: Boolean,
    val linkedScanPurposeId: Long?,
    val questions: List<QuestionRequest>,
)

@Serializable
data class StaffRoleDto(
    val staffAssignmentId: Long,
    val staffUserId: Long,
    val fullName: String,
    val email: String,
    val marshal: Boolean,
    val marshalAssignmentId: Long? = null,
)

@Serializable data class AssignMarshalRequest(val staffAssignmentId: Long)
@Serializable data class MarshalDto(val marshalAssignmentId: Long, val staffAssignmentId: Long, val eventId: Long)
@Serializable data class MarshalEventDto(val eventId: Long, val eventName: String, val venue: String, val startsAt: ApiInstant, val endsAt: ApiInstant)

@Serializable
data class MyMilestoneDto(
    val milestoneId: Long,
    val name: String,
    val description: String? = null,
    val milestoneType: MilestoneType,
    val weightPct: Int,
    val openAt: ApiInstant,
    val closeAt: ApiInstant,
    val state: MilestoneState,
    val graded: Boolean = false,
    val maxScore: Int? = null,
    val score: Int? = null,
    val completedAt: ApiInstant? = null,
    val linkedToScan: Boolean = false,
)

@Serializable
data class MyProgressDto(
    val eventId: Long,
    val eventName: String,
    val milestonesEnabled: Boolean,
    val setStatus: SetStatus,
    val status: ParticipationState,
    val progressPct: Int,
    val completedCount: Int,
    val totalCount: Int,
    val pausedAt: ApiInstant? = null,
    val milestones: List<MyMilestoneDto> = emptyList(),
)

@Serializable
data class AttendeeProgressDto(val registrationId: Long, val attendeeName: String, val attendeeEmail: String, val status: ParticipationState, val progressPct: Int)

// ---- Module 2

@Serializable data class QuestionView(val questionId: Long, val questionText: String, val choices: List<String>, val points: Int)
@Serializable data class MilestoneDetailDto(val milestone: MyMilestoneDto, val questions: List<QuestionView> = emptyList())
@Serializable data class CompletionRequest(val answers: Map<String, String> = emptyMap())

@Serializable
data class CompletionResultDto(
    val completionId: Long,
    val milestoneId: Long,
    val completedAt: ApiInstant,
    val score: Int? = null,
    val maxScore: Int? = null,
    val progressPct: Int,
)

@Serializable
data class DashboardSummary(
    val attendees: Int,
    val active: Int,
    val paused: Int,
    val notStarted: Int,
    val averageProgressPct: Double,
    val flaggedAttempts: Long,
    val avgPauseCheckMs: Long? = null,
    val avgResumeMs: Long? = null,
    val countByType: Map<String, Long> = emptyMap(),
)

@Serializable
data class AttendeeRowDto(
    val registrationId: Long,
    val attendeeName: String,
    val status: ParticipationState,
    val progressPct: Int,
    val proposedType: CertificateType? = null,
    val finalType: CertificateType? = null,
)

@Serializable data class DashboardDto(val eventName: String, val summary: DashboardSummary, val attendees: List<AttendeeRowDto>)
@Serializable data class TimelineItemDto(val at: ApiInstant, val kind: String, val title: String, val detail: String? = null)

// ---- Module 3

@Serializable data class GradedMilestoneDto(val milestoneId: Long, val name: String, val maxScore: Int? = null, val minScorePct: Int? = null)

@Serializable
data class CertificateRuleDto(
    val participationThresholdPct: Int? = null,
    val excellenceRequiresCompletion: Boolean = false,
    val gradedMilestones: List<GradedMilestoneDto> = emptyList(),
    val editable: Boolean = true,
)

@Serializable data class MinScore(val milestoneId: Long, val minScorePct: Int?)

@Serializable
data class CertificateRuleRequest(val participationThresholdPct: Int?, val excellenceRequiresCompletion: Boolean, val minScores: List<MinScore>)

@Serializable
data class ProposalDto(
    val registrationId: Long,
    val attendeeId: Long,
    val attendeeName: String,
    val certificateType: CertificateType,
    val progressPct: Int,
    val gradedScorePct: Int? = null,
    val ruleApplied: String,
    val pausedNotResumed: Boolean = false,
    val sendStatus: String? = null,
)

@Serializable
data class PreviewDto(
    val milestonesEnabled: Boolean,
    val eventEnded: Boolean,
    val eventEndsAt: ApiInstant,
    val finalized: Boolean,
    val counts: Map<String, Long> = emptyMap(),
    val attendees: List<ProposalDto> = emptyList(),
)

@Serializable data class FinalizeResultDto(val counts: Map<String, Long> = emptyMap(), val sent: Int, val failed: Int)

// ---- Module 4

@Serializable data class PauseResultDto(val status: ParticipationState, val pauseId: Long, val pausedAt: ApiInstant, val progressPct: Int, val checkStatus: String, val alreadyPaused: Boolean)
@Serializable data class LookupRequest(val qrValue: String, val durationMs: Long? = null)
@Serializable data class ResumeRequest(val qrValue: String, val code: String, val durationMs: Long)
@Serializable data class PauseInfo(val pauseId: Long, val pausedAt: ApiInstant, val checkStatus: String, val checkedAt: ApiInstant? = null)

@Serializable
data class AttendeePauseStatusDto(
    val registrationId: Long,
    val attendeeName: String,
    val eventName: String,
    val status: ParticipationState,
    val progressPct: Int,
    val pause: PauseInfo? = null,
)

@Serializable data class PauseCheckDto(val pauseId: Long, val checkedAt: ApiInstant)
@Serializable data class ResumeResultDto(val status: ParticipationState, val pausedDurationSec: Long)
@Serializable data class RecentActionDto(val attendeeName: String? = null, val entryType: EntryType, val result: LogResult, val createdAt: ApiInstant)
@Serializable data class SecretCodeStatusDto(val codeSet: Boolean, val lastChangedAt: ApiInstant? = null, val code: String? = null)
@Serializable data class SetCodeRequest(val code: String, val confirm: String)
@Serializable data class SetCodeResponse(val code: String, val changedAt: ApiInstant)

@Serializable
data class LogEntryDto(
    val logId: Long,
    val entryType: EntryType,
    val result: LogResult,
    val registrationId: Long? = null,
    val attendeeName: String? = null,
    val marshalUserId: Long? = null,
    val marshalName: String? = null,
    val actorName: String? = null,
    val detail: String? = null,
    val actionDurationMs: Long? = null,
    val createdAt: ApiInstant,
)

@Serializable
data class AttendeeTotalDto(val registrationId: Long, val attendeeName: String, val totalPausedSec: Long, val pauses: Int, val flaggedAttempts: Long, val notResumed: Boolean)

@Serializable data class Person(val id: Long, val name: String? = null)

@Serializable
data class PauseHistoryDto(
    val entries: List<LogEntryDto>,
    val total: Int,
    val page: Int,
    val size: Int,
    val totals: List<AttendeeTotalDto>,
    val marshals: List<Person>,
    val attendees: List<Person>,
)

// ---- Module 5

@Serializable data class BaselineRequest(val verificationMethod: String, val certificateBasis: String, val timeSpentMin: Int?, val notes: String?)
@Serializable data class BaselineDto(val verificationMethod: String, val certificateBasis: String, val timeSpentMin: Int? = null, val notes: String? = null, val recordedAt: ApiInstant? = null)
@Serializable data class SampleRequest(val size: Int?)
@Serializable data class MilestoneLine(val name: String, val weightPct: Int)
@Serializable data class ManualDto(val manualProgressPct: Int, val expectedCertificateType: CertificateType)
@Serializable data class SampleDto(val sampleId: Long, val registrationId: Long, val attendeeName: String, val manual: ManualDto? = null)

@Serializable
data class SamplesDto(val eventEnded: Boolean, val attendedCount: Int, val milestones: List<MilestoneLine>, val entered: Int, val samples: List<SampleDto>)

@Serializable data class ManualRequest(val manualProgressPct: Int?, val expectedCertificateType: CertificateType?)
@Serializable data class TestAccountDto(val registrationId: Long, val attendeeName: String)
@Serializable data class TestAccountsRequest(val registrationIds: List<Long>)
@Serializable data class Ratio(val numerator: Int, val denominator: Int, val percent: Double? = null, val targetPct: Double, val met: Boolean? = null)

@Serializable
data class MetricsDto(
    val progressAccuracy: Ratio,
    val certificateAgreement: Ratio,
    val relayPrevention: Ratio,
    val avgPauseCheckMs: Long? = null,
    val avgResumeMs: Long? = null,
    val sampled: Int,
    val entered: Int,
    val baseline: BaselineDto? = null,
    val generatedAt: ApiInstant,
)

@Serializable data class ItemDto(val itemId: Long, val construct: String, val itemText: String)

@Serializable
data class QuestionnaireDto(val eventName: String, val status: String, val alreadyAnswered: Boolean, val userGroup: String? = null, val items: List<ItemDto> = emptyList())

@Serializable data class ResponseRequest(val consent: Boolean, val ratings: Map<String, Int>)

@Serializable
data class GroupMeans(
    val responses: Int,
    val usefulness: Double? = null,
    val easeOfUse: Double? = null,
    val mean: Double? = null,
    val usefulnessMet: Boolean? = null,
    val easeOfUseMet: Boolean? = null,
    val met: Boolean? = null,
)

@Serializable data class ResultsDto(val status: String, val responses: Int, val overall: GroupMeans, val groups: Map<String, GroupMeans> = emptyMap())

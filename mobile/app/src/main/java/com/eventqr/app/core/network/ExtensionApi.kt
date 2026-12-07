package com.eventqr.app.core.network

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/** The extension endpoints (docs/api/README.md maps them to screens). */
interface ExtensionApi {
    // Module 1
    @GET("events/{id}/milestone-settings") suspend fun milestoneSettings(@Path("id") eventId: Long): SettingDto
    @PUT("events/{id}/milestone-settings") suspend fun setMilestones(@Path("id") eventId: Long, @Body body: UpdateSettingRequest): SettingDto
    @GET("events/{id}/milestones") suspend fun milestones(@Path("id") eventId: Long): MilestoneSetDto
    @POST("events/{id}/milestones") suspend fun createMilestone(@Path("id") eventId: Long, @Body body: MilestoneRequest): SavedMilestoneDto
    @PUT("events/{id}/milestones/{mid}") suspend fun updateMilestone(@Path("id") eventId: Long, @Path("mid") milestoneId: Long, @Body body: MilestoneRequest): SavedMilestoneDto
    @DELETE("events/{id}/milestones/{mid}") suspend fun deleteMilestone(@Path("id") eventId: Long, @Path("mid") milestoneId: Long): Response<Unit>
    @GET("events/{id}/marshals") suspend fun marshals(@Path("id") eventId: Long): List<StaffRoleDto>
    @POST("events/{id}/marshals") suspend fun assignMarshal(@Path("id") eventId: Long, @Body body: AssignMarshalRequest): MarshalDto
    @DELETE("events/{id}/marshals/{mid}") suspend fun removeMarshal(@Path("id") eventId: Long, @Path("mid") marshalAssignmentId: Long): Response<Unit>
    @GET("marshal/events") suspend fun marshalEvents(): List<MarshalEventDto>
    @GET("events/{id}/my-progress") suspend fun myProgress(@Path("id") eventId: Long): MyProgressDto
    @GET("events/{id}/progress") suspend fun progress(@Path("id") eventId: Long, @Query("status") status: String?, @Query("q") q: String?, @Query("sort") sort: String?): List<AttendeeProgressDto>

    // Module 2
    @GET("milestones/{id}") suspend fun milestone(@Path("id") milestoneId: Long): MilestoneDetailDto
    @POST("milestones/{id}/completions") suspend fun complete(@Path("id") milestoneId: Long, @Body body: CompletionRequest): CompletionResultDto
    @Multipart @POST("milestones/{id}/completions") suspend fun submit(@Path("id") milestoneId: Long, @Part file: MultipartBody.Part): CompletionResultDto
    @GET("events/{id}/milestone-dashboard") suspend fun dashboard(@Path("id") eventId: Long): DashboardDto
    @GET("registrations/{id}/timeline") suspend fun timeline(@Path("id") registrationId: Long): List<TimelineItemDto>
    @Streaming @GET("events/{id}/milestone-report") suspend fun report(@Path("id") eventId: Long, @Query("format") format: String): ResponseBody

    // Module 3
    @GET("events/{id}/certificate-rules") suspend fun certificateRules(@Path("id") eventId: Long): CertificateRuleDto
    @PUT("events/{id}/certificate-rules") suspend fun saveCertificateRules(@Path("id") eventId: Long, @Body body: CertificateRuleRequest): CertificateRuleDto
    @GET("events/{id}/certificate-decisions/preview") suspend fun certificatePreview(@Path("id") eventId: Long): PreviewDto
    @POST("events/{id}/certificate-decisions/finalize") suspend fun finalizeCertificates(@Path("id") eventId: Long): FinalizeResultDto
    @POST("events/{id}/certificate-decisions/retry") suspend fun retryCertificates(@Path("id") eventId: Long): FinalizeResultDto

    // Module 4
    @POST("events/{id}/pause") suspend fun pause(@Path("id") eventId: Long): PauseResultDto
    @POST("marshal/events/{id}/lookup") suspend fun lookup(@Path("id") eventId: Long, @Body body: LookupRequest): AttendeePauseStatusDto
    @POST("marshal/events/{id}/pause-checks") suspend fun checkPause(@Path("id") eventId: Long, @Body body: LookupRequest): PauseCheckDto
    @POST("marshal/events/{id}/resumes") suspend fun resume(@Path("id") eventId: Long, @Body body: ResumeRequest): ResumeResultDto
    @POST("marshal/events/{id}/exit-without-pause") suspend fun exitWithoutPause(@Path("id") eventId: Long, @Body body: LookupRequest): Response<Unit>
    @GET("marshal/events/{id}/recent") suspend fun recentActions(@Path("id") eventId: Long): List<RecentActionDto>
    @GET("events/{id}/secret-code/current") suspend fun currentSecretCode(@Path("id") eventId: Long): SecretCodeStatusDto
    @GET("events/{id}/secret-code/status") suspend fun secretCodeStatus(@Path("id") eventId: Long): SecretCodeStatusDto
    @PUT("events/{id}/secret-code") suspend fun setSecretCode(@Path("id") eventId: Long, @Body body: SetCodeRequest): SetCodeResponse
    @POST("events/{id}/secret-code/generate") suspend fun generateSecretCode(@Path("id") eventId: Long): SetCodeResponse
    @GET("events/{id}/pause-history") suspend fun pauseHistory(
        @Path("id") eventId: Long,
        @Query("type") type: String?,
        @Query("result") result: String?,
        @Query("marshalUserId") marshalUserId: Long?,
        @Query("registrationId") registrationId: Long?,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 100,
    ): PauseHistoryDto

    // Module 5
    @GET("events/{id}/evaluation/baseline") suspend fun baseline(@Path("id") eventId: Long): Response<BaselineDto>
    @PUT("events/{id}/evaluation/baseline") suspend fun saveBaseline(@Path("id") eventId: Long, @Body body: BaselineRequest): BaselineDto
    @GET("events/{id}/evaluation/samples") suspend fun samples(@Path("id") eventId: Long): SamplesDto
    @POST("events/{id}/evaluation/samples") suspend fun drawSample(@Path("id") eventId: Long, @Body body: SampleRequest): SamplesDto
    @PUT("events/{id}/evaluation/samples/{sid}/manual") suspend fun saveManual(@Path("id") eventId: Long, @Path("sid") sampleId: Long, @Body body: ManualRequest): ManualDto
    @GET("events/{id}/evaluation/relay-test-accounts") suspend fun testAccounts(@Path("id") eventId: Long): List<TestAccountDto>
    @PUT("events/{id}/evaluation/relay-test-accounts") suspend fun setTestAccounts(@Path("id") eventId: Long, @Body body: TestAccountsRequest): List<TestAccountDto>
    @GET("events/{id}/evaluation/metrics") suspend fun metrics(@Path("id") eventId: Long): MetricsDto
    @Streaming @GET("events/{id}/evaluation/metrics/export") suspend fun metricsExport(@Path("id") eventId: Long, @Query("format") format: String): ResponseBody
    @GET("events/{id}/questionnaire") suspend fun questionnaire(@Path("id") eventId: Long): QuestionnaireDto
    @POST("events/{id}/questionnaire/open") suspend fun openQuestionnaire(@Path("id") eventId: Long): QuestionnaireDto
    @POST("events/{id}/questionnaire/responses") suspend fun respond(@Path("id") eventId: Long, @Body body: ResponseRequest): Response<Unit>
    @GET("events/{id}/questionnaire/results") suspend fun questionnaireResults(@Path("id") eventId: Long): ResultsDto
}

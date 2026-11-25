package com.eventqr.app.core.network

import java.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json

val eventQrJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

object InstantSerializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): Instant = Instant.parse(decoder.decodeString())
}

typealias ApiInstant = @Serializable(with = InstantSerializer::class) Instant

@Serializable
data class ErrorDto(
    val code: String = "ERROR",
    val message: String = "Something went wrong.",
    val nextStep: String = "Try again.",
    val fieldErrors: Map<String, String> = emptyMap(),
)

@Serializable
enum class Role { ORGANIZER, STAFF, ATTENDEE }

@Serializable
data class UserDto(val userId: Long, val email: String, val fullName: String, val role: Role)

@Serializable
data class SessionDto(val token: String, val user: UserDto)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RegisterRequest(val email: String, val password: String, val fullName: String)

@Serializable
enum class Phase { UPCOMING, RUNNING, ENDED }

@Serializable
data class EventDto(
    val eventId: Long,
    val eventName: String,
    val description: String? = null,
    val venue: String,
    val organizerId: Long,
    val startsAt: ApiInstant,
    val endsAt: ApiInstant,
    val phase: Phase,
    val registrationId: Long? = null,
)

@Serializable
data class EventRequest(
    val eventName: String,
    val description: String?,
    val venue: String,
    val startsAt: ApiInstant,
    val endsAt: ApiInstant,
)

@Serializable
data class RegistrationDto(val registrationId: Long, val currentEventStatus: String, val event: EventDto)

@Serializable
data class QrDto(
    val registrationId: Long,
    val eventId: Long,
    val eventName: String,
    val attendeeName: String,
    val email: String,
    val credentialId: String,
    val qrValue: String,
)

@Serializable
data class AttendeeDto(val registrationId: Long, val attendeeId: Long, val attendeeName: String, val attendeeEmail: String)

@Serializable
data class StaffDto(val assignmentId: Long, val staffUserId: Long, val fullName: String, val email: String)

@Serializable
data class AddStaffRequest(val email: String)

@Serializable
enum class PurposeType { ENTRY, ATTENDANCE, VISIT }

@Serializable
data class ScanPurposeDto(val scanPurposeId: Long, val name: String, val purposeType: PurposeType)

@Serializable
data class AddPurposeRequest(val name: String)

@Serializable
data class ScanRequest(val qrValue: String, val scanPurposeId: Long)

@Serializable
data class ScanDto(val registrationId: Long, val attendeeName: String, val purposeName: String, val scannedAt: ApiInstant)

@Serializable
data class CertificateDto(
    val certificateNo: String,
    val certificateType: String,
    val eventName: String,
    val venue: String,
    val eventDate: ApiInstant,
    val attendeeName: String,
    val issuedAt: ApiInstant,
)

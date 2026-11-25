package com.eventqr.app.core.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val date = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)
private val time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

fun dateText(at: Instant, zone: ZoneId = ZoneId.systemDefault()): String = date.format(at.atZone(zone))

fun timeText(at: Instant, zone: ZoneId = ZoneId.systemDefault()): String = time.format(at.atZone(zone))

fun dateTimeText(at: Instant, zone: ZoneId = ZoneId.systemDefault()): String = "${dateText(at, zone)} at ${timeText(at, zone)}"

fun eventTime(start: Instant, end: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val sameDay = start.atZone(zone).toLocalDate() == end.atZone(zone).toLocalDate()
    return if (sameDay) "${dateText(start, zone)}, ${timeText(start, zone)} to ${timeText(end, zone)}"
    else "${dateTimeText(start, zone)} to ${dateTimeText(end, zone)}"
}

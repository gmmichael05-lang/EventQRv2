package com.eventqr.app.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Picks a date, then a time, in the device's time zone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeField(label: String, value: Instant?, onChange: (Instant) -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    val zone = ZoneId.systemDefault()
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var pickedDay by rememberSaveable { mutableStateOf<Long?>(null) }

    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value?.let { dateTimeText(it) }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            trailingIcon = { Icon(Icons.Outlined.Schedule, null) },
            shape = RoundedCornerShape(12.dp),
        )
        Box(
            Modifier.matchParentSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "Choose $label",
                role = Role.Button,
            ) { pickDate = true }.semantics {
                // The overlay hides the field from screen readers, so it speaks for the field.
                contentDescription = listOfNotNull(label, value?.let { dateTimeText(it) } ?: "not set", error).joinToString(", ")
            },
        )
    }

    if (pickDate) {
        // The date picker works in UTC days.
        val initial = (value ?: Instant.now()).atZone(zone).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickedDay = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }
                        pickDate = false
                    },
                    enabled = state.selectedDateMillis != null,
                ) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }

    pickedDay?.let { day ->
        val start = value?.atZone(zone)?.toLocalTime()
        val state = rememberTimePickerState(start?.hour ?: 9, start?.minute ?: 0, is24Hour = false)
        AlertDialog(
            onDismissRequest = { pickedDay = null },
            confirmButton = {
                TextButton(onClick = {
                    onChange(LocalDate.ofEpochDay(day).atTime(state.hour, state.minute).atZone(zone).toInstant())
                    pickedDay = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickedDay = null }) { Text("Cancel") } },
            title = { Text(label) },
            text = { TimePicker(state) },
        )
    }
}

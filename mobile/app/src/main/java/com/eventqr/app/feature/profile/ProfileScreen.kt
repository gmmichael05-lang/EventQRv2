package com.eventqr.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eventqr.app.core.network.Role
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.InitialsAvatar
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone

@Composable
fun ProfileScreen(user: UserDto, onSignOut: () -> Unit, onBack: () -> Unit) = AppScaffold("Profile", onBack) { padding ->
    Page(padding) {
        AppCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(user.fullName)
                Column(Modifier.weight(1f)) {
                    Text(user.fullName, fontWeight = FontWeight.SemiBold)
                    Text(user.email, color = Eq.Muted)
                }
                StatusChip(
                    when (user.role) {
                        Role.ORGANIZER -> "Organizer"
                        Role.STAFF -> "Staff"
                        Role.ATTENDEE -> "Attendee"
                    },
                    Tone.VIOLET,
                )
            }
        }
        SecondaryButton("Sign out", onSignOut, danger = true)
    }
}

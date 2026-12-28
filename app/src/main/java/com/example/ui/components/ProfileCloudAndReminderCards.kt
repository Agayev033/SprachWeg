package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.core.StudyReminderManager
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun DailyReminderCard() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(StudyReminderManager.isEnabled(context)) }
    var selectedHour by remember { mutableIntStateOf(StudyReminderManager.hour(context)) }
    var selectedMinute by remember { mutableIntStateOf(StudyReminderManager.minute(context)) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val presets = remember {
        listOf(
            Triple(8, 0, "08:00"),
            Triple(12, 30, "12:30"),
            Triple(18, 0, "18:00"),
            Triple(20, 0, "20:00"),
        )
    }

    fun applySchedule(hour: Int, minute: Int) {
        selectedHour = hour
        selectedMinute = minute
        StudyReminderManager.scheduleDaily(context, hour, minute)
        enabled = true
        statusNote = String.format("Scheduled daily at %02d:%02d", hour, minute)
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            applySchedule(selectedHour, selectedMinute)
        } else {
            enabled = false
            statusNote = com.example.core.Translations.now("Notification permission denied.")
        }
    }

    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(com.example.core.tr("Daily Study Reminder"), style = MaterialTheme.typography.titleMedium)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { turnOn ->
                        if (turnOn) {
                            val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            if (needsPerm) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                applySchedule(selectedHour, selectedMinute)
                            }
                        } else {
                            StudyReminderManager.cancel(context)
                            enabled = false
                            statusNote = com.example.core.Translations.now("Daily reminders turned off.")
                        }
                    },
                    modifier = Modifier.testTag("profile_reminder_switch"),
                )
            }
            Text(
                com.example.core.tr("Get a gentle daily nudge when flashcards are due."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { (h, m, label) ->
                    FilterChip(
                        selected = selectedHour == h && selectedMinute == m,
                        onClick = {
                            if (enabled) {
                                applySchedule(h, m)
                            } else {
                                selectedHour = h
                                selectedMinute = m
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }
            statusNote?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun CloudSyncCard(
    isBusy: Boolean,
    statusMessage: String?,
    onSetStatus: (String?) -> Unit,
    onSyncProfile: (displayName: String) -> Unit,
    onUploadBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.Filled.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(com.example.core.tr("Cloud Sync & Backup (Optional)"), style = MaterialTheme.typography.titleMedium)
            }

            if (currentUser == null) {
                Text(
                    com.example.core.tr("SprachWeg works 100% offline. Sign in with Google only if you want to back up progress and sync across devices."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        onSetStatus("Opening Google Sign-In...")
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                                onSetStatus("Signed in! Ready to sync or back up.")
                            },
                            onAuthError = { msg -> onSetStatus("Sign-in error: $msg") },
                            onAuthCancelled = { onSetStatus("Sign-in cancelled.") },
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cloud_google_signin_btn"),
                ) {
                    Text(com.example.core.tr("Sign in with Google"))
                }
            } else {
                val user = currentUser!!
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = user.displayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = user.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (isBusy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(com.example.core.tr("Communicating with cloud..."), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSyncProfile(user.displayName.orEmpty()) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cloud_sync_profile_btn"),
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(com.example.core.tr("Sync"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onUploadBackup,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cloud_backup_btn"),
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(com.example.core.tr("Back up"), maxLines = 1)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cloud_restore_btn"),
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(com.example.core.tr("Restore"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onComplete = {
                                    currentUser = null
                                    onSetStatus("Signed out. Local data stays safe on this device.")
                                },
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cloud_signout_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(com.example.core.tr("Sign out"), maxLines = 1)
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

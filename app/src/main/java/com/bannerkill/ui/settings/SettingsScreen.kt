package com.bannerkill.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.res.painterResource
import com.bannerkill.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigateToAccessibilitySettings: () -> Unit,
    onNavigateToKeywords: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToReview: () -> Unit,
    onNavigateToAllowlist: () -> Unit,
    onNavigateToDebugLog: () -> Unit
) {
    val serviceEnabled by viewModel.serviceEnabled.collectAsState()
    val confidenceThreshold by viewModel.confidenceThreshold.collectAsState()
    val loggingEnabled by viewModel.loggingEnabled.collectAsState()
    val cookieBannerEnabled by viewModel.cookieBannerEnabled.collectAsState()
    val youtubeHandlerEnabled by viewModel.youtubeHandlerEnabled.collectAsState()
    val remoteKeywordUrl by viewModel.remoteKeywordUrl.collectAsState()
    val lastSyncedTimestamp by viewModel.lastSyncedTimestamp.collectAsState()
    val debugModeEnabled by viewModel.debugModeEnabled.collectAsState()

    var retentionDaysText by remember { mutableStateOf(viewModel.logRetentionDays.value.toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // ── Service ──────────────────────────────────────────────────────
            SectionHeader("Service")
            ListItem(
                headlineContent = { Text("BannerKill Active") },
                trailingContent = {
                    Switch(
                        checked = serviceEnabled,
                        onCheckedChange = { viewModel.updateServiceEnabled(it) }
                    )
                }
            )
            TextButton(
                onClick = onNavigateToAccessibilitySettings,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Open Accessibility Settings →")
            }

            HorizontalDivider()

            // ── Detection ────────────────────────────────────────────────────
            SectionHeader("Detection")
            Text(
                text = "Confidence Threshold: ${(confidenceThreshold * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Slider(
                value = confidenceThreshold,
                onValueChange = { viewModel.updateConfidenceThreshold(it) },
                valueRange = 0.50f..0.95f,
                steps = 9,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            HorizontalDivider()

            // ── Logging ──────────────────────────────────────────────────────
            SectionHeader("Logging")
            ListItem(
                headlineContent = { Text("Enable Logging") },
                trailingContent = {
                    Switch(
                        checked = loggingEnabled,
                        onCheckedChange = { viewModel.updateLoggingEnabled(it) }
                    )
                }
            )
            if (loggingEnabled) {
                OutlinedTextField(
                    value = retentionDaysText,
                    onValueChange = { newText ->
                        retentionDaysText = newText
                        val parsed = newText.toIntOrNull()
                        if (parsed != null) {
                            viewModel.updateLogRetentionDays(parsed.coerceIn(1, 90))
                        }
                    },
                    label = { Text("Log Retention Days (1–90)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            HorizontalDivider()

            // ── Browser Handlers ─────────────────────────────────────────────
            SectionHeader("Browser Handlers")
            ListItem(
                headlineContent = { Text("Dismiss Cookie/GDPR Banners") },
                trailingContent = {
                    Switch(
                        checked = cookieBannerEnabled,
                        onCheckedChange = { viewModel.updateCookieBannerEnabled(it) }
                    )
                }
            )
            ListItem(
                headlineContent = { Text("YouTube Handler") },
                trailingContent = {
                    Switch(
                        checked = youtubeHandlerEnabled,
                        onCheckedChange = { viewModel.updateYoutubeHandlerEnabled(it) }
                    )
                }
            )

            HorizontalDivider()

            // ── Remote Keyword List ──────────────────────────────────────────
            SectionHeader("Remote Keyword List")
            OutlinedTextField(
                value = remoteKeywordUrl,
                onValueChange = { viewModel.updateRemoteKeywordUrl(it) },
                label = { Text("GitHub Raw JSON URL") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Button(onClick = { viewModel.triggerSyncNow() }) {
                    Text("Sync Now")
                }
                Spacer(modifier = Modifier.width(16.dp))
                val syncLabel = if (lastSyncedTimestamp == 0L) {
                    "Never"
                } else {
                    SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())
                        .format(Date(lastSyncedTimestamp))
                }
                Text(
                    text = "Last synced: $syncLabel",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider()

            // ── Keywords ─────────────────────────────────────────────────────
            SectionHeader("Keywords")
            ListItem(
                headlineContent = { Text("Manage Keywords") },
                supportingContent = { Text("Add, remove, and organize detection keywords") },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { onNavigateToKeywords() }
            )

            HorizontalDivider()

            // ── Activity ─────────────────────────────────────────────────────
            SectionHeader("Activity")
            ListItem(
                headlineContent = { Text("Domain Allowlist") },
                supportingContent = { Text("Domains where BannerKill will take no action") },
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_allowlist),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { onNavigateToAllowlist() }
            )
            ListItem(
                headlineContent = { Text("Dismissal Log") },
                supportingContent = { Text("View and export auto-dismissed banner events") },
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_log),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { onNavigateToLogs() }
            )
            ListItem(
                headlineContent = { Text("Manual Review") },
                supportingContent = { Text("Review uncertain detections and correct false positives") },
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_manual_review),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { onNavigateToReview() }
            )

            HorizontalDivider()

            // ── Developer ────────────────────────────────────────────────────
            SectionHeader("Developer")
            ListItem(
                headlineContent = { Text("Debug Mode") },
                trailingContent = {
                    Switch(
                        checked = debugModeEnabled,
                        onCheckedChange = { viewModel.updateDebugModeEnabled(it) }
                    )
                }
            )
            if (debugModeEnabled) {
                ListItem(
                    headlineContent = { Text("Debug Log") },
                    supportingContent = { Text("Live detection events from the scanner thread") },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.clickable { onNavigateToDebugLog() }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.voiceshield.mobile.ui

import android.app.role.RoleManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voiceshield.mobile.BuildConfig
import com.voiceshield.mobile.data.*
import com.voiceshield.mobile.ui.theme.*
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class AppSection(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    CALLS("Calls", Icons.Default.Call),
    SETTINGS("Settings", Icons.Default.Settings),
}

@Composable
fun VoiceShieldApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    var themeModeName by rememberSaveable { mutableStateOf(loadThemeMode(context).name) }
    val themeMode = remember(themeModeName) {
        runCatching { VoiceShieldThemeMode.valueOf(themeModeName) }.getOrDefault(VoiceShieldThemeMode.SYSTEM)
    }
    VoiceShieldTheme(mode = themeMode) {
        VoiceShieldContent(
            viewModel = viewModel,
            themeMode = themeMode,
            onThemeModeChange = { selected ->
                themeModeName = selected.name
                saveThemeMode(context, selected)
            },
        )
    }
}

@Composable
private fun VoiceShieldContent(
    viewModel: MainViewModel,
    themeMode: VoiceShieldThemeMode,
    onThemeModeChange: (VoiceShieldThemeMode) -> Unit,
) {
    val calls by viewModel.calls.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val screeningEvent by viewModel.lastScreeningEvent.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val people = remember(calls) { CallHistoryOrganizer.group(calls) }
    var sectionName by rememberSaveable { mutableStateOf(AppSection.HOME.name) }
    var historyKey by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    val section = AppSection.valueOf(sectionName)
    val selectedHistory = people.firstOrNull { it.key == historyKey }
    val selectedCall = calls.firstOrNull { it.id == detailId }
    val snackbar = remember { SnackbarHostState() }
    val importing = importState == ImportState.Working
    val busy = calls.any { it.analysisStatus == AnalysisStatus.PROCESSING }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importAudio(it, CaptureMethod.DOCUMENT_PICKER) }
    }
    val onImport: () -> Unit = { if (!importing) importLauncher.launch(arrayOf("audio/*")) }
    val goBack: () -> Unit = {
        if (selectedCall != null) {
            viewModel.stopPlayback()
            detailId = null
        } else historyKey = null
    }
    BackHandler(enabled = selectedCall != null || selectedHistory != null, onBack = goBack)
    LaunchedEffect(importState) {
        when (val state = importState) {
            is ImportState.Complete -> {
                historyKey = null
                detailId = state.call.id
                viewModel.consumeImportResult()
                // Start the complete on-device pipeline as soon as a recording
                // arrives from Share or the document picker. The report opens
                // immediately and its bottom action shows the progress.
                viewModel.analyzeCallOnDevice(state.call)
                snackbar.showSnackbar("Recording added. Analyzing on your phone…")
            }
            is ImportState.Failed -> {
                viewModel.consumeImportResult()
                snackbar.showSnackbar(state.message)
            }
            else -> Unit
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            when {
                                selectedCall != null -> "Call report"
                                selectedHistory != null -> "Call history"
                                section == AppSection.CALLS -> "Call history"
                                section == AppSection.SETTINGS -> "Settings"
                                else -> "VoiceShield"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            if (selectedCall != null || selectedHistory != null) "VOICESHIELD" else "PRIVATE CALL ANALYSIS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    if (selectedCall != null || selectedHistory != null) {
                        IconButton(onClick = goBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    } else Box(Modifier.padding(start = 16.dp, end = 10.dp)) { ShieldMark(36) }
                },
                actions = {
                    Icon(Icons.Default.Lock, null, Modifier.padding(end = 20.dp).size(18.dp), tint = MaterialTheme.colorScheme.primary)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            when {
                selectedCall != null -> {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Column(Modifier.navigationBarsPadding()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            PrimaryAction(
                                label = when {
                                    busy -> "Analysis in progress…"
                                    selectedCall.analysisStatus == AnalysisStatus.COMPLETE -> "Analyze again"
                                    selectedCall.analysisStatus == AnalysisStatus.FAILED -> "Try analysis again"
                                    else -> "Analyze recording"
                                },
                                icon = Icons.Default.AutoAwesome,
                                enabled = !busy,
                                loading = busy,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                onClick = { viewModel.analyzeCallOnDevice(selectedCall) },
                            )
                        }
                    }
                }
                selectedHistory == null -> {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                            AppSection.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = section == item,
                                    onClick = { sectionName = item.name },
                                    icon = { Icon(item.icon, null, Modifier.size(23.dp)) },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                when {
                    selectedCall != null -> CallDetailScreen(
                        selectedCall, playback,
                        onTogglePlayback = { viewModel.togglePlayback(selectedCall) },
                        onRename = { viewModel.updatePersonName(selectedCall.id, it) },
                    )
                    selectedHistory != null -> PersonHistoryScreen(selectedHistory) { detailId = it.id }
                    section == AppSection.HOME -> HomeScreen(
                        calls, importing, onImport,
                        onOpenCall = { historyKey = null; detailId = it.id },
                        onSeeAll = { sectionName = AppSection.CALLS.name },
                    )
                    section == AppSection.CALLS -> CallsScreen(
                        calls, importing, onImport,
                        onOpenPerson = { historyKey = it.key },
                        onOpenCall = { historyKey = null; detailId = it.id },
                    )
                    else -> SettingsScreen(screeningEvent, themeMode, onThemeModeChange)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    calls: List<CallRecord>, importing: Boolean, onImport: () -> Unit,
    onOpenCall: (CallRecord) -> Unit, onSeeAll: () -> Unit,
) {
    val recent = remember(calls) { calls.sortedByDescending { it.capturedAtEpochMs }.take(3) }
    val reviewed = calls.count { it.analysisStatus == AnalysisStatus.COMPLETE }
    val flagged = calls.count { it.analysisStatus == AnalysisStatus.COMPLETE && it.riskLevel in listOf(RiskLevel.MEDIUM, RiskLevel.HIGH) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val heroStart = if (dark) Color(0xFF183B43) else Color(0xFFDDF7F0)
    val heroEnd = if (dark) NavyLight else Color(0xFFEAF1FF)
    val heroText = if (dark) Color.White else Ink
    val heroLabel = if (dark) TealLight else Teal
    val heroBody = if (dark) Color(0xFFB9CED8) else Muted
    val heroButton = if (dark) TealLight else Teal
    val heroButtonText = if (dark) Color(0xFF092A27) else Color.White
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = heroEnd) {
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(heroStart, heroEnd))).padding(24.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ON YOUR DEVICE", color = heroLabel, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(12.dp))
                            Text("Understand\nevery call.", color = heroText, style = MaterialTheme.typography.headlineLarge)
                        }
                        if (LocalDensity.current.fontScale < 1.4f) {
                            Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawCircle(heroLabel.copy(alpha = 0.16f), style = Stroke(1.dp.toPx()))
                                    drawCircle(heroLabel.copy(alpha = 0.1f), radius = size.minDimension * 0.38f)
                                }
                                Icon(Icons.Default.Security, null, Modifier.size(38.dp), tint = heroLabel)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Add a recording. Get a clearer picture of the conversation.", color = heroBody, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = onImport, enabled = !importing,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = heroButton, contentColor = heroButtonText),
                    ) {
                        if (importing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Add, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (importing) "Adding recording…" else "Add a recording")
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Saved calls", calls.size.toString(), Modifier.weight(1f))
                StatTile("Analyzed", reviewed.toString(), Modifier.weight(1f))
                StatTile("Flagged", flagged.toString(), Modifier.weight(1f), if (flagged > 0) riskColor(RiskLevel.MEDIUM) else MaterialTheme.colorScheme.primary)
            }
        }
        item { SectionHeading("Recent calls", "Your latest recordings", action = "View all", onAction = onSeeAll) }
        if (recent.isEmpty()) {
            item { EmptyState("Your first call starts here", "Choose a saved audio recording. Your transcript and report will appear here.", Icons.Default.Call) }
        } else items(recent, key = { it.id }) { call -> RecordingCard(call) { onOpenCall(call) } }
        item { PrivacyNotice() }
    }
}

@Composable
private fun CallsScreen(
    calls: List<CallRecord>, importing: Boolean, onImport: () -> Unit,
    onOpenPerson: (PersonCallHistory) -> Unit, onOpenCall: (CallRecord) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var showPeople by rememberSaveable { mutableStateOf(true) }
    val filtered = remember(calls, query, filter) {
        calls.filter { call ->
            val searchMatch = query.isBlank() || listOf(call.personName, call.displayName, call.originalName)
                .any { it.contains(query.trim(), ignoreCase = true) }
            val riskMatch = when (filter) {
                "Flagged" -> call.analysisStatus == AnalysisStatus.COMPLETE && call.riskLevel in listOf(RiskLevel.MEDIUM, RiskLevel.HIGH)
                "Low risk" -> call.analysisStatus == AnalysisStatus.COMPLETE && call.riskLevel == RiskLevel.LOW
                "Unanalyzed" -> call.analysisStatus != AnalysisStatus.COMPLETE
                else -> true
            }
            searchMatch && riskMatch
        }.sortedByDescending { it.capturedAtEpochMs }
    }
    val filteredPeople = remember(filtered) { CallHistoryOrganizer.group(filtered) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            SectionHeading("Every conversation,\nin one place.", "${calls.size} saved ${if (calls.size == 1) "recording" else "recordings"}")
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search people or recordings") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear search") }
                },
                shape = RoundedCornerShape(16.dp),
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Flagged", "Low risk", "Unanalyzed").forEach { label ->
                    FilterChip(selected = label == filter, onClick = { filter = label }, label = { Text(label) })
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showPeople = true }, colors = tabButtonColors(showPeople)) { Text("People") }
                    TextButton(onClick = { showPeople = false }, colors = tabButtonColors(!showPeople)) { Text("Recordings") }
                }
                IconButton(onClick = onImport, enabled = !importing) {
                    if (importing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Add, "Add recording", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyState(if (calls.isEmpty()) "Build your call history" else "No matching recordings", if (calls.isEmpty()) "Add a saved recording to get started." else "Try another search or choose a different filter.", Icons.Default.Search) }
            if (calls.isEmpty()) item { PrimaryAction("Add a recording", Icons.Default.Add, !importing, importing, onClick = onImport) }
        } else if (showPeople) {
            items(filteredPeople, key = { it.key }) { history -> PersonCard(history) { onOpenPerson(history) } }
        } else {
            items(filtered, key = { it.id }) { call -> RecordingCard(call) { onOpenCall(call) } }
        }
    }
}

@Composable
private fun PersonHistoryScreen(history: PersonCallHistory, onOpenCall: (CallRecord) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            VoiceCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    PersonAvatar(history.personName, 60)
                    Column(Modifier.weight(1f)) {
                        Text(history.personName, style = MaterialTheme.typography.headlineSmall)
                        Text("${history.calls.size} recordings · ${formatDuration(history.totalDurationMs)} total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(18.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Highest saved risk", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp))
                    RiskBadge(history.highestRiskLevel)
                }
            }
        }
        item { SectionHeading("Recordings", "Newest first") }
        items(history.calls, key = { it.id }) { call -> RecordingCard(call, showPerson = false) { onOpenCall(call) } }
    }
}

@Composable
private fun CallDetailScreen(call: CallRecord, playback: PlaybackState, onTogglePlayback: () -> Unit, onRename: (String) -> Unit) {
    var tab by rememberSaveable(call.id) { mutableIntStateOf(0) }
    var rename by rememberSaveable(call.id) { mutableStateOf(false) }
    var name by rememberSaveable(call.id) { mutableStateOf(call.personName) }
    var showFileDetails by rememberSaveable(call.id) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val loadingAudio = playback.callId == call.id && playback.isLoading
    val playing = playback.callId == call.id && playback.isPlaying
    if (rename) {
        AlertDialog(
            onDismissRequest = { rename = false },
            title = { Text("Edit person name") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, singleLine = true, label = { Text("Name or phone number") })
                    Text("Used to group your recordings. VoiceShield does not read your contacts.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onRename(name.trim()); rename = false }) { Text("Save name") } },
            dismissButton = { TextButton(onClick = { rename = false }) { Text("Cancel") } },
        )
    }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PersonAvatar(call.personName, 52)
                Column(Modifier.weight(1f)) {
                    Text(call.personName, style = MaterialTheme.typography.headlineSmall)
                    Text(formatDateTime(call.capturedAtEpochMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { name = call.personName; rename = true }) { Icon(Icons.Default.Edit, "Edit person name", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
            }
        }
        when (call.analysisStatus) {
            AnalysisStatus.COMPLETE -> {
                item { ScoreHero(call) }
                item {
                    val accent = riskColor(call.riskLevel)
                    Surface(color = accent.copy(alpha = 0.09f), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.20f))) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(if (call.riskLevel == RiskLevel.LOW) Icons.Default.CheckCircle else Icons.Default.Security, null, tint = accent, modifier = Modifier.size(21.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Recommended action", style = MaterialTheme.typography.labelMedium, color = accent)
                                Spacer(Modifier.height(6.dp))
                                Text(formatRecommendedAction(call.recommendedAction), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            AnalysisStatus.PENDING -> item {
                EmptyState("Ready when you are", "Analyze this recording to create a transcript and check the conversation for scam indicators.", Icons.Default.AutoAwesome)
            }
            AnalysisStatus.PROCESSING -> item {
                VoiceCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Analyzing on your phone", style = MaterialTheme.typography.titleMedium)
                            Text("Preparing the transcript and risk report. Longer recordings take more time.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            AnalysisStatus.FAILED -> item {
                VoiceCard {
                    Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    Text("Analysis could not finish", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(call.analysisError ?: "Try again using the button below.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            VoiceCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    FilledIconButton(
                        onClick = onTogglePlayback, enabled = !loadingAudio,
                        modifier = Modifier.size(52.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary),
                    ) {
                        if (loadingAudio) CircularProgressIndicator(Modifier.size(21.dp), strokeWidth = 2.dp)
                        else Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, if (playing) "Pause recording" else "Play recording", Modifier.size(28.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(if (loadingAudio) "Preparing audio…" else if (playing) "Playing recording" else "Listen to recording", style = MaterialTheme.typography.titleSmall)
                        Text("${formatDuration(call.durationMs)} · ${formatBytes(call.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.GraphicEq, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
                if (playback.callId == call.id && playback.errorMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(playback.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (call.analysisStatus == AnalysisStatus.COMPLETE) {
            item {
                // Flow layout keeps all report tabs usable with large accessibility fonts.
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Overview", "Evidence", "Transcript").forEachIndexed { index, label ->
                        FilterChip(selected = index == tab, onClick = { tab = index }, label = { Text(label) })
                    }
                }
            }
            when (tab) {
                0 -> {
                    item {
                        VoiceCard {
                            SectionHeading("Why this result?", "Explanation from the saved analysis")
                            Spacer(Modifier.height(14.dp))
                            Text(call.reasonSummary.ifBlank { "No explanation was saved for this report." }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    item {
                        SectionHeading("Evidence", "${call.evidence.size} saved rule-based ${if (call.evidence.size == 1) "indicator" else "indicators"}", "View all", { tab = 1 })
                    }
                    if (call.evidence.isEmpty()) item { EmptyEvidence(call) }
                    else items(call.evidence.take(2)) { EvidenceCard(it) }
                }
                1 -> {
                    item { SectionHeading("Transcript evidence", "Quotes saved by the rule-based analyzer") }
                    if (call.evidence.isEmpty()) item { EmptyEvidence(call) }
                    else items(call.evidence) { EvidenceCard(it) }
                }
                2 -> item {
                    VoiceCard {
                        SectionHeading("Full transcript", "Whisper + speaker diarization", if (call.transcript.isNotBlank()) "Copy" else null, { clipboard.setText(AnnotatedString(call.transcript)) })
                        Spacer(Modifier.height(16.dp))
                        SelectionContainer { Text(call.transcript.ifBlank { "No transcript was saved." }, style = MaterialTheme.typography.bodyLarge) }
                    }
                }
            }
        }
        item {
            VoiceCard {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { showFileDetails = !showFileDetails }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Info, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text("Recording & analysis details", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Icon(if (showFileDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (showFileDetails) "Collapse details" else "Expand details")
                }
                if (showFileDetails) {
                    Spacer(Modifier.height(12.dp))
                    DetailLine("File", call.originalName)
                    DetailLine("Recorded", formatDateTime(call.capturedAtEpochMs))
                    DetailLine("Added via", captureLabel(call.captureMethod))
                    if (call.analysisStatus == AnalysisStatus.COMPLETE) {
                        DetailLine("Detector", call.analysisModel.ifBlank { "Not recorded" })
                        if (call.analysisProcessingMs > 0) DetailLine("Detector time", "${String.format(Locale.getDefault(), "%.1f", call.analysisProcessingMs / 1000.0)} s (excludes transcription)")
                    }
                }
            }
        }
        item { PrivacyNotice() }
    }
}

@Composable
private fun ScoreHero(call: CallRecord) {
    val accent = riskColor(call.riskLevel)
    val score = scoreValue(call.scamScore)
    val status = when {
        call.analysisModel == "voiceshield-hybrid-ondevice-v1.0" -> "Gemma ran on this phone"
        call.analysisModel.startsWith("voiceshield-rules") -> "Rule-based analysis"
        else -> "Saved analysis"
    }
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(26.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text("CALL RISK ASSESSMENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            BoxWithConstraints {
                if (maxWidth < 270.dp || LocalDensity.current.fontScale > 1.35f) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        RiskSummary(call.riskLevel, accent)
                        Text("$score / 100", color = accent, style = MaterialTheme.typography.headlineLarge)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) { RiskSummary(call.riskLevel, accent) }
                        Box(Modifier.size(112.dp).clearAndSetSemantics { contentDescription = "Risk score $score out of 100" }, contentAlignment = Alignment.Center) {
                            val track = MaterialTheme.colorScheme.outlineVariant
                            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                                drawArc(track, 135f, 270f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(accent, 135f, 270f * score / 100f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(score.toString(), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = (-1).sp)
                                Text("/ 100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Memory, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Text("Risk score, not a measured probability.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RiskSummary(level: RiskLevel, accent: Color) {
    RiskBadge(level)
    Spacer(Modifier.height(10.dp))
    Text(when (level) {
        RiskLevel.HIGH -> "High-risk call"
        RiskLevel.MEDIUM -> "Suspicious call"
        RiskLevel.LOW -> "Low-risk call"
        RiskLevel.NOT_ANALYZED -> "Not analyzed"
    }, style = MaterialTheme.typography.headlineSmall, color = accent)
}

@Composable
private fun EmptyEvidence(call: CallRecord) {
    VoiceCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (call.riskLevel == RiskLevel.LOW) Icons.Default.CheckCircle else Icons.Default.Info, null, tint = if (call.riskLevel == RiskLevel.LOW) riskColor(RiskLevel.LOW) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Text(
                if (call.riskLevel == RiskLevel.LOW) "No rule-based scam indicators were saved for this transcript."
                else "No rule-based evidence was saved. Review the explanation and full transcript for this result.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun EvidenceCard(evidence: AnalysisEvidence) {
    VoiceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Default.Schedule, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
            Text("${formatEvidenceTime(evidence.startSec)} – ${formatEvidenceTime(evidence.endSec)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        Text(evidence.indicator, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(14.dp)) {
            SelectionContainer { Text("“${evidence.transcriptQuote}”", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(10.dp))
        Text("Rule confidence ${scoreValue(evidence.confidence)} / 100", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsScreen(
    lastEvent: ScreeningEvent?,
    themeMode: VoiceShieldThemeMode,
    onThemeModeChange: (VoiceShieldThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val roleManager = remember(context) { context.getSystemService(Context.ROLE_SERVICE) as? RoleManager }
    var refresh by remember { mutableIntStateOf(0) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    val roleAvailable = remember(refresh) { roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true }
    val roleHeld = remember(refresh) { roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true }
    val gemmaBytes = remember(refresh) {
        val model = File(context.filesDir, "models/gemma3-1b.litertlm")
        if (model.isFile) model.length() else 0L
    }
    val whisperIncluded = remember(refresh) { runCatching { context.assets.list("models")?.contains("ggml-base.bin") == true }.getOrDefault(false) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            VoiceCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ShieldMark(50)
                    Column {
                        Text("Made for your privacy.", style = MaterialTheme.typography.titleLarge)
                        Text("Your conversations stay with you.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { SectionHeading("On-device analysis", "Model files on this phone", "Refresh", { refresh++ }) }
        item {
            VoiceCard {
                SettingsLine(Icons.Default.GraphicEq, "Whisper", if (whisperIncluded) "Speech model included" else "Speech model not found", whisperIncluded)
                HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLine(Icons.Default.Memory, "Gemma", if (gemmaBytes > 100_000_000L) "Model file installed · ${formatBytes(gemmaBytes)}" else "Model file missing or incomplete", gemmaBytes > 100_000_000L)
                HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLine(Icons.Default.CheckCircle, "Rule-based analyzer", "Included in VoiceShield", true)
                Spacer(Modifier.height(14.dp))
                Text("Each call report shows whether Gemma completed that analysis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            VoiceCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Palette, null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        Text("Choose the mood that feels right", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(14.dp))
                ThemeModePicker(themeMode, onThemeModeChange)
                HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsLine(Icons.Default.Folder, "Your recordings", "Stored in VoiceShield’s private app storage")
            }
        }
        item { PrivacyNotice() }
        item {
            VoiceCard {
                Text("Add a call recording", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                HelpStep("1", "Save your call recording in the Phone or recorder app.")
                HelpStep("2", "Share the audio to VoiceShield, or choose Add a recording.")
                HelpStep("3", "VoiceShield automatically analyzes it on your phone.")
                Spacer(Modifier.height(8.dp))
                Text("VoiceShield analyzes saved recordings after a call.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            VoiceCard {
                Row(Modifier.fillMaxWidth().clickable { advanced = !advanced }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Advanced & app information", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Icon(if (advanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (advanced) "Collapse advanced settings" else "Expand advanced settings")
                }
                if (advanced) {
                    Spacer(Modifier.height(12.dp))
                    DetailLine("Version", BuildConfig.VERSION_NAME)
                    DetailLine("Device", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                    DetailLine("Android", android.os.Build.VERSION.RELEASE)
                    HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Call-screening test role", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Text("Optional development feature for observing call events. It does not record call audio or enable live scam analysis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (lastEvent != null) {
                        Spacer(Modifier.height(8.dp))
                        Text("Last event: ${lastEvent.direction.name.lowercase().replaceFirstChar { it.titlecase() }} · ${formatDateTime(lastEvent.occurredAtEpochMs)}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(enabled = roleAvailable && !roleHeld, onClick = { roleManager?.let { launcher.launch(it.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)) } }) {
                        Text(if (roleHeld) "Test role enabled" else if (!roleAvailable) "Test role unavailable" else "Enable test role")
                    }
                }
            }
        }
        item { Text("VOICESHIELD · PRIVATE CALL ANALYSIS", Modifier.fillMaxWidth().padding(vertical = 8.dp), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun ThemeModePicker(
    selected: VoiceShieldThemeMode,
    onSelected: (VoiceShieldThemeMode) -> Unit,
) {
    val options = listOf(
        VoiceShieldThemeMode.SYSTEM to ("System" to Icons.Default.BrightnessAuto),
        VoiceShieldThemeMode.LIGHT to ("Light" to Icons.Default.LightMode),
        VoiceShieldThemeMode.DARK to ("Dark" to Icons.Default.DarkMode),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (mode, option) ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelected(mode) },
                label = { Text(option.first) },
                leadingIcon = { Icon(option.second, null, Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private const val THEME_PREFERENCES = "voiceshield_preferences"
private const val THEME_MODE_KEY = "theme_mode"

private fun loadThemeMode(context: Context): VoiceShieldThemeMode = runCatching {
    VoiceShieldThemeMode.valueOf(
        context.getSharedPreferences(THEME_PREFERENCES, Context.MODE_PRIVATE)
            .getString(THEME_MODE_KEY, VoiceShieldThemeMode.SYSTEM.name)
            ?: VoiceShieldThemeMode.SYSTEM.name,
    )
}.getOrDefault(VoiceShieldThemeMode.SYSTEM)

private fun saveThemeMode(context: Context, mode: VoiceShieldThemeMode) {
    context.getSharedPreferences(THEME_PREFERENCES, Context.MODE_PRIVATE)
        .edit()
        .putString(THEME_MODE_KEY, mode.name)
        .apply()
}

@Composable
private fun VoiceCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
private fun PrimaryAction(label: String, icon: ImageVector, enabled: Boolean = true, loading: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else Icon(icon, null, Modifier.size(20.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ShieldMark(size: Int) {
    Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape((size * 0.29f).dp)), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Security, null, Modifier.size((size * 0.56f).dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun PersonAvatar(name: String, size: Int = 44) {
    val letters = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).map { it.take(1).uppercase(Locale.getDefault()) }.joinToString("").ifBlank { "?" }
    Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape((size * 0.33f).dp)).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Text(letters, fontWeight = FontWeight.SemiBold, fontSize = (size * 0.33f).sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier, accent: Color = MaterialTheme.colorScheme.primary) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun PersonCard(history: PersonCallHistory, onClick: () -> Unit) {
    VoiceCard(Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PersonAvatar(history.personName)
            Column(Modifier.weight(1f)) {
                Text(history.personName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${history.calls.size} ${if (history.calls.size == 1) "recording" else "recordings"} · ${formatDate(history.latestCall.capturedAtEpochMs)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        RiskBadge(history.highestRiskLevel)
    }
}

@Composable
private fun RecordingCard(call: CallRecord, showPerson: Boolean = true, onClick: () -> Unit) {
    VoiceCard(Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (showPerson) PersonAvatar(call.personName)
            else Box(Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = MaterialTheme.colorScheme.primary) }
            Column(Modifier.weight(1f)) {
                Text(if (showPerson) call.personName else formatDateTime(call.capturedAtEpochMs), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (showPerson) "${formatDate(call.capturedAtEpochMs)} · ${formatDuration(call.durationMs)}" else formatDuration(call.durationMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(13.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            when (call.analysisStatus) {
                AnalysisStatus.COMPLETE -> RiskBadge(call.riskLevel)
                AnalysisStatus.PROCESSING -> SmallBadge("Analyzing", MaterialTheme.colorScheme.primary)
                AnalysisStatus.FAILED -> SmallBadge("Analysis failed", MaterialTheme.colorScheme.error)
                AnalysisStatus.PENDING -> SmallBadge("Not analyzed", MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            if (call.analysisStatus == AnalysisStatus.COMPLETE) Text("${scoreValue(call.scamScore)} / 100", style = MaterialTheme.typography.labelMedium, color = riskColor(call.riskLevel))
        }
    }
}

@Composable
private fun RiskBadge(level: RiskLevel) {
    SmallBadge(when (level) {
        RiskLevel.LOW -> "Low risk"
        RiskLevel.MEDIUM -> "Medium risk"
        RiskLevel.HIGH -> "High risk"
        RiskLevel.NOT_ANALYZED -> "Not analyzed"
    }, riskColor(level))
}

@Composable
private fun SmallBadge(label: String, accent: Color) {
    Surface(color = accent.copy(alpha = 0.12f), contentColor = accent, shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(5.dp).background(accent, CircleShape))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun riskColor(level: RiskLevel): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (level) {
        RiskLevel.LOW -> if (dark) SuccessGreen else Color(0xFF087955)
        RiskLevel.MEDIUM -> if (dark) WarningAmber else Color(0xFF976017)
        RiskLevel.HIGH -> if (dark) DangerRed else Color(0xFFB53648)
        RiskLevel.NOT_ANALYZED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
private fun tabButtonColors(selected: Boolean): ButtonColors = ButtonDefaults.textButtonColors(
    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
    contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun PrivacyNotice() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Default.Lock, null, Modifier.padding(top = 2.dp).size(19.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text("Private by design", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text("Your recordings and transcripts stay in this app. Analysis runs on your phone; each report shows when Gemma was used.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyState(title: String, description: String, icon: ImageVector) {
    VoiceCard {
        Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(7.dp))
        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsLine(icon: ImageVector, title: String, detail: String, available: Boolean? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(3.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (available != null) Icon(if (available) Icons.Default.CheckCircle else Icons.Default.ErrorOutline, if (available) "Available" else "Unavailable", Modifier.size(19.dp), tint = if (available) riskColor(RiskLevel.LOW) else riskColor(RiskLevel.MEDIUM))
    }
}

@Composable
private fun HelpStep(number: String, text: String) {
    Row(Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(number, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun scoreValue(value: Double): Int = if (value.isFinite()) (value.coerceIn(0.0, 1.0) * 100).roundToInt() else 0
private fun formatRecommendedAction(action: String): String = when (action.trim()) {
    "NO_ACTION" -> "No action recommended."
    "" -> "No recommendation was saved."
    else -> if (action.matches(Regex("[A-Z_]+"))) action.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar { it.titlecase() } else action
}
private fun formatDuration(ms: Long): String {
    if (ms <= 0) return "Duration unavailable"
    val s = ms / 1000
    return if (s >= 3600) String.format(Locale.getDefault(), "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.getDefault(), "%d:%02d", s / 60, s % 60)
}
private fun formatEvidenceTime(seconds: Double): String {
    val s = if (seconds.isFinite()) seconds.coerceAtLeast(0.0).toLong() else 0L
    return String.format(Locale.getDefault(), "%02d:%02d", s / 60, s % 60)
}
private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB")
    var value = bytes.toDouble()
    var index = -1
    do { value /= 1024; index++ } while (value >= 1024 && index < units.lastIndex)
    return String.format(Locale.getDefault(), "%.1f %s", value, units[index])
}
private fun captureLabel(method: CaptureMethod): String = when (method) {
    CaptureMethod.DOCUMENT_PICKER -> "File picker"
    CaptureMethod.SHARED_FROM_PHONE -> "Shared from another app"
    CaptureMethod.OEM_SUPPORTED -> "Supported phone recorder"
    CaptureMethod.CONTROLLED_VOIP -> "VoIP demo"
}
private fun formatDate(epochMs: Long): String = formatTimestamp(epochMs, "d MMM yyyy")
private fun formatDateTime(epochMs: Long): String = formatTimestamp(epochMs, "d MMM yyyy · HH:mm")
private fun formatTimestamp(epochMs: Long, pattern: String): String =
    if (epochMs <= 0) "Date unavailable" else Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))

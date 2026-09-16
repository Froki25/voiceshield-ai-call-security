package com.voiceshield.mobile.ui

import android.app.role.RoleManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voiceshield.mobile.data.AnalysisEvidence
import com.voiceshield.mobile.data.AnalysisStatus
import com.voiceshield.mobile.data.CallHistoryOrganizer
import com.voiceshield.mobile.data.CallRecord
import com.voiceshield.mobile.data.CaptureMethod
import com.voiceshield.mobile.data.PersonCallHistory
import com.voiceshield.mobile.data.RiskLevel
import com.voiceshield.mobile.data.ScreeningEvent
import com.voiceshield.mobile.ui.theme.DangerRed
import com.voiceshield.mobile.ui.theme.Navy
import com.voiceshield.mobile.ui.theme.NavyLight
import com.voiceshield.mobile.ui.theme.SuccessGreen
import com.voiceshield.mobile.ui.theme.TealLight
import com.voiceshield.mobile.ui.theme.WarningAmber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale


private enum class AppSection(
    val label: String,
    val icon: ImageVector,
) {
    HOME(
        "Home",
        Icons.Default.Home,
    ),

    CALLS(
        "Calls",
        Icons.Default.Phone,
    ),

    SETTINGS(
        "Settings",
        Icons.Default.Settings,
    ),
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceShieldApp(
    viewModel: MainViewModel,
) {

    val calls by
        viewModel.calls.collectAsStateWithLifecycle()

    val importState by
        viewModel.importState.collectAsStateWithLifecycle()

    val lastScreeningEvent by
        viewModel.lastScreeningEvent.collectAsStateWithLifecycle()

    val playbackState by
        viewModel.playbackState.collectAsStateWithLifecycle()


    val people =
        remember(calls) {
            CallHistoryOrganizer.group(calls)
        }


    var sectionName by
        rememberSaveable {
            mutableStateOf(
                AppSection.HOME.name
            )
        }


    var historyPersonKey by
        rememberSaveable {
            mutableStateOf<String?>(null)
        }


    var detailCallId by
        rememberSaveable {
            mutableStateOf<String?>(null)
        }


    val section =
        AppSection.valueOf(
            sectionName
        )


    val selectedHistory =
        people.firstOrNull {
            it.key == historyPersonKey
        }


    val selectedCall =
        calls.firstOrNull {
            it.id == detailCallId
        }


    val snackbarHostState =
        remember {
            SnackbarHostState()
        }


    val importLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.OpenDocument(),
        ) { uri ->

            uri?.let {

                viewModel.importAudio(
                    it,
                    CaptureMethod.DOCUMENT_PICKER,
                )
            }
        }


    BackHandler(
        enabled =
            selectedCall != null ||
                selectedHistory != null,
    ) {

        if (
            selectedCall != null
        ) {

            viewModel.stopPlayback()

            detailCallId =
                null

        } else {

            historyPersonKey =
                null
        }
    }


    LaunchedEffect(
        importState,
    ) {

        when (
            val state =
                importState
        ) {

            is ImportState.Complete -> {

                historyPersonKey =
                    null

                detailCallId =
                    state.call.id

                viewModel.consumeImportResult()

                snackbarHostState.showSnackbar(
                    "Recording imported securely"
                )
            }


            is ImportState.Failed -> {

                val message =
                    state.message

                viewModel.consumeImportResult()

                snackbarHostState.showSnackbar(
                    message
                )
            }


            ImportState.Idle,
            ImportState.Working,
            -> Unit
        }
    }


    Scaffold(

        snackbarHost = {

            SnackbarHost(
                snackbarHostState
            )
        },

        topBar = {

            TopAppBar(

                title = {

                    Column {

                        Text(

                            text =
                                when {

                                    selectedCall != null ->
                                        "Call details"

                                    selectedHistory != null ->
                                        selectedHistory.personName

                                    else ->
                                        "VoiceShield"
                                },

                            fontWeight =
                                FontWeight.Bold,
                        )


                        if (
                            selectedCall == null &&
                            selectedHistory == null
                        ) {

                            Text(

                                text =
                                    "Private on-device call analysis",

                                style =
                                    MaterialTheme
                                        .typography
                                        .labelSmall,

                                color =
                                    MaterialTheme
                                        .colorScheme
                                        .onPrimary
                                        .copy(
                                            alpha = 0.76f
                                        ),
                            )
                        }
                    }
                },

                navigationIcon = {

                    if (
                        selectedCall != null ||
                        selectedHistory != null
                    ) {

                        IconButton(

                            onClick = {

                                if (
                                    selectedCall != null
                                ) {

                                    viewModel.stopPlayback()

                                    detailCallId =
                                        null

                                } else {

                                    historyPersonKey =
                                        null
                                }
                            },
                        ) {

                            Icon(

                                Icons
                                    .AutoMirrored
                                    .Filled
                                    .ArrowBack,

                                contentDescription =
                                    "Back",
                            )
                        }
                    }
                },

                colors =
                    TopAppBarDefaults
                        .topAppBarColors(

                            containerColor =
                                Navy,

                            titleContentColor =
                                Color.White,

                            navigationIconContentColor =
                                Color.White,
                        ),
            )
        },

        bottomBar = {

            if (
                selectedCall == null &&
                selectedHistory == null
            ) {

                NavigationBar {

                    AppSection
                        .entries
                        .forEach { item ->

                            NavigationBarItem(

                                selected =
                                    item == section,

                                onClick = {
                                    sectionName =
                                        item.name
                                },

                                icon = {

                                    Icon(
                                        item.icon,
                                        contentDescription =
                                            null,
                                    )
                                },

                                label = {

                                    Text(
                                        item.label
                                    )
                                },
                            )
                        }
                }
            }
        },
    ) { innerPadding ->


        Box(

            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(
                        innerPadding
                    ),
        ) {


            when {


                selectedCall != null ->

                    CallDetailScreen(

                        call =
                            selectedCall,

                        playbackState =
                            playbackState,

                        onTogglePlayback = {

                            viewModel.togglePlayback(
                                selectedCall
                            )
                        },

                        onAnalyze = {

                            viewModel.analyzeCallOnDevice(
                                selectedCall
                            )
                        },

                        onUpdatePersonName =
                            { newName ->

                                viewModel.updatePersonName(

                                    selectedCall.id,

                                    newName,
                                )
                            },
                    )


                selectedHistory != null ->

                    PersonHistoryScreen(

                        history =
                            selectedHistory,

                        onOpenCall = {

                            detailCallId =
                                it.id
                        },
                    )


                else -> {

                    when (
                        section
                    ) {


                        AppSection.HOME ->

                            HomeScreen(

                                calls =
                                    calls,

                                isImporting =
                                    importState ==
                                        ImportState.Working,

                                onImport = {

                                    importLauncher.launch(
                                        arrayOf(
                                            "audio/*"
                                        )
                                    )
                                },

                                onOpenCall = {

                                    historyPersonKey =
                                        null

                                    detailCallId =
                                        it.id
                                },
                            )


                        AppSection.CALLS ->

                            CallsScreen(

                                calls =
                                    calls,

                                people =
                                    people,

                                isImporting =
                                    importState ==
                                        ImportState.Working,

                                onImport = {

                                    importLauncher.launch(
                                        arrayOf(
                                            "audio/*"
                                        )
                                    )
                                },

                                onOpenPerson = {

                                    historyPersonKey =
                                        it.key
                                },
                            )


                        AppSection.SETTINGS ->

                            SettingsScreen(
                                lastScreeningEvent
                            )
                    }
                }
            }
        }
    }
}


// =====================================================================
// HOME SCREEN
// =====================================================================

@Composable
private fun HomeScreen(

    calls: List<CallRecord>,

    isImporting: Boolean,

    onImport: () -> Unit,

    onOpenCall:
        (CallRecord) -> Unit,
) {


    LazyColumn(

        modifier =
            Modifier.fillMaxSize(),

        contentPadding =
            PaddingValues(
                20.dp
            ),

        verticalArrangement =
            Arrangement.spacedBy(
                16.dp
            ),
    ) {


        item {

            HeroCard(

                importedCount =
                    calls.size,

                isImporting =
                    isImporting,

                onImport =
                    onImport,
            )
        }


        item {

            SectionTitle(

                "Capture readiness",

                "What works in the current build",
            )


            Spacer(
                Modifier.height(
                    10.dp
                )
            )


            ElevatedCard {

                Column(

                    Modifier.padding(
                        horizontal =
                            16.dp
                    )
                ) {


                    CaptureRouteRow(

                        icon =
                            Icons.Default.CheckCircle,

                        iconColor =
                            SuccessGreen,

                        title =
                            "Import Samsung recordings",

                        detail =
                            "Ready",
                    )


                    HorizontalDivider()


                    CaptureRouteRow(

                        icon =
                            Icons.Default.CheckCircle,

                        iconColor =
                            SuccessGreen,

                        title =
                            "Whisper transcription",

                        detail =
                            "Runs locally on this phone",
                    )


                    HorizontalDivider()


                    CaptureRouteRow(

                        icon =
                            Icons.Default.CheckCircle,

                        iconColor =
                            SuccessGreen,

                        title =
                            "Scam detection",

                        detail =
                            "VoiceShield rules run locally",
                    )


                    HorizontalDivider()


                    CaptureRouteRow(

                        icon =
                            Icons.Default.Warning,

                        iconColor =
                            WarningAmber,

                        title =
                            "Normal SIM-call audio",

                        detail =
                            "Analyzed after Samsung saves the recording",
                    )
                }
            }
        }


        item {

            SectionTitle(

                "How it works",

                "Private post-call analysis",
            )


            Spacer(
                Modifier.height(
                    10.dp
                )
            )


            ElevatedCard {

                Column(

                    Modifier.padding(
                        18.dp
                    ),

                    verticalArrangement =
                        Arrangement.spacedBy(
                            14.dp
                        ),
                ) {


                    NumberedStep(

                        "1",

                        "Import or share a Samsung call recording.",
                    )


                    NumberedStep(

                        "2",

                        "VoiceShield converts the recording and runs Whisper locally.",
                    )


                    NumberedStep(

                        "3",

                        "The transcript is checked for scam, impersonation, urgency, payment, and sensitive-information indicators.",
                    )


                    NumberedStep(

                        "4",

                        "VoiceShield shows the risk score and timestamped evidence.",
                    )
                }
            }
        }


        if (
            calls.isNotEmpty()
        ) {

            item {

                SectionTitle(

                    "Latest recording",

                    "Open for VoiceShield analysis",
                )
            }


            item {

                CallCard(

                    calls.first(),

                    onClick = {

                        onOpenCall(
                            calls.first()
                        )
                    },
                )
            }
        }
    }
}


// =====================================================================
// HERO CARD
// =====================================================================

@Composable
private fun HeroCard(

    importedCount: Int,

    isImporting: Boolean,

    onImport: () -> Unit,
) {


    Surface(

        shape =
            RoundedCornerShape(
                28.dp
            ),

        color =
            Color.Transparent,

        modifier =
            Modifier.fillMaxWidth(),
    ) {


        Column(

            modifier =
                Modifier

                    .background(

                        Brush.linearGradient(

                            colors =
                                listOf(
                                    Navy,
                                    NavyLight,
                                ),
                        )
                    )

                    .padding(
                        22.dp
                    ),
        ) {


            Row(

                verticalAlignment =
                    Alignment.CenterVertically,
            ) {


                Surface(

                    color =
                        TealLight
                            .copy(
                                alpha =
                                    0.18f
                            ),

                    shape =
                        RoundedCornerShape(
                            18.dp
                        ),
                ) {


                    Icon(

                        Icons.Default.Security,

                        contentDescription =
                            null,

                        tint =
                            TealLight,

                        modifier =
                            Modifier
                                .padding(
                                    12.dp
                                )
                                .size(
                                    30.dp
                                ),
                    )
                }


                Spacer(
                    Modifier.width(
                        14.dp
                    )
                )


                Column {


                    Text(

                        "VoiceShield",

                        color =
                            Color.White,

                        style =
                            MaterialTheme
                                .typography
                                .titleLarge,

                        fontWeight =
                            FontWeight.Bold,
                    )


                    Text(

                        "$importedCount recording${if (importedCount == 1) "" else "s"} stored",

                        color =
                            Color.White
                                .copy(
                                    alpha =
                                        0.72f
                                ),
                    )
                }
            }


            Spacer(
                Modifier.height(
                    20.dp
                )
            )


            Text(

                "Transcribe and check recorded calls for scam indicators directly on your phone.",

                color =
                    Color.White
                        .copy(
                            alpha =
                                0.88f
                        ),

                lineHeight =
                    21.sp,
            )


            Spacer(
                Modifier.height(
                    18.dp
                )
            )


            Button(

                onClick =
                    onImport,

                enabled =
                    !isImporting,

                modifier =
                    Modifier.fillMaxWidth(),

                colors =
                    ButtonDefaults
                        .buttonColors(

                            containerColor =
                                TealLight,

                            contentColor =
                                Navy,
                        ),
            ) {


                if (
                    isImporting
                ) {


                    CircularProgressIndicator(

                        modifier =
                            Modifier.size(
                                20.dp
                            ),

                        strokeWidth =
                            2.dp,
                    )


                    Spacer(
                        Modifier.width(
                            10.dp
                        )
                    )


                    Text(
                        "Copying recording..."
                    )


                } else {


                    Icon(

                        Icons.Default.UploadFile,

                        contentDescription =
                            null,
                    )


                    Spacer(
                        Modifier.width(
                            8.dp
                        )
                    )


                    Text(
                        "Import recording"
                    )
                }
            }
        }
    }
}


// =====================================================================
// CALLS SCREEN
// =====================================================================

@Composable
private fun CallsScreen(

    calls: List<CallRecord>,

    people: List<PersonCallHistory>,

    isImporting: Boolean,

    onImport: () -> Unit,

    onOpenPerson:
        (PersonCallHistory) -> Unit,
) {


    if (
        calls.isEmpty()
    ) {

        EmptyCalls(

            isImporting =
                isImporting,

            onImport =
                onImport,
        )

        return
    }


    LazyColumn(

        modifier =
            Modifier.fillMaxSize(),

        contentPadding =
            PaddingValues(
                20.dp
            ),

        verticalArrangement =
            Arrangement.spacedBy(
                12.dp
            ),
    ) {


        item {


            Row(

                modifier =
                    Modifier.fillMaxWidth(),

                horizontalArrangement =
                    Arrangement.SpaceBetween,

                verticalAlignment =
                    Alignment.CenterVertically,
            ) {


                SectionTitle(

                    "People and call history",

                    "${people.size} ${if (people.size == 1) "person" else "people"} • " +
                        "${calls.size} ${if (calls.size == 1) "call" else "calls"}",
                )


                FilledTonalButton(

                    onClick =
                        onImport,

                    enabled =
                        !isImporting,
                ) {


                    Icon(

                        Icons.Default.UploadFile,

                        contentDescription =
                            null,
                    )


                    Spacer(
                        Modifier.width(
                            6.dp
                        )
                    )


                    Text(
                        "Import"
                    )
                }
            }
        }


        items(

            people,

            key =
                PersonCallHistory::key,

        ) { history ->


            PersonHistoryCard(

                history,

                onClick = {

                    onOpenPerson(
                        history
                    )
                },
            )
        }
    }
}


// =====================================================================
// EMPTY CALLS
// =====================================================================

@Composable
private fun EmptyCalls(

    isImporting: Boolean,

    onImport: () -> Unit,
) {


    Column(

        modifier =
            Modifier
                .fillMaxSize()
                .padding(
                    32.dp
                ),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.Center,
    ) {


        Icon(

            Icons.Default.Phone,

            contentDescription =
                null,

            modifier =
                Modifier.size(
                    58.dp
                ),

            tint =
                MaterialTheme
                    .colorScheme
                    .primary,
        )


        Spacer(
            Modifier.height(
                16.dp
            )
        )


        Text(

            "No recordings yet",

            style =
                MaterialTheme
                    .typography
                    .headlineSmall,

            fontWeight =
                FontWeight.Bold,
        )


        Spacer(
            Modifier.height(
                8.dp
            )
        )


        Text(

            "Import an audio file or share a Samsung call recording to VoiceShield.",

            color =
                MaterialTheme
                    .colorScheme
                    .onSurfaceVariant,
        )


        Spacer(
            Modifier.height(
                20.dp
            )
        )


        Button(

            onClick =
                onImport,

            enabled =
                !isImporting,
        ) {


            Text(

                if (
                    isImporting
                ) {

                    "Importing..."

                } else {

                    "Choose recording"
                }
            )
        }
    }
}


// =====================================================================
// PERSON HISTORY CARD
// =====================================================================

@Composable
private fun PersonHistoryCard(

    history: PersonCallHistory,

    onClick: () -> Unit,
) {


    ElevatedCard(

        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClick =
                        onClick
                ),

        colors =
            CardDefaults
                .elevatedCardColors(

                    containerColor =
                        MaterialTheme
                            .colorScheme
                            .surface,
                ),
    ) {


        Row(

            modifier =
                Modifier.padding(
                    18.dp
                ),

            verticalAlignment =
                Alignment.CenterVertically,
        ) {


            Surface(

                color =
                    MaterialTheme
                        .colorScheme
                        .primaryContainer,

                shape =
                    RoundedCornerShape(
                        14.dp
                    ),
            ) {


                Icon(

                    Icons.Default.Person,

                    contentDescription =
                        null,

                    tint =
                        MaterialTheme
                            .colorScheme
                            .primary,

                    modifier =
                        Modifier.padding(
                            11.dp
                        ),
                )
            }


            Spacer(
                Modifier.width(
                    14.dp
                )
            )


            Column(

                Modifier.weight(
                    1f
                )
            ) {


                Text(

                    history.personName,

                    fontWeight =
                        FontWeight.SemiBold,

                    maxLines =
                        1,

                    overflow =
                        TextOverflow.Ellipsis,
                )


                Text(

                    "${history.calls.size} ${if (history.calls.size == 1) "call" else "calls"} • " +
                        "Latest ${formatDate(history.latestCall.capturedAtEpochMs)}",

                    style =
                        MaterialTheme
                            .typography
                            .bodySmall,

                    color =
                        MaterialTheme
                            .colorScheme
                            .onSurfaceVariant,
                )


                Text(

                    "Total audio ${formatDuration(history.totalDurationMs)}",

                    style =
                        MaterialTheme
                            .typography
                            .labelSmall,

                    color =
                        MaterialTheme
                            .colorScheme
                            .secondary,
                )
            }


            RiskPill(
                history.highestRiskLevel
            )
        }
    }
}


// =====================================================================
// CALL CARD
// =====================================================================

@Composable
private fun CallCard(

    call: CallRecord,

    onClick: () -> Unit,
) {


    ElevatedCard(

        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClick =
                        onClick
                ),

        colors =
            CardDefaults
                .elevatedCardColors(

                    containerColor =
                        MaterialTheme
                            .colorScheme
                            .surface,
                ),
    ) {


        Column(

            Modifier.padding(
                18.dp
            )
        ) {


            Row(

                verticalAlignment =
                    Alignment.Top,
            ) {


                Surface(

                    color =
                        MaterialTheme
                            .colorScheme
                            .primaryContainer,

                    shape =
                        RoundedCornerShape(
                            14.dp
                        ),
                ) {


                    Icon(

                        Icons.Default.Phone,

                        contentDescription =
                            null,

                        tint =
                            MaterialTheme
                                .colorScheme
                                .primary,

                        modifier =
                            Modifier.padding(
                                11.dp
                            ),
                    )
                }


                Spacer(
                    Modifier.width(
                        14.dp
                    )
                )


                Column(

                    Modifier.weight(
                        1f
                    )
                ) {


                    Text(

                        call.personName,

                        fontWeight =
                            FontWeight.SemiBold,

                        maxLines =
                            1,

                        overflow =
                            TextOverflow.Ellipsis,
                    )


                    Text(

                        "${formatDuration(call.durationMs)} • ${formatDate(call.capturedAtEpochMs)}",

                        style =
                            MaterialTheme
                                .typography
                                .bodySmall,

                        color =
                            MaterialTheme
                                .colorScheme
                                .onSurfaceVariant,
                    )
                }


                RiskPill(
                    call.riskLevel
                )
            }


            Spacer(
                Modifier.height(
                    12.dp
                )
            )


            Text(

                captureLabel(
                    call.captureMethod
                ),

                style =
                    MaterialTheme
                        .typography
                        .labelMedium,

                color =
                    MaterialTheme
                        .colorScheme
                        .secondary,
            )
        }
    }
}


// =====================================================================
// PERSON HISTORY SCREEN
// =====================================================================

@Composable
private fun PersonHistoryScreen(

    history: PersonCallHistory,

    onOpenCall:
        (CallRecord) -> Unit,
) {


    LazyColumn(

        modifier =
            Modifier.fillMaxSize(),

        contentPadding =
            PaddingValues(
                20.dp
            ),

        verticalArrangement =
            Arrangement.spacedBy(
                14.dp
            ),
    ) {


        item {


            ElevatedCard(

                modifier =
                    Modifier.fillMaxWidth(),
            ) {


                Row(

                    modifier =
                        Modifier.padding(
                            20.dp
                        ),

                    verticalAlignment =
                        Alignment.CenterVertically,
                ) {


                    Surface(

                        color =
                            MaterialTheme
                                .colorScheme
                                .primaryContainer,

                        shape =
                            RoundedCornerShape(
                                18.dp
                            ),
                    ) {


                        Icon(

                            Icons.Default.Person,

                            contentDescription =
                                null,

                            modifier =
                                Modifier
                                    .padding(
                                        14.dp
                                    )
                                    .size(
                                        30.dp
                                    ),

                            tint =
                                MaterialTheme
                                    .colorScheme
                                    .primary,
                        )
                    }


                    Spacer(
                        Modifier.width(
                            16.dp
                        )
                    )


                    Column(

                        Modifier.weight(
                            1f
                        )
                    ) {


                        Text(

                            history.personName,

                            style =
                                MaterialTheme
                                    .typography
                                    .headlineSmall,

                            fontWeight =
                                FontWeight.Bold,
                        )


                        Text(

                            "${history.calls.size} ${if (history.calls.size == 1) "complete call" else "complete calls"} stored",

                            color =
                                MaterialTheme
                                    .colorScheme
                                    .onSurfaceVariant,
                        )


                        Text(

                            "Total audio ${formatDuration(history.totalDurationMs)}",

                            style =
                                MaterialTheme
                                    .typography
                                    .bodySmall,

                            color =
                                MaterialTheme
                                    .colorScheme
                                    .secondary,
                        )
                    }


                    RiskPill(
                        history.highestRiskLevel
                    )
                }
            }
        }


        item {

            SectionTitle(
                "Call history",
                "Newest call first",
            )
        }


        items(

            history.calls,

            key =
                CallRecord::id,

        ) { call ->


            CallCard(

                call,

                onClick = {

                    onOpenCall(
                        call
                    )
                },
            )
        }
    }
}


// =====================================================================
// CALL DETAILS
// =====================================================================

@Composable
private fun CallDetailScreen(

    call: CallRecord,

    playbackState: PlaybackState,

    onTogglePlayback: () -> Unit,

    onAnalyze: () -> Unit,

    onUpdatePersonName:
        (String) -> Unit,
) {


    var showPersonDialog by
        rememberSaveable(
            call.id
        ) {

            mutableStateOf(
                false
            )
        }


    var personNameInput by
        rememberSaveable(
            call.id
        ) {

            mutableStateOf(
                call.personName
            )
        }


    if (
        showPersonDialog
    ) {


        AlertDialog(

            onDismissRequest = {

                showPersonDialog =
                    false
            },

            title = {

                Text(
                    "Edit person name"
                )
            },

            text = {


                Column(

                    verticalArrangement =
                        Arrangement.spacedBy(
                            8.dp
                        ),
                ) {


                    OutlinedTextField(

                        value =
                            personNameInput,

                        onValueChange = {

                            personNameInput =
                                it.take(
                                    60
                                )
                        },

                        label = {

                            Text(
                                "Person name or phone number"
                            )
                        },

                        singleLine =
                            true,
                    )


                    Text(

                        "VoiceShield does not read your contacts.",

                        style =
                            MaterialTheme
                                .typography
                                .bodySmall,

                        color =
                            MaterialTheme
                                .colorScheme
                                .onSurfaceVariant,
                    )
                }
            },

            confirmButton = {


                TextButton(

                    enabled =
                        personNameInput
                            .isNotBlank(),

                    onClick = {

                        onUpdatePersonName(
                            personNameInput
                        )

                        showPersonDialog =
                            false
                    },
                ) {


                    Text(
                        "Save"
                    )
                }
            },

            dismissButton = {


                TextButton(

                    onClick = {

                        showPersonDialog =
                            false
                    },
                ) {


                    Text(
                        "Cancel"
                    )
                }
            },
        )
    }


    LazyColumn(

        modifier =
            Modifier.fillMaxSize(),

        contentPadding =
            PaddingValues(
                20.dp
            ),

        verticalArrangement =
            Arrangement.spacedBy(
                16.dp
            ),
    ) {


        // =============================================================
        // RECORDING INFORMATION
        // =============================================================

        item {


            ElevatedCard(

                modifier =
                    Modifier.fillMaxWidth(),
            ) {


                Column(

                    Modifier.padding(
                        20.dp
                    )
                ) {


                    Row(

                        modifier =
                            Modifier.fillMaxWidth(),

                        verticalAlignment =
                            Alignment.CenterVertically,
                    ) {


                        Text(

                            call.personName,

                            modifier =
                                Modifier.weight(
                                    1f
                                ),

                            style =
                                MaterialTheme
                                    .typography
                                    .headlineSmall,

                            fontWeight =
                                FontWeight.Bold,
                        )


                        IconButton(

                            onClick = {

                                personNameInput =
                                    call.personName

                                showPersonDialog =
                                    true
                            },
                        ) {


                            Icon(

                                Icons.Default.Edit,

                                contentDescription =
                                    "Edit person name",
                            )
                        }
                    }


                    Spacer(
                        Modifier.height(
                            6.dp
                        )
                    )


                    Text(

                        call.originalName,

                        color =
                            MaterialTheme
                                .colorScheme
                                .onSurfaceVariant,

                        maxLines =
                            2,

                        overflow =
                            TextOverflow.Ellipsis,
                    )


                    Spacer(
                        Modifier.height(
                            18.dp
                        )
                    )


                    DetailRow(

                        "Duration",

                        formatDuration(
                            call.durationMs
                        ),
                    )


                    DetailRow(

                        "File size",

                        formatBytes(
                            call.sizeBytes
                        ),
                    )


                    DetailRow(

                        "Imported",

                        formatDateTime(
                            call.capturedAtEpochMs
                        ),
                    )


                    DetailRow(

                        "Capture route",

                        captureLabel(
                            call.captureMethod
                        ),
                    )


                    Spacer(
                        Modifier.height(
                            12.dp
                        )
                    )


                    FilledTonalButton(

                        onClick =
                            onTogglePlayback,

                        enabled =
                            !(
                                playbackState.callId ==
                                    call.id &&
                                    playbackState.isLoading
                                ),

                        modifier =
                            Modifier.fillMaxWidth(),
                    ) {


                        when {


                            playbackState.callId ==
                                call.id &&
                                playbackState.isLoading -> {


                                CircularProgressIndicator(

                                    Modifier.size(
                                        18.dp
                                    ),

                                    strokeWidth =
                                        2.dp,
                                )


                                Spacer(
                                    Modifier.width(
                                        8.dp
                                    )
                                )


                                Text(
                                    "Preparing audio..."
                                )
                            }


                            playbackState.callId ==
                                call.id &&
                                playbackState.isPlaying -> {


                                Icon(

                                    Icons.Default.Pause,

                                    contentDescription =
                                        null,
                                )


                                Spacer(
                                    Modifier.width(
                                        8.dp
                                    )
                                )


                                Text(
                                    "Pause recording"
                                )
                            }


                            else -> {


                                Icon(

                                    Icons.Default.PlayArrow,

                                    contentDescription =
                                        null,
                                )


                                Spacer(
                                    Modifier.width(
                                        8.dp
                                    )
                                )


                                Text(
                                    "Play complete recording"
                                )
                            }
                        }
                    }


                    if (
                        playbackState.callId ==
                            call.id &&
                        playbackState.errorMessage !=
                            null
                    ) {


                        Spacer(
                            Modifier.height(
                                8.dp
                            )
                        )


                        Text(

                            playbackState.errorMessage,

                            color =
                                MaterialTheme
                                    .colorScheme
                                    .error,

                            style =
                                MaterialTheme
                                    .typography
                                    .bodySmall,
                        )
                    }
                }
            }
        }


        // =============================================================
        // ANALYSIS
        // =============================================================

        item {


            SectionTitle(

                "VoiceShield analysis",

                "Whisper transcription + scam indicators",
            )


            Spacer(
                Modifier.height(
                    10.dp
                )
            )


            ElevatedCard(

                modifier =
                    Modifier.fillMaxWidth(),
            ) {


                Column(

                    Modifier.padding(
                        20.dp
                    )
                ) {


                    when (
                        call.analysisStatus
                    ) {


                        // =================================================
                        // PENDING
                        // =================================================

                        AnalysisStatus.PENDING -> {


                            Row(

                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {


                                RiskPill(
                                    call.riskLevel
                                )


                                Spacer(
                                    Modifier.width(
                                        10.dp
                                    )
                                )


                                Text(

                                    "Waiting for analysis",

                                    fontWeight =
                                        FontWeight.SemiBold,
                                )
                            }


                            Spacer(
                                Modifier.height(
                                    14.dp
                                )
                            )


                            Text(

                                "VoiceShield will transcribe this recording and check it for scam indicators directly on this device.",

                                color =
                                    MaterialTheme
                                        .colorScheme
                                        .onSurfaceVariant,

                                lineHeight =
                                    21.sp,
                            )


                            Spacer(
                                Modifier.height(
                                    16.dp
                                )
                            )


                            Button(

                                onClick =
                                    onAnalyze,

                                modifier =
                                    Modifier.fillMaxWidth(),
                            ) {


                                Icon(

                                    Icons.Default.Security,

                                    contentDescription =
                                        null,
                                )


                                Spacer(
                                    Modifier.width(
                                        8.dp
                                    )
                                )


                                Text(
                                    "Analyze on this device"
                                )
                            }
                        }


                        // =================================================
                        // PROCESSING
                        // =================================================

                        AnalysisStatus.PROCESSING -> {


                            Row(

                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {


                                CircularProgressIndicator(

                                    modifier =
                                        Modifier.size(
                                            24.dp
                                        ),

                                    strokeWidth =
                                        2.dp,
                                )


                                Spacer(
                                    Modifier.width(
                                        12.dp
                                    )
                                )


                                Column {


                                    Text(

                                        "Analyzing on this device",

                                        fontWeight =
                                            FontWeight.Bold,
                                    )


                                    Text(

                                        "Whisper and VoiceShield are processing the recording locally.",

                                        style =
                                            MaterialTheme
                                                .typography
                                                .bodySmall,

                                        color =
                                            MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                    )
                                }
                            }
                        }


                        // =================================================
                        // COMPLETE
                        // =================================================

                        AnalysisStatus.COMPLETE -> {


                            AnalysisResultHeader(
                                call
                            )


                            Spacer(
                                Modifier.height(
                                    16.dp
                                )
                            )


                            HorizontalDivider()


                            Spacer(
                                Modifier.height(
                                    16.dp
                                )
                            )


                            Text(

                                "Why VoiceShield gave this result",

                                style =
                                    MaterialTheme
                                        .typography
                                        .titleMedium,

                                fontWeight =
                                    FontWeight.Bold,
                            )


                            Spacer(
                                Modifier.height(
                                    6.dp
                                )
                            )


                            Text(

                                call.reasonSummary,

                                color =
                                    MaterialTheme
                                        .colorScheme
                                        .onSurfaceVariant,

                                lineHeight =
                                    21.sp,
                            )


                            Spacer(
                                Modifier.height(
                                    18.dp
                                )
                            )


                            Text(

                                "Recommended action",

                                style =
                                    MaterialTheme
                                        .typography
                                        .titleMedium,

                                fontWeight =
                                    FontWeight.Bold,
                            )


                            Spacer(
                                Modifier.height(
                                    6.dp
                                )
                            )


                            Surface(

                                shape =
                                    RoundedCornerShape(
                                        12.dp
                                    ),

                                color =
                                    recommendedActionColor(
                                        call.riskLevel
                                    ),
                            ) {


                                Text(

                                    formatRecommendedAction(
                                        call.recommendedAction
                                    ),

                                    modifier =
                                        Modifier.padding(
                                            horizontal =
                                                14.dp,

                                            vertical =
                                                10.dp,
                                        ),

                                    fontWeight =
                                        FontWeight.Bold,
                                )
                            }


                            Spacer(
                                Modifier.height(
                                    20.dp
                                )
                            )


                            Text(

                                "Evidence",

                                style =
                                    MaterialTheme
                                        .typography
                                        .titleMedium,

                                fontWeight =
                                    FontWeight.Bold,
                            )


                            Spacer(
                                Modifier.height(
                                    8.dp
                                )
                            )


                            if (
                                call.evidence.isEmpty()
                            ) {


                                Surface(

                                    color =
                                        MaterialTheme
                                            .colorScheme
                                            .surfaceVariant,

                                    shape =
                                        RoundedCornerShape(
                                            14.dp
                                        ),

                                    modifier =
                                        Modifier.fillMaxWidth(),
                                ) {


                                    Text(

                                        "No scam indicators were detected in the transcript.",

                                        modifier =
                                            Modifier.padding(
                                                14.dp
                                            ),

                                        color =
                                            MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                    )
                                }


                            } else {


                                Column(

                                    verticalArrangement =
                                        Arrangement.spacedBy(
                                            10.dp
                                        ),
                                ) {


                                    call.evidence.forEach {
                                            evidence ->


                                        EvidenceCard(
                                            evidence
                                        )
                                    }
                                }
                            }


                            Spacer(
                                Modifier.height(
                                    22.dp
                                )
                            )


                            HorizontalDivider()


                            Spacer(
                                Modifier.height(
                                    18.dp
                                )
                            )


                            Text(

                                "Full transcript",

                                style =
                                    MaterialTheme
                                        .typography
                                        .titleMedium,

                                fontWeight =
                                    FontWeight.Bold,
                            )


                            Spacer(
                                Modifier.height(
                                    8.dp
                                )
                            )


                            Surface(

                                color =
                                    MaterialTheme
                                        .colorScheme
                                        .surfaceVariant,

                                shape =
                                    RoundedCornerShape(
                                        14.dp
                                    ),

                                modifier =
                                    Modifier.fillMaxWidth(),
                            ) {


                                Text(

                                    call.transcript,

                                    modifier =
                                        Modifier.padding(
                                            14.dp
                                        ),

                                    color =
                                        MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant,

                                    lineHeight =
                                        21.sp,
                                )
                            }


                            if (
                                call.analysisModel.isNotBlank()
                            ) {


                                Spacer(
                                    Modifier.height(
                                        14.dp
                                    )
                                )


                                Text(

                                    "Detector: ${call.analysisModel}",

                                    style =
                                        MaterialTheme
                                            .typography
                                            .labelSmall,

                                    color =
                                        MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant,
                                )
                            }


                            Spacer(
                                Modifier.height(
                                    18.dp
                                )
                            )


                            FilledTonalButton(

                                onClick =
                                    onAnalyze,

                                modifier =
                                    Modifier.fillMaxWidth(),
                            ) {


                                Text(
                                    "Analyze again"
                                )
                            }
                        }


                        // =================================================
                        // FAILED
                        // =================================================

                        AnalysisStatus.FAILED -> {


                            Row(

                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {


                                Icon(

                                    Icons.Default.Warning,

                                    contentDescription =
                                        null,

                                    tint =
                                        MaterialTheme
                                            .colorScheme
                                            .error,
                                )


                                Spacer(
                                    Modifier.width(
                                        10.dp
                                    )
                                )


                                Text(

                                    "Analysis needs attention",

                                    fontWeight =
                                        FontWeight.Bold,

                                    color =
                                        MaterialTheme
                                            .colorScheme
                                            .error,
                                )
                            }


                            Spacer(
                                Modifier.height(
                                    12.dp
                                )
                            )


                            Text(

                                call.analysisError
                                    ?: "On-device analysis failed.",

                                color =
                                    MaterialTheme
                                        .colorScheme
                                        .error,
                            )


                            Spacer(
                                Modifier.height(
                                    16.dp
                                )
                            )


                            Button(

                                onClick =
                                    onAnalyze,

                                modifier =
                                    Modifier.fillMaxWidth(),
                            ) {


                                Text(
                                    "Try again"
                                )
                            }
                        }
                    }
                }
            }
        }


        item {

            PrivacyNotice()
        }
    }
}


// =====================================================================
// ANALYSIS RESULT HEADER
// =====================================================================

@Composable
private fun AnalysisResultHeader(
    call: CallRecord,
) {


    val headline =
        when (
            call.riskLevel
        ) {

            RiskLevel.HIGH ->
                "High-risk call"

            RiskLevel.MEDIUM ->
                "Suspicious call"

            RiskLevel.LOW ->
                "Low-risk call"

            RiskLevel.NOT_ANALYZED ->
                "Analysis complete"
        }


    val riskColor =
        when (
            call.riskLevel
        ) {

            RiskLevel.HIGH ->
                DangerRed

            RiskLevel.MEDIUM ->
                WarningAmber

            RiskLevel.LOW ->
                SuccessGreen

            RiskLevel.NOT_ANALYZED ->
                MaterialTheme
                    .colorScheme
                    .onSurfaceVariant
        }


    Column {


        Row(

            verticalAlignment =
                Alignment.CenterVertically,
        ) {


            RiskPill(
                call.riskLevel
            )


            Spacer(
                Modifier.width(
                    10.dp
                )
            )


            Text(

                headline,

                style =
                    MaterialTheme
                        .typography
                        .titleLarge,

                fontWeight =
                    FontWeight.Bold,

                color =
                    riskColor,
            )
        }


        Spacer(
            Modifier.height(
                12.dp
            )
        )


        Text(

            "Scam score",

            style =
                MaterialTheme
                    .typography
                    .labelLarge,

            color =
                MaterialTheme
                    .colorScheme
                    .onSurfaceVariant,
        )


        Text(

            formatScamScore(
                call.scamScore
            ),

            style =
                MaterialTheme
                    .typography
                    .headlineMedium,

            fontWeight =
                FontWeight.Bold,

            color =
                riskColor,
        )
    }
}


// =====================================================================
// EVIDENCE CARD
// =====================================================================

@Composable
private fun EvidenceCard(
    evidence: AnalysisEvidence,
) {


    ElevatedCard(

        modifier =
            Modifier.fillMaxWidth(),

        colors =
            CardDefaults
                .elevatedCardColors(

                    containerColor =
                        MaterialTheme
                            .colorScheme
                            .surfaceVariant,
                ),
    ) {


        Column(

            modifier =
                Modifier.padding(
                    14.dp
                ),
        ) {


            Text(

                "${formatEvidenceTime(evidence.startSec)} – " +
                    formatEvidenceTime(
                        evidence.endSec
                    ),

                style =
                    MaterialTheme
                        .typography
                        .labelMedium,

                color =
                    MaterialTheme
                        .colorScheme
                        .primary,

                fontWeight =
                    FontWeight.Bold,
            )


            Spacer(
                Modifier.height(
                    5.dp
                )
            )


            Text(

                evidence.indicator,

                fontWeight =
                    FontWeight.SemiBold,
            )


            if (
                evidence.transcriptQuote
                    .isNotBlank()
            ) {


                Spacer(
                    Modifier.height(
                        7.dp
                    )
                )


                Text(

                    "\"${evidence.transcriptQuote.trim()}\"",

                    color =
                        MaterialTheme
                            .colorScheme
                            .onSurfaceVariant,

                    lineHeight =
                        20.sp,
                )
            }


            Spacer(
                Modifier.height(
                    6.dp
                )
            )


            Text(

                "Confidence ${formatScamScore(evidence.confidence)}",

                style =
                    MaterialTheme
                        .typography
                        .labelSmall,

                color =
                    MaterialTheme
                        .colorScheme
                        .onSurfaceVariant,
            )
        }
    }
}


// =====================================================================
// SETTINGS
// =====================================================================

@Composable
private fun SettingsScreen(

    lastScreeningEvent:
        ScreeningEvent?,
) {


    val context =
        LocalContext.current


    val roleManager =
        remember {

            context.getSystemService(
                Context.ROLE_SERVICE
            ) as RoleManager
        }


    var roleRefresh by
        remember {

            mutableIntStateOf(
                0
            )
        }


    val roleLauncher =
        rememberLauncherForActivityResult(

            ActivityResultContracts
                .StartActivityForResult(),

        ) {

            roleRefresh++
        }


    val roleAvailable =
        remember(
            roleRefresh
        ) {

            roleManager
                .isRoleAvailable(
                    RoleManager
                        .ROLE_CALL_SCREENING
                )
        }


    val roleHeld =
        remember(
            roleRefresh
        ) {

            roleManager
                .isRoleHeld(
                    RoleManager
                        .ROLE_CALL_SCREENING
                )
        }


    LazyColumn(

        modifier =
            Modifier.fillMaxSize(),

        contentPadding =
            PaddingValues(
                20.dp
            ),

        verticalArrangement =
            Arrangement.spacedBy(
                16.dp
            ),
    ) {


        item {


            SectionTitle(

                "Test device",

                "University demonstration target",
            )


            Spacer(
                Modifier.height(
                    10.dp
                )
            )


            ElevatedCard(

                modifier =
                    Modifier.fillMaxWidth(),
            ) {


                Column(

                    Modifier.padding(
                        18.dp
                    )
                ) {


                    DetailRow(
                        "Phone",
                        "Samsung Galaxy S23 FE",
                    )


                    DetailRow(
                        "App target",
                        "Android 16 (API 36)",
                    )


                    DetailRow(
                        "Minimum",
                        "Android 10 (API 29)",
                    )


                    DetailRow(
                        "Speech model",
                        "Whisper Base",
                    )


                    DetailRow(
                        "Scam detector",
                        "VoiceShield rules v1.1",
                    )
                }
            }
        }


        item {


            SectionTitle(

                "Call-screening spike",

                "Metadata only — never conversation audio",
            )


            Spacer(
                Modifier.height(
                    10.dp
                )
            )


            ElevatedCard(

                modifier =
                    Modifier.fillMaxWidth(),
            ) {


                Column(

                    Modifier.padding(
                        18.dp
                    )
                ) {


                    Text(

                        if (
                            roleHeld
                        ) {

                            "VoiceShield is the current call-screening app."

                        } else {

                            "Call-screening role is not enabled."
                        },

                        fontWeight =
                            FontWeight.SemiBold,
                    )


                    Spacer(
                        Modifier.height(
                            8.dp
                        )
                    )


                    Text(

                        "The Android call-screening role provides metadata, not the actual call conversation.",

                        color =
                            MaterialTheme
                                .colorScheme
                                .onSurfaceVariant,
                    )


                    if (
                        lastScreeningEvent !=
                        null
                    ) {


                        Spacer(
                            Modifier.height(
                                12.dp
                            )
                        )


                        Text(

                            "Last event: " +
                                lastScreeningEvent
                                    .direction
                                    .name
                                    .lowercase()
                                    .replaceFirstChar(
                                        Char::uppercase
                                    ) +
                                " • " +
                                formatDateTime(
                                    lastScreeningEvent
                                        .occurredAtEpochMs
                                ),

                            style =
                                MaterialTheme
                                    .typography
                                    .bodySmall,

                            color =
                                MaterialTheme
                                    .colorScheme
                                    .secondary,
                        )
                    }


                    Spacer(
                        Modifier.height(
                            14.dp
                        )
                    )


                    FilledTonalButton(

                        enabled =
                            roleAvailable &&
                                !roleHeld,

                        onClick = {


                            roleLauncher.launch(

                                roleManager
                                    .createRequestRoleIntent(

                                        RoleManager
                                            .ROLE_CALL_SCREENING
                                    )
                            )
                        },
                    ) {


                        Text(

                            when {

                                !roleAvailable ->
                                    "Role unavailable"

                                roleHeld ->
                                    "Role enabled"

                                else ->
                                    "Enable test role"
                            },
                        )
                    }
                }
            }
        }


        item {

            PrivacyNotice()
        }


        item {


            ElevatedCard(

                modifier =
                    Modifier.fillMaxWidth(),
            ) {


                Column(

                    Modifier.padding(
                        18.dp
                    )
                ) {


                    Text(

                        "On-device VoiceShield build",

                        fontWeight =
                            FontWeight.Bold,
                    )


                    Text(

                        "Whisper Base • voiceshield-rules-v1.1",

                        style =
                            MaterialTheme
                                .typography
                                .bodySmall,

                        color =
                            MaterialTheme
                                .colorScheme
                                .onSurfaceVariant,
                    )
                }
            }
        }
    }
}


// =====================================================================
// PRIVACY NOTICE
// =====================================================================

@Composable
private fun PrivacyNotice() {


    ElevatedCard(

        modifier =
            Modifier.fillMaxWidth(),

        colors =
            CardDefaults
                .elevatedCardColors(

                    containerColor =
                        MaterialTheme
                            .colorScheme
                            .secondaryContainer,
                ),
    ) {


        Row(

            Modifier.padding(
                18.dp
            ),

            verticalAlignment =
                Alignment.Top,
        ) {


            Icon(

                Icons.Default.Security,

                contentDescription =
                    null,
            )


            Spacer(
                Modifier.width(
                    12.dp
                )
            )


            Column {


                Text(

                    "Private by design",

                    fontWeight =
                        FontWeight.Bold,
                )


                Spacer(
                    Modifier.height(
                        4.dp
                    )
                )


                Text(

                    "Recordings and audio stay in VoiceShield's private app storage. Whisper and the rule-based detector run directly on the phone. When Gemma is available, only the transcript is sent to the local VoiceShield analysis server.",

                    color =
                        MaterialTheme
                            .colorScheme
                            .onSecondaryContainer,

                    lineHeight =
                        20.sp,
                )
            }
        }
    }
}


// =====================================================================
// SMALL UI HELPERS
// =====================================================================

@Composable
private fun CaptureRouteRow(

    icon: ImageVector,

    iconColor: Color,

    title: String,

    detail: String,
) {


    Row(

        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    vertical =
                        15.dp
                ),

        verticalAlignment =
            Alignment.CenterVertically,
    ) {


        Icon(

            icon,

            contentDescription =
                null,

            tint =
                iconColor,
        )


        Spacer(
            Modifier.width(
                12.dp
            )
        )


        Column {


            Text(

                title,

                fontWeight =
                    FontWeight.SemiBold,
            )


            Text(

                detail,

                style =
                    MaterialTheme
                        .typography
                        .bodySmall,

                color =
                    MaterialTheme
                        .colorScheme
                        .onSurfaceVariant,
            )
        }
    }
}


@Composable
private fun NumberedStep(

    number: String,

    text: String,
) {


    Row(

        verticalAlignment =
            Alignment.Top,
    ) {


        Surface(

            shape =
                RoundedCornerShape(
                    50
                ),

            color =
                MaterialTheme
                    .colorScheme
                    .primary,

            contentColor =
                MaterialTheme
                    .colorScheme
                    .onPrimary,
        ) {


            Box(

                Modifier.size(
                    28.dp
                ),

                contentAlignment =
                    Alignment.Center,
            ) {


                Text(

                    number,

                    fontWeight =
                        FontWeight.Bold,

                    style =
                        MaterialTheme
                            .typography
                            .labelLarge,
                )
            }
        }


        Spacer(
            Modifier.width(
                12.dp
            )
        )


        Text(

            text,

            modifier =
                Modifier.weight(
                    1f
                ),

            lineHeight =
                21.sp,
        )
    }
}


@Composable
private fun SectionTitle(

    title: String,

    subtitle: String,
) {


    Column {


        Text(

            title,

            style =
                MaterialTheme
                    .typography
                    .titleLarge,

            fontWeight =
                FontWeight.Bold,
        )


        Text(

            subtitle,

            style =
                MaterialTheme
                    .typography
                    .bodySmall,

            color =
                MaterialTheme
                    .colorScheme
                    .onSurfaceVariant,
        )
    }
}


@Composable
private fun DetailRow(

    label: String,

    value: String,
) {


    Row(

        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    vertical =
                        6.dp
                ),

        horizontalArrangement =
            Arrangement.SpaceBetween,
    ) {


        Text(

            label,

            color =
                MaterialTheme
                    .colorScheme
                    .onSurfaceVariant,
        )


        Spacer(
            Modifier.width(
                16.dp
            )
        )


        Text(

            value,

            fontWeight =
                FontWeight.Medium,
        )
    }
}


// =====================================================================
// RISK PILL
// =====================================================================

@Composable
private fun RiskPill(
    riskLevel: RiskLevel,
) {


    val (
        label,
        background,
        foreground,
    ) =
        when (
            riskLevel
        ) {


            RiskLevel.LOW ->

                Triple(

                    "LOW",

                    SuccessGreen.copy(
                        alpha =
                            0.14f
                    ),

                    SuccessGreen,
                )


            RiskLevel.MEDIUM ->

                Triple(

                    "MEDIUM",

                    WarningAmber.copy(
                        alpha =
                            0.18f
                    ),

                    Color(
                        0xFF9A5600
                    ),
                )


            RiskLevel.HIGH ->

                Triple(

                    "HIGH",

                    DangerRed.copy(
                        alpha =
                            0.14f
                    ),

                    DangerRed,
                )


            RiskLevel.NOT_ANALYZED ->

                Triple(

                    "PENDING",

                    MaterialTheme
                        .colorScheme
                        .surfaceVariant,

                    MaterialTheme
                        .colorScheme
                        .onSurfaceVariant,
                )
        }


    Surface(

        shape =
            RoundedCornerShape(
                50
            ),

        color =
            background,

        contentColor =
            foreground,
    ) {


        Text(

            label,

            modifier =
                Modifier.padding(

                    horizontal =
                        10.dp,

                    vertical =
                        5.dp,
                ),

            style =
                MaterialTheme
                    .typography
                    .labelSmall,

            fontWeight =
                FontWeight.Bold,
        )
    }
}


// =====================================================================
// HELPERS
// =====================================================================

private fun recommendedActionColor(
    riskLevel: RiskLevel,
): Color =
    when (
        riskLevel
    ) {

        RiskLevel.HIGH ->
            DangerRed.copy(
                alpha =
                    0.12f
            )

        RiskLevel.MEDIUM ->
            WarningAmber.copy(
                alpha =
                    0.16f
            )

        RiskLevel.LOW ->
            SuccessGreen.copy(
                alpha =
                    0.12f
            )

        RiskLevel.NOT_ANALYZED ->
            Color.Transparent
    }


private fun formatRecommendedAction(
    action: String,
): String {

    if (
        action.isBlank()
    ) {

        return "No recommendation"
    }


    return action

        .lowercase()

        .replace(
            "_",
            " ",
        )

        .replaceFirstChar(
            Char::uppercase
        )
}


private fun formatScamScore(
    score: Double,
): String {

    val percent =
        (
            score.coerceIn(
                0.0,
                1.0,
            ) *
                100.0
            )
            .toInt()


    return "$percent%"
}


private fun formatEvidenceTime(
    seconds: Double,
): String {


    val safeSeconds =
        seconds
            .coerceAtLeast(
                0.0
            )
            .toInt()


    val minutes =
        safeSeconds /
            60


    val remainingSeconds =
        safeSeconds %
            60


    return String.format(

        Locale.US,

        "%02d:%02d",

        minutes,

        remainingSeconds,
    )
}


private fun captureLabel(
    method: CaptureMethod,
): String =
    when (
        method
    ) {

        CaptureMethod.DOCUMENT_PICKER ->
            "Imported with Android file picker"

        CaptureMethod.SHARED_FROM_PHONE ->
            "Shared from another app"

        CaptureMethod.OEM_SUPPORTED ->
            "OEM-supported capture"

        CaptureMethod.CONTROLLED_VOIP ->
            "Controlled VoIP demo"
    }


// =====================================================================
// FORMATTERS
// =====================================================================

private fun formatDuration(
    durationMs: Long,
): String {


    if (
        durationMs <= 0L
    ) {

        return "Duration unavailable"
    }


    val totalSeconds =
        durationMs /
            1_000L


    val hours =
        totalSeconds /
            3_600L


    val minutes =
        (
            totalSeconds %
                3_600L
            ) /
            60L


    val seconds =
        totalSeconds %
            60L


    return if (
        hours > 0
    ) {


        "%d:%02d:%02d".format(
            hours,
            minutes,
            seconds,
        )


    } else {


        "%d:%02d".format(
            minutes,
            seconds,
        )
    }
}


private fun formatBytes(
    bytes: Long,
): String {


    if (
        bytes < 1_024L
    ) {

        return "$bytes B"
    }


    val units =
        arrayOf(
            "KB",
            "MB",
            "GB",
        )


    var value =
        bytes.toDouble()


    var unitIndex =
        -1


    do {

        value /=
            1_024.0

        unitIndex++

    } while (
        value >= 1_024.0 &&
        unitIndex <
        units.lastIndex
    )


    return String.format(

        Locale.US,

        "%.1f %s",

        value,

        units[
            unitIndex
        ],
    )
}


private val dateFormatter =
    DateTimeFormatter.ofPattern(

        "d MMM yyyy",

        Locale.getDefault(),
    )


private val dateTimeFormatter =
    DateTimeFormatter.ofPattern(

        "d MMM yyyy, HH:mm",

        Locale.getDefault(),
    )


private fun formatDate(
    epochMs: Long,
): String =
    Instant
        .ofEpochMilli(
            epochMs
        )
        .atZone(
            ZoneId.systemDefault()
        )
        .format(
            dateFormatter
        )


private fun formatDateTime(
    epochMs: Long,
): String =
    Instant
        .ofEpochMilli(
            epochMs
        )
        .atZone(
            ZoneId.systemDefault()
        )
        .format(
            dateTimeFormatter
        )

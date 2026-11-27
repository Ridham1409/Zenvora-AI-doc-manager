package com.zenvora.app.presentation.reminders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraGlassButton
import com.zenvora.app.core.designsystem.component.ZenvoraGradientButton
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.reminder.DocumentExpiryReminderScheduler
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class ReminderPurposeOption(
    val code: String,
    val label: String,
    val defaultTitle: String
)

private val REMINDER_PURPOSE_OPTIONS = listOf(
    ReminderPurposeOption("DRIVING_LICENSE", "Driving License", "Driving License Renewal"),
    ReminderPurposeOption("PASSPORT", "Passport", "Passport Expiry"),
    ReminderPurposeOption("PUC", "PUC Certificate", "Vehicle PUC Renewal"),
    ReminderPurposeOption("INSURANCE", "Insurance", "Insurance Policy Renewal"),
    ReminderPurposeOption("VISA", "Visa", "Visa Validity"),
    ReminderPurposeOption("EXAM_DEADLINE", "Exam / Form", "Exam Form Deadline"),
    ReminderPurposeOption("BUSINESS_DOC", "Business / Tax", "GST / Business Compliance"),
    ReminderPurposeOption("CUSTOM", "Custom", "")
)

private enum class RemindersPageMode {
    LIST,
    CREATE,
    AI_ANALYZED
}

@Composable
fun RemindersScreen(
    onNavigateBack: () -> Unit,
    onOpenDocument: (String) -> Unit,
    viewModel: RemindersViewModel = hiltViewModel()
) {
    val reminders by viewModel.reminders.collectAsState()
    val isAnalyzingDocs by viewModel.isAnalyzingDocs.collectAsState()
    val scanProgressText by viewModel.scanProgressText.collectAsState()
    val detectedExpiringDocs by viewModel.detectedExpiringDocs.collectAsState()
    val colors = ZenvoraTheme.colors
    val context = LocalContext.current

    var pageMode by remember { mutableStateOf(RemindersPageMode.LIST) }

    BackHandler(enabled = pageMode != RemindersPageMode.LIST) {
        pageMode = RemindersPageMode.LIST
    }

    ZenvoraBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (pageMode) {
                RemindersPageMode.LIST -> {
                    // Top Glass Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZenvoraCard(
                                shape = CircleShape,
                                onClick = onNavigateBack,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "My Reminders",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${reminders.size} active expiry alert(s)",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        ZenvoraGlassButton(
                            text = "Create",
                            leadingIcon = Icons.Default.Add,
                            height = 38.dp,
                            onClick = { pageMode = RemindersPageMode.CREATE }
                        )
                    }

                    // Prominent AI Analyze Expiring Docs Banner Button
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PrimaryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .bouncyClick(scaleDown = 0.97f, enabled = !isAnalyzingDocs) {
                                viewModel.analyzeExpiringDocuments {
                                    pageMode = RemindersPageMode.AI_ANALYZED
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isAnalyzingDocs) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = PrimaryAccent
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (scanProgressText.isNotBlank()) scanProgressText else "AI is scanning documents for expiry dates...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Analyze Which Documents Are Expiring (AI)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryAccent
                                )
                            }
                        }
                    }

                    if (reminders.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Text(
                                        text = "No Active Expiry Reminders",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Tap the AI analyzer above to automatically find expiring documents from your library, or create a manual expiry reminder.",
                                        fontSize = 13.sp,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 19.sp
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    ZenvoraGradientButton(
                                        text = "Create Expiry Reminder",
                                        leadingIcon = Icons.Default.Add,
                                        onClick = { pageMode = RemindersPageMode.CREATE },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(reminders, key = { it.id }) { reminder ->
                                ReminderCardItem(
                                    reminder = reminder,
                                    onOpenDocument = {
                                        val docId = reminder.documentId
                                        if (!docId.isNullOrBlank()) {
                                            onOpenDocument(docId)
                                        }
                                    },
                                    onTogglePin = { viewModel.togglePinToHome(reminder) },
                                    onDelete = { viewModel.deleteReminder(context, reminder.id) }
                                )
                            }
                        }
                    }
                }

                RemindersPageMode.CREATE -> {
                    CreateReminderFullPage(
                        onBack = { pageMode = RemindersPageMode.LIST },
                        onSave = { title, type, expiryMs ->
                            viewModel.createReminder(
                                context = context,
                                title = title,
                                reminderType = type,
                                expiryTimestamp = expiryMs,
                                documentId = null
                            )
                            pageMode = RemindersPageMode.LIST
                        }
                    )
                }

                RemindersPageMode.AI_ANALYZED -> {
                    AiDetectedExpiringListPage(
                        detectedDocs = detectedExpiringDocs,
                        onBack = { pageMode = RemindersPageMode.LIST },
                        onToggleSelect = { viewModel.toggleDetectedSelection(it) },
                        onChangeDate = { docId, newDateMs -> viewModel.updateDetectedDate(docId, newDateMs) },
                        onConfirmAll = {
                            viewModel.confirmAndScheduleDetected(context) {
                                pageMode = RemindersPageMode.LIST
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CreateReminderFullPage(
    onBack: () -> Unit,
    onSave: (title: String, reminderType: String, expiryTimestamp: Long) -> Unit
) {
    val colors = ZenvoraTheme.colors
    var selectedPurpose by remember { mutableStateOf(REMINDER_PURPOSE_OPTIONS.first()) }
    var title by remember { mutableStateOf(REMINDER_PURPOSE_OPTIONS.first().defaultTitle) }

    val defaultFutureMs = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 30)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
    }
    var selectedDateMs by remember { mutableLongStateOf(defaultFutureMs) }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZenvoraCard(shape = CircleShape, onClick = onBack, modifier = Modifier.size(42.dp)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "New Expiry Reminder",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Select purpose and target expiry date",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "What is this reminder for?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        REMINDER_PURPOSE_OPTIONS.forEach { option ->
                            val isSelected = selectedPurpose.code == option.code
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) PrimaryAccent else colors.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (isSelected) PrimaryAccent else colors.border),
                                modifier = Modifier.bouncyClick(scaleDown = 0.94f) {
                                    selectedPurpose = option
                                    if (option.defaultTitle.isNotBlank()) {
                                        title = option.defaultTitle
                                    }
                                }
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Reminder Title / Purpose") },
                        placeholder = { Text("e.g. Driving License or Passport Renewal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Text(
                        text = "Expiry / Target Date",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick { showDatePicker = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = dateFormatter.format(Date(selectedDateMs)),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }
                            Text(
                                text = "Change Date",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryAccent
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ZenvoraGradientButton(
            text = "Save Reminder",
            enabled = title.isNotBlank(),
            onClick = { onSave(title.trim(), selectedPurpose.code, selectedDateMs) },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc ->
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = pickedUtc
                                set(Calendar.HOUR_OF_DAY, 9)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                            }
                            selectedDateMs = cal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Set Date", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiDetectedExpiringListPage(
    detectedDocs: List<DetectedExpiringDoc>,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onChangeDate: (String, Long) -> Unit,
    onConfirmAll: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var editingDoc by remember { mutableStateOf<DetectedExpiringDoc?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZenvoraCard(shape = CircleShape, onClick = onBack, modifier = Modifier.size(42.dp)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "AI Detected Expiries",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "${detectedDocs.size} document(s) found with expiry date",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (detectedDocs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No Expiry Dates Found in OCR",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "None of your scanned or imported documents currently contain a readable expiry date. You can create a reminder manually anytime.",
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(detectedDocs, key = { it.documentId }) { item ->
                    ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (item.isSelected) PrimaryAccent else Color.Transparent)
                                    .border(
                                        1.4.dp,
                                        if (item.isSelected) PrimaryAccent else colors.textSecondary.copy(alpha = 0.5f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .bouncyClick { onToggleSelect(item.documentId) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = item.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.reminderType.replace("_", " ")} • Detected: ${dateFormatter.format(Date(item.expiryTimestamp))}",
                                    fontSize = 12.sp,
                                    color = if (item.alreadyHasReminder) Color(0xFF10B981) else colors.textSecondary
                                )
                                if (item.alreadyHasReminder) {
                                    Text(
                                        text = "Already scheduled (select to update)",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PrimaryAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.bouncyClick { editingDoc = item }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Date",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Edit Date",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val selectedCount = detectedDocs.count { it.isSelected }
            ZenvoraGradientButton(
                text = "Confirm & Set $selectedCount Reminder(s)",
                enabled = selectedCount > 0,
                onClick = onConfirmAll,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    editingDoc?.let { target ->
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = target.expiryTimestamp)
        DatePickerDialog(
            onDismissRequest = { editingDoc = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { pickedUtc ->
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = pickedUtc
                                set(Calendar.HOUR_OF_DAY, 9)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                            }
                            onChangeDate(target.documentId, cal.timeInMillis)
                        }
                        editingDoc = null
                    }
                ) {
                    Text("Update Date", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDoc = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ReminderCardItem(
    reminder: DocumentReminderEntity,
    onOpenDocument: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val now = System.currentTimeMillis()
    val diffMs = reminder.expiryTimestamp - now
    val daysLeft = TimeUnit.MILLISECONDS.toDays(diffMs)

    val (statusLabel, statusColor) = when {
        diffMs < 0L -> "Expired" to Color(0xFFEF4444)
        daysLeft == 0L -> "Expires Today" to Color(0xFFEF4444)
        daysLeft <= 3L -> "Expires in $daysLeft day(s)" to Color(0xFFEF4444)
        daysLeft <= 7L -> "Expires in $daysLeft days" to Color(0xFFF59E0B)
        else -> "$daysLeft days left" to Color(0xFF10B981)
    }

    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(reminder.expiryTimestamp))
    val scheduledCount = remember(reminder) {
        DocumentExpiryReminderScheduler.buildScheduledCheckpoints(reminder)
            .count { it.status == "scheduled" }
    }

    ZenvoraCard(
        onClick = onOpenDocument,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = reminder.documentTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(statusColor.copy(alpha = 0.15f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = statusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }

                        Text(
                            text = "${reminder.reminderType.replace("_", " ")} • $dateStr",
                            fontSize = 11.5.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (scheduledCount > 0) "$scheduledCount upcoming alerts active" else "Final alert window",
                            fontSize = 11.sp,
                            color = PrimaryAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .bouncyClick(scaleDown = 0.85f, onClick = onTogglePin),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (reminder.isPinnedToHome) "Unpin from Home" else "Pin to Home",
                        tint = if (reminder.isPinnedToHome) PrimaryAccent else colors.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .bouncyClick(scaleDown = 0.85f, onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Reminder",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

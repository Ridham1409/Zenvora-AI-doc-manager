package com.zenvora.app.presentation.home

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.component.ZenvoraGlassButton
import com.zenvora.app.core.designsystem.component.ZenvoraGradientButton
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.reminder.DocumentExpiryEntryPoint
import com.zenvora.app.data.ai.SavedChecklist
import com.zenvora.app.data.ai.SavedChecklistItem
import com.zenvora.app.data.ai.SavedChecklistManager
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ChecklistGoalPreset(
    val group: String,
    val label: String,
    val query: String
)

private val CHECKLIST_GOAL_PRESETS = listOf(
    ChecklistGoalPreset("ID & Travel", "Driving License", "Driving Licence Application"),
    ChecklistGoalPreset("ID & Travel", "Passport", "Passport Application"),
    ChecklistGoalPreset("ID & Travel", "Visa", "Visa Application"),
    ChecklistGoalPreset("Exams & Education", "UPSC", "UPSC Civil Services Exam"),
    ChecklistGoalPreset("Exams & Education", "HSC (12th)", "HSC 12th Board Documents"),
    ChecklistGoalPreset("Exams & Education", "SSC (10th)", "SSC 10th Board Documents"),
    ChecklistGoalPreset("Exams & Education", "JEE", "JEE Main Advanced Application"),
    ChecklistGoalPreset("Exams & Education", "NEET", "NEET UG Application"),
    ChecklistGoalPreset("Business & Tax", "GST Registration", "GST Registration"),
    ChecklistGoalPreset("Business & Tax", "ITR Filing", "ITR Income Tax Return Filing"),
    ChecklistGoalPreset("Business & Tax", "MSME / Udyam", "MSME Udyam Registration"),
    ChecklistGoalPreset("Business & Tax", "Shop Act (Gumasta)", "Gumastadhara Shop Act"),
    ChecklistGoalPreset("Business & Tax", "Company (Pvt Ltd)", "Private Limited Company Incorporation"),
    ChecklistGoalPreset("Business & Tax", "FSSAI License", "FSSAI Food Safety License")
)

private val COMMON_MANUAL_DOC_CHIPS = listOf(
    "Aadhaar Card",
    "PAN Card",
    "10th Marksheet (SSC)",
    "12th Marksheet (HSC)",
    "Degree Certificate",
    "Driving License",
    "Passport",
    "Passport Size Photo",
    "Scanned Signature",
    "Birth Certificate",
    "Bank Statement",
    "Caste / EWS Certificate",
    "Income Certificate",
    "GST Certificate",
    "Electricity Bill"
)

private enum class ChecklistDialogView {
    LIST,
    CREATE_GOAL,
    CREATE_MANUAL
}

@Composable
fun ChecklistsDialog(
    checklistManager: SavedChecklistManager,
    onDismissRequest: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checklists by checklistManager.savedChecklists.collectAsState()

    val entryPoint = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DocumentExpiryEntryPoint::class.java)
    }
    val checklistEngine = remember(entryPoint) { entryPoint.checklistEngine() }
    val documentDao = remember(entryPoint) { entryPoint.documentDao() }

    val pending = checklists.filter { chk -> chk.items.any { !it.isPresent } }
    val completed = checklists.filter { chk -> chk.items.isNotEmpty() && chk.items.all { it.isPresent } }

    var selectedTabIndex by remember { mutableIntStateOf(if (pending.isNotEmpty() || checklists.isEmpty()) 0 else 1) }
    var currentView by remember { mutableStateOf(ChecklistDialogView.LIST) }

    // Creation Wizard State
    var selectedGoalLabel by remember { mutableStateOf("Driving License") }
    var customGoalInput by remember { mutableStateOf("") }
    var isGeneratingAi by remember { mutableStateOf(false) }
    var analyzingChecklistId by remember { mutableStateOf<String?>(null) }
    var libraryDocs by remember { mutableStateOf<List<DocumentEntity>>(emptyList()) }

    LaunchedEffect(currentView) {
        if (currentView == ChecklistDialogView.CREATE_MANUAL && libraryDocs.isEmpty()) {
            libraryDocs = withContext(Dispatchers.IO) { documentDao.getAllDocumentsSync() }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ZenvoraCard(
            level = ZenvoraElevationLevel.LEVEL_3,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                when (currentView) {
                    ChecklistDialogView.LIST -> {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "My Checklists",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${pending.size} pending • ${completed.size} completed",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ZenvoraGlassButton(
                                    text = "Create",
                                    leadingIcon = Icons.Default.Add,
                                    height = 36.dp,
                                    onClick = { currentView = ChecklistDialogView.CREATE_GOAL }
                                )

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .bouncyClick(onClick = onDismissRequest),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Tabs: Pending vs Completed
                        TabRow(
                            selectedTabIndex = selectedTabIndex,
                            containerColor = Color.Transparent,
                            contentColor = PrimaryAccent
                        ) {
                            Tab(
                                selected = selectedTabIndex == 0,
                                onClick = { selectedTabIndex = 0 },
                                text = {
                                    Text(
                                        "Pending (${pending.size})",
                                        fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                            Tab(
                                selected = selectedTabIndex == 1,
                                onClick = { selectedTabIndex = 1 },
                                text = {
                                    Text(
                                        "Completed (${completed.size})",
                                        fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val displayList = if (selectedTabIndex == 0) pending else completed

                        if (displayList.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryAccent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selectedTabIndex == 0) Icons.Default.Checklist else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (selectedTabIndex == 0) "No pending checklists" else "No completed checklists yet",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Create a checklist for Driving License, Passport, Visa, UPSC, HSC, SSC, JEE, NEET, or Business filings—by AI or manually.",
                                        fontSize = 12.5.sp,
                                        color = colors.textSecondary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    if (selectedTabIndex == 0) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        ZenvoraGradientButton(
                                            text = "Create New Checklist",
                                            leadingIcon = Icons.Default.Add,
                                            onClick = { currentView = ChecklistDialogView.CREATE_GOAL },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(displayList, key = { it.id }) { chk ->
                                    ChecklistCardItem(
                                        checklist = chk,
                                        isAnalyzing = analyzingChecklistId == chk.id,
                                        onToggleItem = { idx -> checklistManager.toggleItem(chk.id, idx) },
                                        onAnalyzeLibrary = {
                                            scope.launch {
                                                analyzingChecklistId = chk.id
                                                val analyzed = checklistEngine.analyzeSavedChecklistAgainstVault(chk.items)
                                                checklistManager.applyAnalyzedItems(chk.id, analyzed)
                                                analyzingChecklistId = null
                                                val matchedCount = analyzed.count { it.isPresent }
                                                Toast.makeText(
                                                    context,
                                                    "Matched $matchedCount of ${analyzed.size} documents from your library!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        onDelete = { checklistManager.deleteChecklist(chk.id) },
                                        onToggleHomePin = {
                                            checklistManager.togglePinToHome(chk.id)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        ZenvoraGradientButton(
                            text = "Done",
                            onClick = onDismissRequest,
                            modifier = Modifier.fillMaxWidth(),
                            height = 46.dp
                        )
                    }

                    ChecklistDialogView.CREATE_GOAL -> {
                        CreateChecklistGoalStep(
                            selectedGoalLabel = selectedGoalLabel,
                            customGoalInput = customGoalInput,
                            isGeneratingAi = isGeneratingAi,
                            onSelectGoal = { label ->
                                selectedGoalLabel = label
                                customGoalInput = ""
                            },
                            onCustomGoalChange = { customGoalInput = it },
                            onBack = { currentView = ChecklistDialogView.LIST },
                            onChooseManual = { currentView = ChecklistDialogView.CREATE_MANUAL },
                            onChooseAi = {
                                val targetGoal = customGoalInput.trim().ifBlank { selectedGoalLabel }
                                scope.launch {
                                    isGeneratingAi = true
                                    val proposal = checklistEngine.generateAiChecklist(targetGoal)
                                    val saved = checklistManager.saveChecklistFromProposal(proposal)
                                    isGeneratingAi = false
                                    selectedTabIndex = 0
                                    currentView = ChecklistDialogView.LIST
                                    val matchedCount = saved.items.count { it.isPresent }
                                    Toast.makeText(
                                        context,
                                        "Created '${saved.title}' ($matchedCount/${saved.items.size} already in library)",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        )
                    }

                    ChecklistDialogView.CREATE_MANUAL -> {
                        val goalName = customGoalInput.trim().ifBlank { selectedGoalLabel }
                        CreateManualChecklistStep(
                            goalTitle = goalName,
                            libraryDocs = libraryDocs,
                            onBack = { currentView = ChecklistDialogView.CREATE_GOAL },
                            onSave = { items ->
                                checklistManager.createChecklist(
                                    title = goalName,
                                    purpose = goalName,
                                    items = items
                                )
                                selectedTabIndex = 0
                                currentView = ChecklistDialogView.LIST
                                Toast.makeText(context, "Saved '$goalName' checklist!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateChecklistGoalStep(
    selectedGoalLabel: String,
    customGoalInput: String,
    isGeneratingAi: Boolean,
    onSelectGoal: (String) -> Unit,
    onCustomGoalChange: (String) -> Unit,
    onBack: () -> Unit,
    onChooseManual: () -> Unit,
    onChooseAi: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val groups = remember { CHECKLIST_GOAL_PRESETS.groupBy { it.group } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant.copy(alpha = 0.5f))
                    .bouncyClick(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = "Create New Checklist",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Step 1: Select what you are applying for",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            groups.forEach { (groupName, presets) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = groupName.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryAccent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val isSelected = customGoalInput.isBlank() && selectedGoalLabel == preset.label
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) PrimaryAccent else colors.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (isSelected) PrimaryAccent else colors.border),
                                modifier = Modifier.bouncyClick(scaleDown = 0.94f) {
                                    onSelectGoal(preset.label)
                                }
                            ) {
                                Text(
                                    text = preset.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customGoalInput,
                onValueChange = onCustomGoalChange,
                label = { Text("Or enter custom purpose") },
                placeholder = { Text("e.g. Home Loan, Marriage Cert, Startup India...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Step 2: How should we build the document list?",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ZenvoraGradientButton(
                text = if (isGeneratingAi) "Building AI Checklist..." else "Let AI Build & Match Documents",
                leadingIcon = if (isGeneratingAi) null else Icons.Default.AutoAwesome,
                loading = isGeneratingAi,
                enabled = !isGeneratingAi,
                onClick = onChooseAi,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )

            ZenvoraGlassButton(
                text = "Select Documents Myself (Manual)",
                leadingIcon = Icons.Default.EditNote,
                enabled = !isGeneratingAi,
                onClick = onChooseManual,
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateManualChecklistStep(
    goalTitle: String,
    libraryDocs: List<DocumentEntity>,
    onBack: () -> Unit,
    onSave: (List<SavedChecklistItem>) -> Unit
) {
    val colors = ZenvoraTheme.colors
    val selectedItems = remember { mutableStateListOf<SavedChecklistItem>() }
    var customItemInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant.copy(alpha = 0.5f))
                    .bouncyClick(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = goalTitle,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${selectedItems.size} item(s) added",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Add custom item bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customItemInput,
                onValueChange = { customItemInput = it },
                placeholder = { Text("Add custom document...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            ZenvoraGlassButton(
                text = "Add",
                enabled = customItemInput.isNotBlank(),
                height = 50.dp,
                onClick = {
                    val name = customItemInput.trim()
                    if (name.isNotEmpty() && selectedItems.none { it.name.equals(name, ignoreCase = true) }) {
                        selectedItems.add(
                            SavedChecklistItem(
                                name = name,
                                description = "Custom requirement",
                                requirementType = "MANDATORY",
                                isPresent = false
                            )
                        )
                    }
                    customItemInput = ""
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Common Documents
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "COMMON DOCUMENTS (TAP TO ADD / REMOVE)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryAccent
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    COMMON_MANUAL_DOC_CHIPS.forEach { docName ->
                        val existingIdx = selectedItems.indexOfFirst { it.name == docName }
                        val isAdded = existingIdx >= 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAdded) PrimaryAccent else colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (isAdded) PrimaryAccent else colors.border),
                            modifier = Modifier.bouncyClick(scaleDown = 0.94f) {
                                if (isAdded) {
                                    selectedItems.removeAt(existingIdx)
                                } else {
                                    selectedItems.add(
                                        SavedChecklistItem(
                                            name = docName,
                                            description = "Required document",
                                            requirementType = "MANDATORY",
                                            isPresent = false
                                        )
                                    )
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isAdded) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = docName,
                                    fontSize = 12.sp,
                                    color = if (isAdded) Color.White else colors.textPrimary,
                                    fontWeight = if (isAdded) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Pick directly from User's Vault
            if (libraryDocs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "FROM YOUR ZENVORA LIBRARY (AUTO-MARKED READY)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        libraryDocs.take(20).forEach { doc ->
                            val existingIdx = selectedItems.indexOfFirst { it.documentId == doc.id }
                            val isAdded = existingIdx >= 0
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAdded) Color(0xFF10B981) else colors.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (isAdded) Color(0xFF10B981) else colors.border),
                                modifier = Modifier.bouncyClick(scaleDown = 0.94f) {
                                    if (isAdded) {
                                        selectedItems.removeAt(existingIdx)
                                    } else {
                                        selectedItems.add(
                                            SavedChecklistItem(
                                                name = doc.displayName,
                                                description = "Already saved in your vault",
                                                requirementType = "MANDATORY",
                                                isPresent = true,
                                                documentId = doc.id,
                                                documentName = doc.displayName
                                            )
                                        )
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (isAdded) Color.White else colors.textSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = doc.displayName,
                                        fontSize = 11.5.sp,
                                        color = if (isAdded) Color.White else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        ZenvoraGradientButton(
            text = "Save Checklist (${selectedItems.size} items)",
            enabled = selectedItems.isNotEmpty(),
            onClick = { onSave(selectedItems.toList()) },
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp
        )
    }
}

@Composable
private fun ChecklistCardItem(
    checklist: SavedChecklist,
    isAnalyzing: Boolean,
    onToggleItem: (Int) -> Unit,
    onAnalyzeLibrary: () -> Unit,
    onDelete: () -> Unit,
    onToggleHomePin: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    var expanded by remember { mutableStateOf(true) }

    val total = checklist.items.size
    val ready = checklist.items.count { it.isPresent }
    val progress = if (total > 0) ready.toFloat() / total else 0f
    val isComplete = total > 0 && ready == total

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = checklist.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isComplete) "All $total documents ready ✓" else "$ready of $total documents ready",
                        fontSize = 12.sp,
                        fontWeight = if (isComplete) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isComplete) Color(0xFF10B981) else colors.textSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .bouncyClick(onClick = onToggleHomePin),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = if (checklist.isPinnedToHome) "Unpin from Home" else "Pin to Home",
                            tint = if (checklist.isPinnedToHome) PrimaryAccent else colors.textSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .bouncyClick(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .bouncyClick(onClick = { expanded = !expanded }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (isComplete) Color(0xFF10B981) else PrimaryAccent,
                trackColor = colors.border
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    checklist.items.forEachIndexed { idx, itm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .bouncyClick(scaleDown = 0.97f) { onToggleItem(idx) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (itm.isPresent) Color(0xFF10B981) else Color.Transparent)
                                    .border(
                                        width = 1.2.dp,
                                        color = if (itm.isPresent) Color(0xFF10B981) else colors.textSecondary.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (itm.isPresent) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = itm.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary
                                )
                                if (!itm.documentName.isNullOrBlank()) {
                                    Text(
                                        text = "✓ Found: ${itm.documentName}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF10B981),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Dedicated "Analyze Existing Documents" Button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(scaleDown = 0.96f, enabled = !isAnalyzing, onClick = onAnalyzeLibrary)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = PrimaryAccent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Scanning your library...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.DocumentScanner,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Analyze Which Documents I Already Have",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

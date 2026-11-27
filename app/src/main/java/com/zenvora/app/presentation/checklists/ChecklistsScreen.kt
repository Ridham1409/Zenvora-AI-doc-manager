package com.zenvora.app.presentation.checklists

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.zenvora.app.core.ai.CsvServiceSummary
import com.zenvora.app.core.ai.IndiaDocumentKnowledgeBase
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraGlassButton
import com.zenvora.app.core.designsystem.component.ZenvoraGradientButton
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.reminder.DocumentExpiryEntryPoint
import com.zenvora.app.data.ai.SavedChecklist
import com.zenvora.app.data.ai.SavedChecklistItem
import com.zenvora.app.data.local.db.entity.DocumentEntity
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MANUAL_QUICK_CHIPS = listOf(
    "Aadhaar Card",
    "PAN Card",
    "10th Marksheet (SSC)",
    "12th Marksheet (HSC)",
    "Degree Certificate",
    "Driving Licence",
    "Passport",
    "Passport Size Photo",
    "Scanned Signature",
    "Birth Certificate",
    "Bank Passbook / Statement",
    "Caste / EWS / OBC-NCL Certificate",
    "Income Certificate",
    "GST Certificate",
    "Electricity Bill"
)

private enum class ChecklistsPageMode {
    LIST,
    CREATE_GOAL,
    CREATE_MANUAL
}

@Composable
fun ChecklistsScreen(
    onNavigateBack: () -> Unit,
    onOpenDocument: (String) -> Unit = {}
) {
    val colors = ZenvoraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val entryPoint = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DocumentExpiryEntryPoint::class.java)
    }
    val checklistManager = remember(entryPoint) { entryPoint.savedChecklistManager() }
    val checklistEngine = remember(entryPoint) { entryPoint.checklistEngine() }
    val documentDao = remember(entryPoint) { entryPoint.documentDao() }
    val folderDao = remember(entryPoint) { entryPoint.folderDao() }

    val checklists by checklistManager.savedChecklists.collectAsState()
    val pending = checklists.filter { chk -> chk.items.any { !it.isPresent } }
    val completed = checklists.filter { chk -> chk.items.isNotEmpty() && chk.items.all { it.isPresent } }

    val csvServices = remember(context) { IndiaDocumentKnowledgeBase.getServicesCatalog(context) }

    var pageMode by remember { mutableStateOf(ChecklistsPageMode.LIST) }

    BackHandler(enabled = pageMode != ChecklistsPageMode.LIST) {
        pageMode = when (pageMode) {
            ChecklistsPageMode.CREATE_MANUAL -> ChecklistsPageMode.CREATE_GOAL
            ChecklistsPageMode.CREATE_GOAL -> ChecklistsPageMode.LIST
            ChecklistsPageMode.LIST -> ChecklistsPageMode.LIST
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(if (pending.isNotEmpty() || checklists.isEmpty()) 0 else 1) }

    var selectedService by remember(csvServices) { mutableStateOf(csvServices.firstOrNull()) }
    var selectedScenario by remember(selectedService) {
        mutableStateOf(selectedService?.scenarios?.firstOrNull())
    }
    var customGoalInput by remember { mutableStateOf("") }
    var isGeneratingAi by remember { mutableStateOf(false) }
    var analyzingChecklistId by remember { mutableStateOf<String?>(null) }
    var libraryDocs by remember { mutableStateOf<List<DocumentEntity>>(emptyList()) }

    val docLocationsMap by produceState(initialValue = emptyMap<String, String>(), key1 = checklists) {
        value = withContext(Dispatchers.IO) {
            try {
                val folders = folderDao.getAllFoldersSync().associateBy { it.id }
                val docs = documentDao.getAllDocumentsSync()
                docs.associate { d ->
                    val folderName = d.folderId?.let { folders[it]?.name }
                    val catName = d.categoryId
                        .replace('_', ' ')
                        .split(' ')
                        .filter { it.isNotBlank() }
                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                        .ifBlank { "My Library" }
                    val loc = if (!folderName.isNullOrBlank()) "Folder: $folderName" else "Category: $catName"
                    d.id to loc
                }
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }

    LaunchedEffect(pageMode) {
        if (pageMode == ChecklistsPageMode.CREATE_MANUAL && libraryDocs.isEmpty()) {
            libraryDocs = withContext(Dispatchers.IO) { documentDao.getAllDocumentsSync() }
        }
    }

    ZenvoraBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (pageMode) {
                ChecklistsPageMode.LIST -> {
                    // Dedicated Top Glass Header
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
                                    text = "My Checklists",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${pending.size} pending • ${completed.size} completed",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        ZenvoraGlassButton(
                            text = "Create",
                            leadingIcon = Icons.Default.Add,
                            height = 38.dp,
                            onClick = { pageMode = ChecklistsPageMode.CREATE_GOAL }
                        )
                    }

                    TabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.Transparent,
                        contentColor = PrimaryAccent,
                        modifier = Modifier.padding(horizontal = 16.dp)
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

                    Spacer(modifier = Modifier.height(10.dp))

                    val displayList = if (selectedTabIndex == 0) pending else completed

                    if (displayList.isEmpty()) {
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
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selectedTabIndex == 0) Icons.Default.Checklist else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Text(
                                        text = if (selectedTabIndex == 0) "No Pending Checklists" else "No Completed Checklists Yet",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Create indicative checklists for Passport, Driving Licence, Visa, GST, ITR, MSME, FSSAI, JEE, NEET, UPSC, SSC & HSC—with accepted examples and official-portal verification reminders.",
                                        fontSize = 13.sp,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 19.sp
                                    )
                                    if (selectedTabIndex == 0) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        ZenvoraGradientButton(
                                            text = "Create New Checklist",
                                            leadingIcon = Icons.Default.Add,
                                            onClick = { pageMode = ChecklistsPageMode.CREATE_GOAL },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    ChecklistDisclaimerBanner()
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(displayList, key = { it.id }) { chk ->
                                ChecklistPageCard(
                                    checklist = chk,
                                    isAnalyzing = analyzingChecklistId == chk.id,
                                    docLocationsMap = docLocationsMap,
                                    onToggleExpand = { checklistManager.setExpanded(chk.id, !chk.isExpanded) },
                                    onToggleItem = { idx -> checklistManager.toggleItem(chk.id, idx) },
                                    onOpenDocument = onOpenDocument,
                                    onAnalyzeThisChecklist = {
                                        scope.launch {
                                            analyzingChecklistId = chk.id
                                            val analyzed = checklistEngine.analyzeSavedChecklistAgainstVault(chk.items)
                                            checklistManager.applyAnalyzedItems(chk.id, analyzed)
                                            analyzingChecklistId = null
                                        }
                                    },
                                    onDelete = { checklistManager.deleteChecklist(chk.id) },
                                    onToggleHomePin = {
                                        checklistManager.togglePinToHome(chk.id)
                                    }
                                )
                            }
                            item(key = "disclaimer_bottom") {
                                ChecklistDisclaimerBanner()
                            }
                        }
                    }
                }

                ChecklistsPageMode.CREATE_GOAL -> {
                    CreateGoalFullPage(
                        services = csvServices,
                        selectedService = selectedService,
                        selectedScenario = selectedScenario,
                        customGoalInput = customGoalInput,
                        isGeneratingAi = isGeneratingAi,
                        onBack = { pageMode = ChecklistsPageMode.LIST },
                        onSelectService = { svc ->
                            selectedService = svc
                            selectedScenario = svc.scenarios.firstOrNull()
                            customGoalInput = ""
                        },
                        onSelectScenario = { selectedScenario = it },
                        onCustomGoalChange = { customGoalInput = it },
                        onChooseManual = { pageMode = ChecklistsPageMode.CREATE_MANUAL },
                        onChooseAiOrCsv = {
                            scope.launch {
                                isGeneratingAi = true
                                val proposal = if (customGoalInput.isNotBlank()) {
                                    checklistEngine.generateAiChecklist(customGoalInput.trim())
                                } else if (selectedService != null) {
                                    checklistEngine.generateServiceChecklist(
                                        service = selectedService!!.service,
                                        scenario = selectedScenario
                                    )
                                } else {
                                    checklistEngine.generateAiChecklist("General Application")
                                }
                                checklistManager.saveChecklistFromProposal(proposal)
                                isGeneratingAi = false
                                selectedTabIndex = 0
                                pageMode = ChecklistsPageMode.LIST
                            }
                        }
                    )
                }

                ChecklistsPageMode.CREATE_MANUAL -> {
                    val goalTitle = customGoalInput.trim().ifBlank {
                        val svc = selectedService?.shortLabel ?: "Custom Checklist"
                        if (!selectedScenario.isNullOrBlank()) "$svc ($selectedScenario)" else svc
                    }
                    CreateManualFullPage(
                        goalTitle = goalTitle,
                        libraryDocs = libraryDocs,
                        onBack = { pageMode = ChecklistsPageMode.CREATE_GOAL },
                        onSave = { items ->
                            checklistManager.createChecklist(
                                title = goalTitle,
                                purpose = goalTitle,
                                items = items
                            )
                            selectedTabIndex = 0
                            pageMode = ChecklistsPageMode.LIST
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateGoalFullPage(
    services: List<CsvServiceSummary>,
    selectedService: CsvServiceSummary?,
    selectedScenario: String?,
    customGoalInput: String,
    isGeneratingAi: Boolean,
    onBack: () -> Unit,
    onSelectService: (CsvServiceSummary) -> Unit,
    onSelectScenario: (String) -> Unit,
    onCustomGoalChange: (String) -> Unit,
    onChooseManual: () -> Unit,
    onChooseAiOrCsv: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val groupedServices = remember(services) { services.groupBy { it.category } }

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
                    text = "Create New Checklist",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Official India Portal Requirements + AI Advisor",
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
            groupedServices.forEach { (categoryName, items) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = categoryName.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryAccent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items.forEach { svc ->
                            val isSelected = customGoalInput.isBlank() && selectedService?.service == svc.service
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) PrimaryAccent else colors.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (isSelected) PrimaryAccent else colors.border),
                                modifier = Modifier.bouncyClick(scaleDown = 0.94f) { onSelectService(svc) }
                            ) {
                                Text(
                                    text = svc.shortLabel,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (customGoalInput.isBlank() && selectedService != null && selectedService.scenarios.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SPECIFIC SCENARIO / APPLICANT TYPE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedService.scenarios.take(8).forEach { scen ->
                            val isScenSelected = selectedScenario == scen
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isScenSelected) Color(0xFF10B981).copy(alpha = 0.18f) else colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (isScenSelected) Color(0xFF10B981) else colors.border),
                                modifier = Modifier.bouncyClick(scaleDown = 0.94f) { onSelectScenario(scen) }
                            ) {
                                Text(
                                    text = scen,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isScenSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isScenSelected) Color(0xFF10B981) else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customGoalInput,
                onValueChange = onCustomGoalChange,
                label = { Text("Or ask AI for any custom checklist") },
                placeholder = { Text("e.g. Home Loan, Court Marriage, Startup India...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ZenvoraGradientButton(
                text = if (isGeneratingAi) "Generating Official Checklist..." else "Build Verified / AI Checklist",
                leadingIcon = if (isGeneratingAi) null else Icons.Default.AutoAwesome,
                loading = isGeneratingAi,
                enabled = !isGeneratingAi,
                onClick = onChooseAiOrCsv,
                modifier = Modifier.fillMaxWidth()
            )
            ZenvoraGlassButton(
                text = "Select Documents Myself (Manual)",
                leadingIcon = Icons.Default.EditNote,
                enabled = !isGeneratingAi,
                onClick = onChooseManual,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateManualFullPage(
    goalTitle: String,
    libraryDocs: List<DocumentEntity>,
    onBack: () -> Unit,
    onSave: (List<SavedChecklistItem>) -> Unit
) {
    val colors = ZenvoraTheme.colors
    val selectedItems = remember { mutableStateListOf<SavedChecklistItem>() }
    var customItemInput by remember { mutableStateOf("") }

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
                    text = goalTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${selectedItems.size} item(s) selected",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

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
                    MANUAL_QUICK_CHIPS.forEach { docName ->
                        val existingIdx = selectedItems.indexOfFirst { it.name == docName }
                        val isAdded = existingIdx >= 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAdded) PrimaryAccent else colors.surfaceVariant.copy(alpha = 0.6f),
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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

            if (libraryDocs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "FROM YOUR LIBRARY (ALREADY READY)",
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
                                color = if (isAdded) Color(0xFF10B981) else colors.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (isAdded) Color(0xFF10B981) else colors.border),
                                modifier = Modifier.bouncyClick(scaleDown = 0.94f) {
                                    if (isAdded) {
                                        selectedItems.removeAt(existingIdx)
                                    } else {
                                        selectedItems.add(
                                            SavedChecklistItem(
                                                name = doc.displayName,
                                                description = "Already saved in your library",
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
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ChecklistDisclaimerBanner() {
    val colors = ZenvoraTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Note: Document rules can vary by state or portal and may update over time. Always confirm final requirements on the official portal.",
            fontSize = 10.5.sp,
            lineHeight = 14.5.sp,
            color = colors.textSecondary.copy(alpha = 0.78f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ChecklistPageCard(
    checklist: SavedChecklist,
    isAnalyzing: Boolean,
    docLocationsMap: Map<String, String>,
    onToggleExpand: () -> Unit,
    onToggleItem: (Int) -> Unit,
    onOpenDocument: (String) -> Unit,
    onAnalyzeThisChecklist: () -> Unit,
    onDelete: () -> Unit,
    onToggleHomePin: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val expanded = checklist.isExpanded

    val total = checklist.items.size
    val ready = checklist.items.count { it.isPresent }
    val progress = if (total > 0) ready.toFloat() / total else 0f
    val isComplete = total > 0 && ready == total

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .bouncyClick(scaleDown = 0.98f, onClick = onToggleExpand)
                        .padding(vertical = 2.dp, horizontal = 2.dp)
                ) {
                    Text(
                        text = checklist.title,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 2,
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
                            .bouncyClick(onClick = onToggleExpand),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    checklist.items.forEachIndexed { idx, itm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .bouncyClick(scaleDown = 0.97f) { onToggleItem(idx) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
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

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = itm.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (itm.requirementType == "OPTIONAL") Color(0x2294A3B8) else PrimaryAccent.copy(alpha = 0.14f)
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (itm.requirementType == "OPTIONAL") "Optional" else "Required",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (itm.requirementType == "OPTIONAL") colors.textSecondary else PrimaryAccent
                                        )
                                    }
                                }
                                if (itm.description.isNotBlank()) {
                                    Text(
                                        text = itm.description,
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        lineHeight = 15.sp
                                    )
                                }
                                if (!itm.documentName.isNullOrBlank()) {
                                    val resolvedLocation = itm.documentLocation?.takeIf { it.isNotBlank() }
                                        ?: itm.documentId?.let { docLocationsMap[it] }
                                        ?: "Saved in Zenvora Library"
                                    val docId = itm.documentId
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 3.dp)
                                            .then(
                                                if (!docId.isNullOrBlank()) {
                                                    Modifier.bouncyClick(scaleDown = 0.97f) { onOpenDocument(docId) }
                                                } else Modifier
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FolderOpen,
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "✓ ${itm.documentName}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF10B981),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = resolvedLocation,
                                                    fontSize = 10.sp,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!docId.isNullOrBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = "Open",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PrimaryAccent
                                                    )
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                        contentDescription = "Open document",
                                                        tint = PrimaryAccent,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(scaleDown = 0.96f, enabled = !isAnalyzing, onClick = onAnalyzeThisChecklist)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    text = "Analyzing your library...",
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

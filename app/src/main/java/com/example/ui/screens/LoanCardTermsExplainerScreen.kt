package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.service.LoanCardTermsAnalyzerService
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private enum class ExplainerStep(val number: Int, val label: String) {
    CHOOSE_DOCUMENT_TYPE(1, "Document Type"),
    CHOOSE_LANGUAGE(2, "Language"),
    UPLOAD_OR_PASTE(3, "Upload / Paste"),
    LOADING(4, "Reading"),
    RESULTS(5, "Explanation")
}

/**
 * 5-Step guided screen for "Explain My Loan / Card Terms".
 *
 * Strict privacy guarantee:
 * - Zero disk/Room/SharedPreferences writes.
 * - All uploaded bytes, pasted text, and parsed results live solely in memory.
 * - Immediately wiped on "Delete my document now" and automatically on DisposableEffect.onDispose.
 */
@Composable
fun LoanCardTermsExplainerScreen(
    onCheckInEmiCalculator: (LoanTermsCalculatorPrefill) -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    var currentStep by remember { mutableStateOf(ExplainerStep.CHOOSE_DOCUMENT_TYPE) }
    var selectedDocType by remember { mutableStateOf<TermsDocumentType?>(null) }
    var selectedLanguage by remember { mutableStateOf(ExplainerLanguage.ENGLISH) }
    var inputTabIndex by remember { mutableIntStateOf(0) } // 0 = Upload files, 1 = Paste text
    var attachments by remember { mutableStateOf<List<InMemoryDocumentAttachment>>(emptyList()) }
    var pastedText by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<TermsAnalysisOutcome.Error?>(null) }
    var analysisOutcome by remember { mutableStateOf<TermsAnalysisOutcome?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var isReadingFiles by remember { mutableStateOf(false) }

    fun wipeAllSensitiveData() {
        activeJob?.cancel()
        activeJob = null
        attachments.forEach { it.wipe() }
        attachments = emptyList()
        pastedText = ""
        analysisOutcome = null
        inlineError = null
    }

    // Automatically wipe in-memory document bytes when leaving this screen
    DisposableEffect(Unit) {
        onDispose {
            wipeAllSensitiveData()
        }
    }

    fun handleBackNavigation() {
        when (currentStep) {
            ExplainerStep.CHOOSE_DOCUMENT_TYPE -> {
                wipeAllSensitiveData()
                onNavigateHome()
            }
            ExplainerStep.CHOOSE_LANGUAGE -> {
                currentStep = ExplainerStep.CHOOSE_DOCUMENT_TYPE
            }
            ExplainerStep.UPLOAD_OR_PASTE -> {
                inlineError = null
                currentStep = ExplainerStep.CHOOSE_LANGUAGE
            }
            ExplainerStep.LOADING -> {
                activeJob?.cancel()
                activeJob = null
                currentStep = ExplainerStep.UPLOAD_OR_PASTE
            }
            ExplainerStep.RESULTS -> {
                currentStep = ExplainerStep.UPLOAD_OR_PASTE
            }
        }
    }

    BackHandler {
        handleBackNavigation()
    }

    fun addUrisToMemory(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            isReadingFiles = true
            inlineError = null
            val remainingSlots = LoanCardTermsAnalyzerService.MAX_FILES - attachments.size
            if (remainingSlots <= 0) {
                inlineError = TermsAnalysisOutcome.Error(
                    code = TermsAnalysisErrorCode.TOO_MANY_FILES,
                    title = "Maximum 3 files reached",
                    message = "Remove an existing file before adding another (maximum ${LoanCardTermsAnalyzerService.MAX_FILES} files)."
                )
                isReadingFiles = false
                return@launch
            }

            val urisToRead = uris.take(remainingSlots)
            val loaded = mutableListOf<InMemoryDocumentAttachment>()
            var readError: TermsAnalysisOutcome.Error? = null

            withContext(Dispatchers.IO) {
                for (uri in urisToRead) {
                    val result = readAttachmentInMemory(context, uri)
                    if (result.attachment != null) {
                        loaded.add(result.attachment)
                    } else if (result.error != null) {
                        readError = result.error
                        break
                    }
                }
            }

            if (readError != null) {
                loaded.forEach { it.wipe() }
                inlineError = readError
            } else {
                val combined = attachments + loaded
                val totalBytes = combined.sumOf { it.sizeBytes.toLong() }
                if (totalBytes > LoanCardTermsAnalyzerService.MAX_TOTAL_BYTES) {
                    loaded.forEach { it.wipe() }
                    inlineError = TermsAnalysisOutcome.Error(
                        code = TermsAnalysisErrorCode.FILE_TOO_LARGE,
                        title = "Files are too large together",
                        message = "Total file size must stay under 15 MB. Please remove a large file or upload smaller photos."
                    )
                } else {
                    attachments = combined
                    if (uris.size > remainingSlots) {
                        Toast.makeText(
                            context,
                            "Only the first ${LoanCardTermsAnalyzerService.MAX_FILES} files were added.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            isReadingFiles = false
        }
    }

    // Zero-permission Android Photo Picker (up to 3 photos)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = LoanCardTermsAnalyzerService.MAX_FILES)
    ) { uris ->
        addUrisToMemory(uris)
    }

    // Zero-permission Android SAF Document Picker (PDF or Images, up to 3)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        addUrisToMemory(uris)
    }

    fun startAnalysis() {
        val docType = selectedDocType ?: TermsDocumentType.LOAN
        val validationError = LoanCardTermsAnalyzerService.validateInputs(attachments, pastedText)
        if (validationError != null) {
            inlineError = validationError
            return
        }
        inlineError = null
        analysisOutcome = null
        currentStep = ExplainerStep.LOADING

        activeJob?.cancel()
        activeJob = scope.launch {
            val outcome = LoanCardTermsAnalyzerService.analyzeTerms(
                documentType = docType,
                language = selectedLanguage,
                attachments = attachments,
                pastedText = pastedText
            )
            when (outcome) {
                is TermsAnalysisOutcome.Error -> {
                    inlineError = outcome
                    currentStep = ExplainerStep.UPLOAD_OR_PASTE
                }
                is TermsAnalysisOutcome.LoanResult,
                is TermsAnalysisOutcome.CardResult -> {
                    analysisOutcome = outcome
                    currentStep = ExplainerStep.RESULTS
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("screen_loan_card_terms_explainer"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Step Indicator
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { handleBackNavigation() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("terms_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Go back",
                                tint = TextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "Explain My Loan / Card Terms",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Step ${currentStep.number} of 5 • ${currentStep.label}",
                                color = TextSecondary,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                // 5-Step progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExplainerStep.entries.forEach { step ->
                        val active = step.number <= currentStep.number
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (active) EmeraldPrimary
                                    else DividerColor
                                )
                        )
                    }
                }
            }
        }

        // Main Step Content
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                when (currentStep) {
                    ExplainerStep.CHOOSE_DOCUMENT_TYPE -> {
                        StepOneDocumentType(
                            selectedDocType = selectedDocType,
                            onSelectType = { type ->
                                selectedDocType = type
                                currentStep = ExplainerStep.CHOOSE_LANGUAGE
                            }
                        )
                    }

                    ExplainerStep.CHOOSE_LANGUAGE -> {
                        StepTwoChooseLanguage(
                            selectedLanguage = selectedLanguage,
                            onSelectLanguage = { lang ->
                                selectedLanguage = lang
                            },
                            onContinue = {
                                currentStep = ExplainerStep.UPLOAD_OR_PASTE
                            }
                        )
                    }

                    ExplainerStep.UPLOAD_OR_PASTE -> {
                        StepThreeUploadOrPaste(
                            documentType = selectedDocType ?: TermsDocumentType.LOAN,
                            language = selectedLanguage,
                            inputTabIndex = inputTabIndex,
                            onInputTabChange = { inputTabIndex = it },
                            attachments = attachments,
                            pastedText = pastedText,
                            onPastedTextChange = {
                                pastedText = it.take(LoanCardTermsAnalyzerService.MAX_PASTED_TEXT_CHARS)
                                inlineError = null
                            },
                            isReadingFiles = isReadingFiles,
                            inlineError = inlineError,
                            onPickPdfOrFiles = {
                                documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            onPickPhotos = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveAttachment = { id ->
                                attachments.firstOrNull { it.id == id }?.wipe()
                                attachments = attachments.filterNot { it.id == id }
                                inlineError = null
                            },
                            onExplainClick = { startAnalysis() },
                            isDark = isDark
                        )
                    }

                    ExplainerStep.LOADING -> {
                        StepFourLoadingState(
                            language = selectedLanguage,
                            onCancel = {
                                activeJob?.cancel()
                                activeJob = null
                                currentStep = ExplainerStep.UPLOAD_OR_PASTE
                            }
                        )
                    }

                    ExplainerStep.RESULTS -> {
                        val outcome = analysisOutcome
                        if (outcome != null) {
                            LoanCardTermsResultSection(
                                outcome = outcome,
                                onCheckInEmiCalculator = { prefill ->
                                    // Clear raw uploaded document bytes before moving to calculator
                                    attachments.forEach { it.wipe() }
                                    attachments = emptyList()
                                    pastedText = ""
                                    onCheckInEmiCalculator(prefill)
                                },
                                onShareSummary = {
                                    val summaryText = LoanCardTermsAnalyzerService.formatShareSummary(outcome)
                                    if (summaryText.isNotBlank()) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Loan / Card Terms Summary")
                                            putExtra(Intent.EXTRA_TEXT, summaryText)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share summary")
                                        )
                                    }
                                },
                                onDeleteDocumentNow = {
                                    wipeAllSensitiveData()
                                    Toast.makeText(
                                        context,
                                        "Document and summary deleted from memory.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onNavigateHome()
                                },
                                onAnalyzeAnother = {
                                    wipeAllSensitiveData()
                                    currentStep = ExplainerStep.CHOOSE_DOCUMENT_TYPE
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepOneDocumentType(
    selectedDocType: TermsDocumentType?,
    onSelectType: (TermsDocumentType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "What document do you want explained?",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 26.sp
        )
        Text(
            text = "Pick your document type so we check the right fees, interest rules, and Indian fine-print traps.",
            color = TextSecondary,
            fontSize = 14.5.sp,
            lineHeight = 21.sp
        )

        DocumentTypeChoiceCard(
            type = TermsDocumentType.LOAN,
            icon = Icons.Default.AccountBalance,
            accent = EmeraldPrimary,
            isSelected = selectedDocType == TermsDocumentType.LOAN,
            testTag = "doc_type_loan_card",
            onClick = { onSelectType(TermsDocumentType.LOAN) }
        )

        DocumentTypeChoiceCard(
            type = TermsDocumentType.CREDIT_CARD,
            icon = Icons.Default.CreditCard,
            accent = Color(0xFF38BDF8),
            isSelected = selectedDocType == TermsDocumentType.CREDIT_CARD,
            testTag = "doc_type_credit_card_card",
            onClick = { onSelectType(TermsDocumentType.CREDIT_CARD) }
        )
    }
}

@Composable
private fun DocumentTypeChoiceCard(
    type: TermsDocumentType,
    icon: ImageVector,
    accent: Color,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) accent else DividerColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = type.title,
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = type.subtitle,
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
                Text(
                    text = type.examples,
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Select ${type.title}",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StepTwoChooseLanguage(
    selectedLanguage: ExplainerLanguage,
    onSelectLanguage: (ExplainerLanguage) -> Unit,
    onContinue: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Choose explanation language",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Your entire summary, fees table, red flags, and glossary will be written in simple words in this language.",
            color = TextSecondary,
            fontSize = 14.5.sp,
            lineHeight = 21.sp
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExplainerLanguage.entries.forEach { language ->
                val isSelected = language == selectedLanguage
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) EmeraldPrimary.copy(alpha = 0.14f) else DarkSurfaceElevated,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) EmeraldPrimary else DividerColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable { onSelectLanguage(language) }
                        .testTag("lang_option_${language.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = if (isSelected) EmeraldPrimary else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = language.nativeLabel,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectLanguage(language) },
                            colors = RadioButtonDefaults.colors(selectedColor = EmeraldPrimary)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("btn_language_continue")
        ) {
            Text(
                text = "Continue to Upload",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StepThreeUploadOrPaste(
    documentType: TermsDocumentType,
    language: ExplainerLanguage,
    inputTabIndex: Int,
    onInputTabChange: (Int) -> Unit,
    attachments: List<InMemoryDocumentAttachment>,
    pastedText: String,
    onPastedTextChange: (String) -> Unit,
    isReadingFiles: Boolean,
    inlineError: TermsAnalysisOutcome.Error?,
    onPickPdfOrFiles: () -> Unit,
    onPickPhotos: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onExplainClick: () -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Add your ${documentType.title}",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        // MANDATORY PRIVACY NOTICE BEFORE UPLOAD
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) Color(0x1F10B981) else Color(0xFFECFDF5),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("terms_privacy_notice")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Privacy notice",
                    tint = EmeraldPrimary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Text(
                    text = LoanCardTermsAnalyzerService.PRIVACY_NOTICE,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // Toggle: Upload PDF / Photos vs Paste Text
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DarkSurfaceElevated)
                .border(1.dp, DividerColor, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Upload Files (Max 3)", "Paste Text").forEachIndexed { index, label ->
                val selected = inputTabIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldPrimary else Color.Transparent)
                        .clickable { onInputTabChange(index) }
                        .testTag(if (index == 0) "tab_upload_files" else "tab_paste_text"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else TextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (inputTabIndex == 0) {
            // Upload PDF / Photos Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkSurfaceElevated,
                border = BorderStroke(1.dp, DividerColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Upload PDF or clear photos of pages (up to ${LoanCardTermsAnalyzerService.MAX_FILES} files, 15 MB total)",
                        color = TextSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickPdfOrFiles,
                            enabled = !isReadingFiles && attachments.size < LoanCardTermsAnalyzerService.MAX_FILES,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, EmeraldPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("btn_pick_pdf_files")
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PDF / Docs",
                                color = EmeraldPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onPickPhotos,
                            enabled = !isReadingFiles && attachments.size < LoanCardTermsAnalyzerService.MAX_FILES,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, Color(0xFF38BDF8)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("btn_pick_page_photos")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Page Photos",
                                color = Color(0xFF38BDF8),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isReadingFiles) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = "Loading selected files into memory...",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    if (attachments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            attachments.forEach { file ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, DividerColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (file.mimeType.contains("pdf", ignoreCase = true)) {
                                                    Icons.Default.PictureAsPdf
                                                } else {
                                                    Icons.Default.Image
                                                },
                                                contentDescription = null,
                                                tint = EmeraldPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = file.displayName,
                                                    color = TextPrimary,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = formatReadableSize(file.sizeBytes),
                                                    color = TextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRemoveAttachment(file.id) },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove ${file.displayName}",
                                                tint = RoseExpense,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Paste Agreement Text Box
            OutlinedTextField(
                value = pastedText,
                onValueChange = onPastedTextChange,
                label = { Text("Paste loan agreement or MITC text here") },
                placeholder = {
                    Text(
                        "Paste interest rate, fees, prepayment rules, late fee slabs, or fine print...",
                        fontSize = 13.5.sp
                    )
                },
                minLines = 7,
                maxLines = 14,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = DividerColor,
                    focusedContainerColor = DarkSurfaceElevated,
                    unfocusedContainerColor = DarkSurfaceElevated,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_paste_terms_text")
            )
        }

        // Friendly Error Card
        if (inlineError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0x26EF4444) else Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, RoseExpense.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terms_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Error",
                        tint = RoseExpense,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = inlineError.title,
                            color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = inlineError.message,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        val canSubmit = !isReadingFiles && (attachments.isNotEmpty() || pastedText.isNotBlank())
        Button(
            onClick = onExplainClick,
            enabled = canSubmit,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("btn_explain_my_terms")
        ) {
            Icon(
                imageVector = Icons.Default.FindInPage,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Explain in ${language.englishName}",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StepFourLoadingState(
    language: ExplainerLanguage,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.dp, DividerColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("terms_loading_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = EmeraldPrimary,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(40.dp)
                )
            }
            Text(
                text = "Reading your document...",
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Checking fees, interest clauses, penalties, and red flags in ${language.nativeLabel}. Nothing is saved to your device.",
                color = TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_cancel_reading")
            ) {
                Text("Cancel", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private data class ReadAttachmentResult(
    val attachment: InMemoryDocumentAttachment? = null,
    val error: TermsAnalysisOutcome.Error? = null
)

private fun readAttachmentInMemory(context: Context, uri: Uri): ReadAttachmentResult {
    return try {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri).orEmpty()
        val displayName = queryDisplayName(context, uri) ?: "Document"
        val resolvedMime = when {
            rawMime.isNotBlank() -> rawMime
            displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            displayName.endsWith(".png", ignoreCase = true) -> "image/png"
            else -> "image/jpeg"
        }

        val supported = resolvedMime.equals("application/pdf", ignoreCase = true) ||
            resolvedMime.startsWith("image/", ignoreCase = true)
        if (!supported) {
            return ReadAttachmentResult(
                error = TermsAnalysisOutcome.Error(
                    code = TermsAnalysisErrorCode.UNREADABLE,
                    title = "Unsupported file format",
                    message = "Please choose a PDF file or photo (JPG/PNG) of your loan or credit card document."
                )
            )
        }

        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val maxAllowed = LoanCardTermsAnalyzerService.MAX_SINGLE_FILE_BYTES
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                if (total > maxAllowed) {
                    return ReadAttachmentResult(
                        error = TermsAnalysisOutcome.Error(
                            code = TermsAnalysisErrorCode.FILE_TOO_LARGE,
                            title = "File is too large",
                            message = "\"$displayName\" is larger than 10 MB. Please upload a smaller PDF or compressed photo."
                        )
                    )
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: return ReadAttachmentResult(
            error = TermsAnalysisOutcome.Error(
                code = TermsAnalysisErrorCode.UNREADABLE,
                title = "Could not open file",
                message = "We couldn't read \"$displayName\". Please try selecting the file again."
            )
        )

        if (bytes.isEmpty()) {
            return ReadAttachmentResult(
                error = TermsAnalysisOutcome.Error(
                    code = TermsAnalysisErrorCode.UNREADABLE,
                    title = "File is empty",
                    message = "\"$displayName\" appears to be empty. Please choose another file."
                )
            )
        }

        ReadAttachmentResult(
            attachment = InMemoryDocumentAttachment(
                id = UUID.randomUUID().toString(),
                displayName = displayName,
                mimeType = resolvedMime,
                bytes = bytes
            )
        )
    } catch (_: Exception) {
        ReadAttachmentResult(
            error = TermsAnalysisOutcome.Error(
                code = TermsAnalysisErrorCode.UNREADABLE,
                title = "Could not read file",
                message = "Please try selecting the PDF or photo again."
            )
        )
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun formatReadableSize(bytes: Int): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}

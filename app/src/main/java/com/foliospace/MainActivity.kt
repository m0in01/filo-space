package com.foliospace

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.foliospace.data.BundleEntity
import com.foliospace.data.AttachmentEntity
import com.foliospace.data.ChecklistItemEntity
import com.foliospace.data.CanvasEntity
import com.foliospace.data.ReminderEntity
import com.foliospace.data.EntryEntity
import com.foliospace.data.EntryTypes
import com.foliospace.data.FolioDatabase
import com.foliospace.data.FolioBackup
import com.foliospace.data.FolioRepository
import com.foliospace.data.TrackerEntity
import com.foliospace.data.TrackerLogEntity
import com.foliospace.data.TagEntity
import com.foliospace.data.TodayTaskRow
import com.foliospace.reminders.FolioReminderWorker
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.io.File
import kotlin.math.max

private enum class Destination(val title: String, val glyph: String) {
    Home("Home", "⌂"),
    Files("Files", "▤"),
    Create("Create", "+"),
    Insights("Insights", "◔"),
    Settings("Settings", "⚙"),
}

private enum class CreateKind(val label: String, val type: String?) {
    Bundle("Bundle", null),
    Note("Note", EntryTypes.NOTE),
    Checklist("Checklist", EntryTypes.CHECKLIST),
    NumberedList("Numbered list", EntryTypes.NUMBERED_LIST),
    Canvas("Canvas", EntryTypes.CANVAS),
}

private data class PendingReminder(
    val entry: EntryEntity,
    val atMillis: Long,
    val existing: ReminderEntity?,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = FolioRepository(FolioDatabase.getInstance(this).folioDao())
        setContent {
            FolioApp(repository)
        }
    }
}

@Composable
private fun FolioApp(repository: FolioRepository) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("folio_preferences", Context.MODE_PRIVATE)
    }
    var themeMode by rememberSaveable {
        mutableStateOf(preferences.getString("theme", "system") ?: "system")
    }
    var accentColor by rememberSaveable {
        mutableStateOf(preferences.getString("accent", "#164C39") ?: "#164C39")
    }
    var backgroundColor by rememberSaveable {
        mutableStateOf(preferences.getString("background", "#FFFFFF") ?: "#FFFFFF")
    }

    FolioTheme(themeMode, accentColor, backgroundColor) {
        FolioAppContent(
            repository = repository,
            themeMode = themeMode,
            onThemeModeChange = {
                themeMode = it
                preferences.edit().putString("theme", it).apply()
            },
            accentColor = accentColor,
            onAccentColorChange = {
                accentColor = it
                preferences.edit().putString("accent", it).apply()
            },
            backgroundColor = backgroundColor,
            onBackgroundColorChange = {
                backgroundColor = it
                preferences.edit().putString("background", it).apply()
            },
        )
    }
}

@Composable
private fun FolioTheme(
    themeMode: String,
    accentHex: String,
    backgroundHex: String,
    content: @Composable () -> Unit,
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = themeMode == "dark" || themeMode == "oled" ||
        (themeMode == "system" && systemDark)
    val oled = themeMode == "oled"
    val background = when {
        oled -> Color.Black
        dark -> Color(0xFF14141C)
        else -> Color(android.graphics.Color.parseColor(backgroundHex))
    }
    val surface = when {
        oled -> Color(0xFF101010)
        dark -> Color(0xFF232331)
        else -> Color(0xFFF1F4F1)
    }
    val ink = if (dark) Color(0xFFFAFAFE) else Color(0xFF122B23)
    val muted = if (dark) Color(0xFFB3B2CA) else Color(0xFF65726C)
    val line = if (dark) Color(0xFF353546) else Color(0xFFE4EBE6)
    val accent = if (dark) Color(0xFFD5F58A) else Color(android.graphics.Color.parseColor(accentHex))
    val softAccent = if (dark) Color(0xFF30303D) else Color(0xFFE7EEE9)
    val rubik = FontFamily(Font(R.font.rubik, FontWeight.Normal))
    val baseTypography = MaterialTheme.typography
    val folioTypography = baseTypography.copy(
        displayLarge = baseTypography.displayLarge.copy(fontFamily = rubik),
        displayMedium = baseTypography.displayMedium.copy(fontFamily = rubik),
        displaySmall = baseTypography.displaySmall.copy(fontFamily = rubik),
        headlineLarge = baseTypography.headlineLarge.copy(fontFamily = rubik),
        headlineMedium = baseTypography.headlineMedium.copy(fontFamily = rubik),
        headlineSmall = baseTypography.headlineSmall.copy(fontFamily = rubik),
        titleLarge = baseTypography.titleLarge.copy(fontFamily = rubik),
        titleMedium = baseTypography.titleMedium.copy(fontFamily = rubik),
        titleSmall = baseTypography.titleSmall.copy(fontFamily = rubik),
        bodyLarge = baseTypography.bodyLarge.copy(fontFamily = rubik),
        bodyMedium = baseTypography.bodyMedium.copy(fontFamily = rubik),
        bodySmall = baseTypography.bodySmall.copy(fontFamily = rubik),
        labelLarge = baseTypography.labelLarge.copy(fontFamily = rubik),
        labelMedium = baseTypography.labelMedium.copy(fontFamily = rubik),
        labelSmall = baseTypography.labelSmall.copy(fontFamily = rubik),
    )

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = accent,
            onPrimary = if (dark) Color(0xFF122B23) else Color.White,
            background = background,
            surface = surface,
            onSurface = ink,
            onSurfaceVariant = muted,
            outlineVariant = line,
            secondaryContainer = softAccent,
        ),
        typography = folioTypography,
        content = content,
    )
}

@Composable
private fun FolioBottomNavigation(
    selected: Destination,
    themeMode: String,
    accentColor: String,
    onSelect: (Destination) -> Unit,
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = themeMode == "dark" || themeMode == "oled" ||
        (themeMode == "system" && systemDark)
    val navColor = when {
        themeMode == "oled" -> Color.Black
        dark -> Color(0xFF172C24)
        else -> Color(android.graphics.Color.parseColor(accentColor))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth()
                .height(66.dp),
            shape = CircleShape,
            color = navColor,
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Destination.entries.forEach { destination ->
                    val isCreate = destination == Destination.Create
                    val isSelected = selected == destination
                    val itemBackground by animateColorAsState(
                        targetValue = if (isSelected && !isCreate) {
                            Color.White.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(180),
                        label = "navigation-selection",
                    )
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = tween(140),
                        label = "navigation-press",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .background(itemBackground)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelect(destination) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isCreate) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = destination.glyph,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 25.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = destination.glyph,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    lineHeight = 20.sp,
                                )
                                Text(
                                    text = destination.title,
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun FolioAppContent(
    repository: FolioRepository,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    accentColor: String,
    onAccentColorChange: (String) -> Unit,
    backgroundColor: String,
    onBackgroundColorChange: (String) -> Unit,
) {
    val context = LocalContext.current
    var selected by rememberSaveable { mutableStateOf(Destination.Home) }
    var bundlePath by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var activeEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var createKind by remember { mutableStateOf<CreateKind?>(null) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var bundleToDelete by remember { mutableStateOf<BundleEntity?>(null) }
    var bundleToEdit by remember { mutableStateOf<BundleEntity?>(null) }
    var editBundleTitle by rememberSaveable { mutableStateOf("") }
    var entryToDelete by remember { mutableStateOf<EntryEntity?>(null) }
    var pendingReminder by remember { mutableStateOf<PendingReminder?>(null) }
    val currentBundleId = bundlePath.lastOrNull()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val reminders by repository.observeReminders().collectAsState(initial = emptyList())
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val request = pendingReminder
        pendingReminder = null
        if (granted && request != null) {
            persistReminder(
                request = request,
                repository = repository,
                context = context,
                scope = scope,
                snackbar = snackbar,
            )
        } else if (!granted) {
            scope.launch {
                snackbar.showSnackbar("Enable notifications to receive Folio reminders.")
            }
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { FolioBackup.export(context, uri) }
                    snackbar.showSnackbar("Folio backup saved.")
                } catch (error: Exception) {
                    snackbar.showSnackbar(
                        "Backup failed: ${error.message ?: "Android could not save the file."}",
                    )
                }
            }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { FolioBackup.restore(context, uri) }
                    snackbar.showSnackbar("Backup restored. Folio will reopen with the restored data.")
                    (context as? Activity)?.recreate()
                } catch (error: Exception) {
                    snackbar.showSnackbar(
                        "Restore failed: ${error.message ?: "The backup could not be restored."}",
                    )
                }
            }
        }
    }
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                uris.forEach { uri ->
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                        val file = withContext(Dispatchers.IO) {
                            readAttachmentDetails(context.contentResolver, uri)
                        }
                        repository.addAttachment(
                            AttachmentEntity(
                                sourceBundleId = currentBundleId,
                                uri = uri.toString(),
                                name = file.first,
                                mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream",
                                sizeBytes = file.second,
                            ),
                        )
                    } catch (_: Exception) {
                        snackbar.showSnackbar("Could not import ${uri.lastPathSegment ?: "that file"}.")
                    }
                }
            }
        }
    }
    val currentBundleFlow = remember(currentBundleId) {
        currentBundleId?.let(repository::observeBundle)
    }
    val currentBundle by currentBundleFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf(null) }
    val activeEntryFlow = remember(activeEntryId) {
        activeEntryId?.let(repository::observeEntry)
    }
    val activeEntry by activeEntryFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf(null) }
    val tasksFlow = remember(activeEntryId, activeEntry?.type) {
        activeEntryId
            ?.takeIf { activeEntry?.type == EntryTypes.CHECKLIST }
            ?.let(repository::observeChecklistItems)
    }
    val checklistItems by tasksFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val canvasFlow = remember(activeEntryId, activeEntry?.type) {
        activeEntryId
            ?.takeIf { activeEntry?.type == EntryTypes.CANVAS }
            ?.let(repository::observeCanvas)
    }
    val canvas by canvasFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf(null) }
    val activeEntryTagsFlow = remember(activeEntryId) {
        activeEntryId?.let(repository::observeTagsForEntry)
    }
    val activeEntryTags by activeEntryTagsFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val editorTagsFlow = remember(activeEntry?.bundleId) {
        activeEntry?.bundleId?.let(repository::observeTags)
    }
    val editorTags by editorTagsFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }

    fun launchDatabaseAction(action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
            } catch (_: Exception) {
                snackbar.showSnackbar("Could not save that change. Please try again.")
            }
        }
    }

    fun requestReminder(entry: EntryEntity, atMillis: Long, existing: ReminderEntity? = null) {
        val request = PendingReminder(entry, atMillis, existing)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingReminder = request
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            persistReminder(
                request = request,
                repository = repository,
                context = context,
                scope = scope,
                snackbar = snackbar,
            )
        }
    }

    BackHandler(
        enabled = activeEntryId != null || bundlePath.isNotEmpty() || selected != Destination.Home,
    ) {
        when {
            activeEntryId != null -> activeEntryId = null
            bundlePath.isNotEmpty() -> bundlePath = bundlePath.dropLast(1)
            else -> selected = Destination.Home
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            FolioBottomNavigation(
                selected = selected,
                themeMode = themeMode,
                accentColor = accentColor,
                onSelect = { destination ->
                    activeEntryId = null
                    selected = destination
                },
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
        Box(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize(),
        ) { when {
            activeEntryId != null && activeEntry != null -> EntryEditorScreen(
                entry = activeEntry!!,
                checklistItems = checklistItems,
                canvas = canvas,
                availableTags = editorTags,
                assignedTags = activeEntryTags,
                modifier = Modifier,
                onBack = { activeEntryId = null },
                onSave = { entry -> launchDatabaseAction { repository.saveEntry(entry) } },
                onAddTask = { text ->
                    val entryId = activeEntryId
                    launchDatabaseAction {
                        if (entryId != null) {
                            repository.addChecklistItem(entryId, text, checklistItems.size)
                        }
                    }
                },
                onToggleTask = { item, complete ->
                    launchDatabaseAction {
                        repository.setChecklistItemComplete(item, complete)
                    }
                },
                onSetTaskDue = { item, dueAt ->
                    launchDatabaseAction { repository.setChecklistItemDue(item, dueAt) }
                },
                onDeleteTask = { item ->
                    launchDatabaseAction { repository.deleteChecklistItem(item) }
                },
                onSetTags = { tags ->
                    val entryId = activeEntryId
                    if (entryId != null) {
                        launchDatabaseAction { repository.setEntryTags(entryId, tags) }
                    }
                },
                reminders = reminders.filter { it.entryId == activeEntry!!.id },
                onSetReminder = { reminder, atMillis ->
                    requestReminder(activeEntry!!, atMillis, reminder)
                },
                onDismissReminder = { reminder ->
                    FolioReminderWorker.cancel(context, reminder.id)
                    launchDatabaseAction { repository.deleteReminder(reminder) }
                },
                onDeleteEntry = { entryToDelete = activeEntry },
                onSaveCanvas = { updatedCanvas ->
                    launchDatabaseAction { repository.saveCanvas(updatedCanvas) }
                },
            )

            selected == Destination.Home -> DirectoryScreen(
                repository = repository,
                parentId = currentBundleId,
                parentTitle = currentBundle?.title,
                bundlePath = bundlePath,
                modifier = Modifier,
                onCreate = { selected = Destination.Create },
                onQuickCapture = { title ->
                    launchDatabaseAction {
                        activeEntryId = repository.createEntry(currentBundleId, EntryTypes.NOTE, title)
                    }
                },
                onOpenFiles = { selected = Destination.Files },
                onOpenBundle = { bundle, fromSearch ->
                    bundlePath = if (fromSearch) listOf(bundle.id) else bundlePath + bundle.id
                },
                onOpenEntry = { activeEntryId = it.id },
                onBack = { bundlePath = bundlePath.dropLast(1) },
                onDeleteBundle = { bundleToDelete = it },
                onDeleteEntry = { entryToDelete = it },
                onArchiveBundle = { bundle, archived ->
                    launchDatabaseAction { repository.setBundleArchived(bundle, archived) }
                },
                onArchiveEntry = { entry, archived ->
                    launchDatabaseAction { repository.setEntryArchived(entry, archived) }
                },
                onMoveBundle = { bundle, targetId ->
                    launchDatabaseAction { repository.moveBundle(bundle, targetId) }
                },
                onMoveEntry = { entry, targetId ->
                    launchDatabaseAction { repository.moveEntry(entry, targetId) }
                },
                onDuplicateBundle = { bundle ->
                    launchDatabaseAction { repository.duplicateBundle(bundle) }
                },
                onDuplicateEntry = { entry ->
                    launchDatabaseAction { repository.duplicateEntry(entry) }
                },
                onPinBundle = { bundle, pinned ->
                    launchDatabaseAction { repository.setBundlePinned(bundle, pinned) }
                },
                onPinEntry = { entry, pinned ->
                    launchDatabaseAction { repository.setEntryPinned(entry, pinned) }
                },
                onRenameBundle = {
                    editBundleTitle = it.title
                    bundleToEdit = it
                },
                onAddTag = { bundleId, name, color, position ->
                    launchDatabaseAction {
                        repository.createTag(bundleId, name, color, position)
                    }
                },
                onDeleteTag = { tag ->
                    launchDatabaseAction { repository.deleteTag(tag) }
                },
                onOpenEntryById = { activeEntryId = it },
                onCompleteTodayTask = { itemId ->
                    launchDatabaseAction {
                        repository.setChecklistItemCompletion(itemId, true)
                    }
                },
            )

            selected == Destination.Create -> CreateScreen(
                modifier = Modifier,
                parentTitle = currentBundle?.title,
                onCreate = { kind ->
                    createKind = kind
                    newTitle = ""
                },
            )

            selected == Destination.Files -> FilesScreen(
                repository = repository,
                modifier = Modifier,
                onImport = { filePicker.launch(arrayOf("*/*")) },
                onSaveRecording = { file, name ->
                    try {
                        val fileUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        launchDatabaseAction {
                            repository.addAttachment(
                                AttachmentEntity(
                                    sourceBundleId = currentBundleId,
                                    uri = fileUri.toString(),
                                    name = name,
                                    mimeType = "audio/mp4",
                                    sizeBytes = file.length(),
                                ),
                            )
                        }
                    } catch (error: IllegalArgumentException) {
                        scope.launch {
                            snackbar.showSnackbar("Could not save this recording: ${error.message}")
                        }
                    }
                },
                onOpen = { attachment ->
                    try {
                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(attachment.uri), attachment.mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(openIntent)
                    } catch (_: ActivityNotFoundException) {
                        scope.launch { snackbar.showSnackbar("No app can open this file.") }
                    }
                },
                onDelete = { attachment ->
                    var canRemove = true
                    try {
                        deletePrivateVoiceRecording(context, attachment)
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(attachment.uri),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    } catch (_: SecurityException) {
                        // The provider may already have revoked access.
                    } catch (error: java.io.IOException) {
                        scope.launch {
                            snackbar.showSnackbar("Could not remove the recording: ${error.message}")
                        }
                        canRemove = false
                    }
                    if (canRemove) {
                        launchDatabaseAction { repository.deleteAttachment(attachment) }
                    }
                },
            )

            selected == Destination.Insights -> InsightsScreen(
                repository = repository,
                modifier = Modifier,
                onCreateTracker = { name, kind, unit, goal ->
                    launchDatabaseAction {
                        repository.addTracker(name, kind, unit, goal)
                    }
                },
                onLogValue = { tracker, value ->
                    launchDatabaseAction {
                        repository.logTrackerValue(tracker.id, value)
                    }
                },
                onDeleteTracker = { tracker ->
                    launchDatabaseAction { repository.deleteTracker(tracker) }
                },
                onDeleteLog = { log ->
                    launchDatabaseAction { repository.deleteTrackerLog(log) }
                },
            )

            else -> SettingsScreen(
                modifier = Modifier,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                accentColor = accentColor,
                onAccentColorChange = onAccentColorChange,
                backgroundColor = backgroundColor,
                onBackgroundColorChange = onBackgroundColorChange,
                onExportBackup = {
                    backupExportLauncher.launch("Folio-backup.zip")
                },
                onImportBackup = {
                    backupImportLauncher.launch(arrayOf("application/zip"))
                },
            )
        } }
        }
    }

    createKind?.let { kind ->
        ModalBottomSheet(onDismissRequest = { createKind = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 6.dp),
            ) {
                Text(
                    "New ${kind.label.lowercase()}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { createKind = null },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        enabled = newTitle.isNotBlank(),
                        onClick = {
                            val title = newTitle.trim()
                            createKind = null
                            launchDatabaseAction {
                                if (kind == CreateKind.Bundle) {
                                    val id = repository.createBundle(currentBundleId, title)
                                    bundlePath = bundlePath + id
                                    selected = Destination.Home
                                } else {
                                    val id = repository.createEntry(
                                        currentBundleId,
                                        kind.type!!,
                                        title,
                                    )
                                    activeEntryId = id
                                    selected = Destination.Home
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }

    bundleToEdit?.let { bundle ->
        AlertDialog(
            onDismissRequest = { bundleToEdit = null },
            title = { Text("Rename bundle") },
            text = {
                OutlinedTextField(
                    value = editBundleTitle,
                    onValueChange = { editBundleTitle = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editBundleTitle.isNotBlank(),
                    onClick = {
                        bundleToEdit = null
                        launchDatabaseAction {
                            repository.updateBundle(bundle.copy(title = editBundleTitle))
                        }
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { bundleToEdit = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    bundleToDelete?.let { bundle ->
        AlertDialog(
            onDismissRequest = { bundleToDelete = null },
            title = { Text("Delete “${bundle.title}”?") },
            text = {
                Text("This also deletes the bundles, notes, and lists inside it.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        bundleToDelete = null
                        launchDatabaseAction { repository.deleteBundle(bundle) }
                    },
                ) {
                    Text("Delete", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { bundleToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    entryToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("Delete “${entry.title}”?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        entryToDelete = null
                        activeEntryId = null
                        launchDatabaseAction { repository.deleteEntry(entry) }
                    },
                ) {
                    Text("Delete", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DirectoryScreen(
    repository: FolioRepository,
    parentId: Long?,
    parentTitle: String?,
    bundlePath: List<Long>,
    modifier: Modifier = Modifier,
    onCreate: () -> Unit,
    onQuickCapture: (String) -> Unit,
    onOpenFiles: () -> Unit,
    onOpenBundle: (BundleEntity, Boolean) -> Unit,
    onOpenEntry: (EntryEntity) -> Unit,
    onBack: () -> Unit,
    onDeleteBundle: (BundleEntity) -> Unit,
    onDeleteEntry: (EntryEntity) -> Unit,
    onArchiveBundle: (BundleEntity, Boolean) -> Unit,
    onArchiveEntry: (EntryEntity, Boolean) -> Unit,
    onMoveBundle: (BundleEntity, Long?) -> Unit,
    onMoveEntry: (EntryEntity, Long?) -> Unit,
    onDuplicateBundle: (BundleEntity) -> Unit,
    onDuplicateEntry: (EntryEntity) -> Unit,
    onPinBundle: (BundleEntity, Boolean) -> Unit,
    onPinEntry: (EntryEntity, Boolean) -> Unit,
    onRenameBundle: (BundleEntity) -> Unit,
    onAddTag: (Long, String, String, Int) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
    onOpenEntryById: (Long) -> Unit,
    onCompleteTodayTask: (Long) -> Unit,
) {
    val bundles by repository.observeBundles(parentId).collectAsState(initial = emptyList())
    var selectedTagId by rememberSaveable(parentId) { mutableStateOf<Long?>(null) }
    val entries by repository.observeEntries(parentId, selectedTagId)
        .collectAsState(initial = emptyList())
    var query by rememberSaveable(parentId) { mutableStateOf("") }
    val searchBundles by repository.searchBundles(query).collectAsState(initial = emptyList())
    val searchEntries by repository.searchEntries(query).collectAsState(initial = emptyList())
    val allEntriesFlow = remember(repository) { repository.searchEntries("") }
    val allEntries by allEntriesFlow.collectAsState(initial = emptyList())
    val allBundlesFlow = remember(repository) { repository.searchBundles("") }
    val allActiveBundles by allBundlesFlow.collectAsState(initial = emptyList())
    val archivedBundles by repository.observeArchivedBundles().collectAsState(initial = emptyList())
    val archivedEntries by repository.observeArchivedEntries().collectAsState(initial = emptyList())
    val tagsFlow = remember(parentId) { parentId?.let(repository::observeTags) }
    val tags by tagsFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    var manageTags by remember { mutableStateOf(false) }
    var showSearch by rememberSaveable(parentId) { mutableStateOf(false) }
    var showReminders by remember { mutableStateOf(false) }
    var showArchive by remember { mutableStateOf(false) }
    var movingBundle by remember { mutableStateOf<BundleEntity?>(null) }
    var movingEntry by remember { mutableStateOf<EntryEntity?>(null) }
    var homeFilter by rememberSaveable(parentId) { mutableStateOf("All") }
    var compactHome by rememberSaveable { mutableStateOf(false) }
    var quickCapture by rememberSaveable(parentId) { mutableStateOf("") }
    val isRoot = parentId == null
    val searching = query.isNotBlank()
    var dayAnchor by remember { mutableStateOf(System.currentTimeMillis()) }
    val todayStart = remember(dayAnchor) {
        Calendar.getInstance().apply {
            timeInMillis = dayAnchor
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val nextDay = remember(todayStart) {
        Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }
    LaunchedEffect(nextDay) {
        delay((nextDay - System.currentTimeMillis()).coerceAtLeast(1L))
        dayAnchor = System.currentTimeMillis()
    }
    val todayTasksFlow = remember(isRoot, todayStart) {
        if (isRoot) repository.observeTodayTasks(todayStart, nextDay) else null
    }
    val todayTasks by todayTasksFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val allReminders by repository.observeReminders().collectAsState(initial = emptyList())
    val remindersByEntry = allEntries.associateBy { it.id }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 24 },
        ) {
            Column {
                HomeTopBar(
                    onSearch = { showSearch = true },
                    onReminders = { showReminders = true },
                )
                if (!isRoot) {
                    TextButton(
                        onClick = onBack,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 0.dp,
                            vertical = 4.dp,
                        ),
                    ) {
                        Text(
                            "‹  All bundles",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                    }
                }
                if (isRoot) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Your notes.",
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.6).sp,
                        )
                        HomeActionButton(
                            glyph = if (compactHome) "▦" else "☷",
                            label = "Switch layout",
                            onClick = { compactHome = !compactHome },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        listOf("All", "Pinned", "Recent").forEach { filter ->
                            HomeFilterPill(
                                label = if (filter == "All") "All  ${bundles.size + entries.size}" else filter,
                                selected = homeFilter == filter,
                                onClick = { homeFilter = filter },
                            )
                        }
                    }
                } else {
                    Text(
                        text = parentTitle ?: "Bundle",
                        modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 32.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                    )
                }
            }
        }

        if (parentId != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedTagId == null,
                        onClick = { selectedTagId = null },
                        label = { Text("All") },
                    )
                    tags.forEach { tag ->
                        FilterChip(
                            selected = selectedTagId == tag.id,
                            onClick = {
                                selectedTagId = if (selectedTagId == tag.id) null else tag.id
                            },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(safeColor(tag.color)),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(tag.name)
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
                TextButton(onClick = { manageTags = true }) {
                    Text("Tags", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }
            }
        }

        val showDashboard = isRoot && !searching && homeFilter == "All" && !compactHome
        if (showDashboard) {
            HomeBundleTiles(
                repository = repository,
                bundles = bundles.take(2),
                onOpenBundle = { onOpenBundle(it, false) },
                onOpenEntry = onOpenEntry,
                onAddBundle = onCreate,
                onOpenFiles = onOpenFiles,
            )
            Spacer(Modifier.height(10.dp))
            HomeWidgets(
                entries = allEntries,
                todayTasks = todayTasks,
                onOpenEntry = onOpenEntryById,
                onCompleteTask = onCompleteTodayTask,
            )
            QuickCaptureRow(
                value = quickCapture,
                onValueChange = { quickCapture = it },
                onOpenFiles = onOpenFiles,
                onSave = {
                    val title = quickCapture.trim()
                    if (title.isNotEmpty()) {
                        onQuickCapture(title)
                        quickCapture = ""
                    }
                },
            )
            Spacer(Modifier.height(18.dp))
        }

        val visibleBundles = when {
            searching -> searchBundles
            isRoot && homeFilter == "Pinned" -> bundles.filter { it.pinned }
            isRoot && homeFilter == "Recent" ->
                bundles.sortedByDescending { it.updatedAt }.take(12)
            showDashboard -> bundles.drop(2)
            else -> bundles
        }
        val visibleEntries = when {
            searching -> searchEntries
            isRoot && homeFilter == "Pinned" -> entries.filter { it.pinned }
            isRoot && homeFilter == "Recent" ->
                entries.sortedByDescending { it.updatedAt }.take(12)
            else -> entries
        }
        val sectionTitle = when {
            searching -> "Search results"
            isRoot && homeFilter == "Pinned" -> "Pinned"
            isRoot && homeFilter == "Recent" -> "Recent"
            isRoot -> "Library"
            else -> "Inside this bundle"
        }
        val sectionTrailing = if (searching) {
            "${searchBundles.size + searchEntries.size} found"
        } else {
            when {
                visibleBundles.isNotEmpty() -> "${visibleBundles.size} bundles"
                visibleEntries.isNotEmpty() -> "${visibleEntries.size} items"
                else -> null
            }
        }
        if (isRoot && !searching) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    sectionTitle,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                sectionTrailing?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                TextButton(
                    onClick = { showArchive = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 8.dp,
                        vertical = 4.dp,
                    ),
                ) {
                    Text("Archive", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                }
            }
        } else {
            SectionHeading(sectionTitle, sectionTrailing)
        }
        Spacer(Modifier.height(10.dp))

        if (searching) {
            if (searchBundles.isEmpty() && searchEntries.isEmpty()) {
                Text(
                    text = "No matches for “${query.trim()}”.",
                    modifier = Modifier.padding(vertical = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                )
            }
        } else if (visibleBundles.isEmpty() && visibleEntries.isEmpty() && bundles.isEmpty() && entries.isEmpty()) {
            EmptyLibraryCard(isRoot)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(if (isRoot) "Create your first item" else "Add to this bundle")
            }
        } else if (visibleBundles.isEmpty() && visibleEntries.isEmpty()) {
            Text(
                text = if (homeFilter == "Pinned") "Nothing pinned yet." else "Nothing here yet.",
                modifier = Modifier.padding(vertical = 18.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
        }
        visibleBundles.forEachIndexed { index, bundle ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(220, delayMillis = (index * 28).coerceAtMost(140))) +
                    slideInVertically(tween(220, delayMillis = (index * 28).coerceAtMost(140))) { it / 24 },
            ) {
                BundleRow(
                    bundle = bundle,
                    depth = bundlePath.size,
                    onClick = { onOpenBundle(bundle, searching) },
                    onDelete = { onDeleteBundle(bundle) },
                    onPin = { onPinBundle(bundle, !bundle.pinned) },
                    onRename = { onRenameBundle(bundle) },
                    onMove = { movingBundle = bundle },
                    onDuplicate = { onDuplicateBundle(bundle) },
                    onArchive = { onArchiveBundle(bundle, true) },
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        visibleEntries.forEachIndexed { index, entry ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(220, delayMillis = (index * 28).coerceAtMost(140))) +
                    slideInVertically(tween(220, delayMillis = (index * 28).coerceAtMost(140))) { it / 24 },
            ) {
                EntryRow(
                    entry = entry,
                    onClick = { onOpenEntry(entry) },
                    onDelete = { onDeleteEntry(entry) },
                    onPin = { onPinEntry(entry, !entry.pinned) },
                    onMove = { movingEntry = entry },
                    onDuplicate = { onDuplicateEntry(entry) },
                    onArchive = { onArchiveEntry(entry, true) },
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(104.dp))
    }

    val bundleIdForTags = parentId
    if (manageTags && bundleIdForTags != null) {
        TagManagerDialog(
            tags = tags,
            onDismiss = { manageTags = false },
            onAdd = { name, color ->
                onAddTag(bundleIdForTags, name, color, tags.size)
            },
            onDelete = { tag ->
                if (selectedTagId == tag.id) selectedTagId = null
                onDeleteTag(tag)
            },
        )
    }

    if (showSearch) {
        ModalBottomSheet(onDismissRequest = { showSearch = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    "Search",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        if (it.isNotBlank()) selectedTagId = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    placeholder = { Text("Search bundles and notes") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                )
                if (query.isBlank()) {
                    Text(
                        "Search all your bundles, notes, and lists.",
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                } else if (searchBundles.isEmpty() && searchEntries.isEmpty()) {
                    Text(
                        "No matches for “${query.trim()}”.",
                        modifier = Modifier.padding(vertical = 18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                } else {
                    searchBundles.take(8).forEach { bundle ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showSearch = false
                                query = ""
                                onOpenBundle(bundle, true)
                            },
                        ) {
                            Text(
                                "▱  ${bundle.title}",
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    searchEntries.take(12).forEach { entry ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showSearch = false
                                query = ""
                                onOpenEntry(entry)
                            },
                        ) {
                            Text(
                                "▤  ${entry.title}",
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showReminders) {
        ModalBottomSheet(onDismissRequest = { showReminders = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    "Reminders",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                )
                val upcoming = allReminders
                    .filter { it.enabled }
                    .sortedBy { it.scheduledAt }
                if (upcoming.isEmpty()) {
                    Text(
                        "No reminders yet. Add one from a note or checklist.",
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    upcoming.take(12).forEach { reminder ->
                        val entry = remindersByEntry[reminder.entryId]
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = entry != null,
                            onClick = {
                                showReminders = false
                                entry?.let(onOpenEntry)
                            },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                Text(
                                    entry?.title ?: "Reminder",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    java.text.SimpleDateFormat(
                                        "EEE, d MMM · HH:mm",
                                        Locale.getDefault(),
                                    ).format(Date(reminder.scheduledAt)),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }

                    if (showArchive) {
                        ArchiveSheet(
                            bundles = archivedBundles,
                            entries = archivedEntries,
                            onDismiss = { showArchive = false },
                            onRestoreBundle = { onArchiveBundle(it, false) },
                            onRestoreEntry = { onArchiveEntry(it, false) },
                            onDeleteBundle = {
                                showArchive = false
                                onDeleteBundle(it)
                            },
                            onDeleteEntry = {
                                showArchive = false
                                onDeleteEntry(it)
                            },
                        )
                    }

                    if (movingBundle != null || movingEntry != null) {
                        MoveDestinationSheet(
                            bundles = allActiveBundles,
                            currentParentId = movingBundle?.parentId ?: movingEntry?.bundleId,
                            sourceBundleId = movingBundle?.id,
                            title = if (movingBundle != null) "Move bundle" else "Move item",
                            onDismiss = {
                                movingBundle = null
                                movingEntry = null
                            },
                            onSelect = { targetId ->
                                movingBundle?.let { onMoveBundle(it, targetId) }
                                movingEntry?.let { onMoveEntry(it, targetId) }
                                movingBundle = null
                                movingEntry = null
                            },
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ArchiveSheet(
    bundles: List<BundleEntity>,
    entries: List<EntryEntity>,
    onDismiss: () -> Unit,
    onRestoreBundle: (BundleEntity) -> Unit,
    onRestoreEntry: (EntryEntity) -> Unit,
    onDeleteBundle: (BundleEntity) -> Unit,
    onDeleteEntry: (EntryEntity) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Text(
                "Archive",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
            )
            if (bundles.isEmpty() && entries.isEmpty()) {
                Text(
                    "Archived bundles and items will appear here. You can restore them anytime.",
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            bundles.forEach { bundle ->
                ArchivedItemRow(
                    title = bundle.title,
                    subtitle = "Bundle",
                    onRestore = { onRestoreBundle(bundle) },
                    onDelete = { onDeleteBundle(bundle) },
                )
            }
            entries.forEach { entry ->
                ArchivedItemRow(
                    title = entry.title.ifBlank { "Untitled" },
                    subtitle = when (entry.type) {
                        EntryTypes.CHECKLIST -> "Checklist"
                        EntryTypes.NUMBERED_LIST -> "Numbered list"
                        EntryTypes.CANVAS -> "Canvas"
                        else -> "Note"
                    },
                    onRestore = { onRestoreEntry(entry) },
                    onDelete = { onDeleteEntry(entry) },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ArchivedItemRow(
    title: String,
    subtitle: String,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
        TextButton(onClick = onRestore) { Text("Restore", fontSize = 12.sp) }
        TextButton(onClick = onDelete) {
            Text("Delete", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun MoveDestinationSheet(
    bundles: List<BundleEntity>,
    currentParentId: Long?,
    sourceBundleId: Long?,
    title: String,
    onDismiss: () -> Unit,
    onSelect: (Long?) -> Unit,
) {
    val bundleMap = remember(bundles) { bundles.associateBy { it.id } }
    val destinations = remember(bundles, currentParentId, sourceBundleId) {
        bundles.filter { candidate ->
            if (candidate.id == currentParentId || candidate.id == sourceBundleId) {
                false
            } else {
                var ancestorId = candidate.parentId
                var isDescendant = false
                val visited = mutableSetOf<Long>()
                while (ancestorId != null && visited.add(ancestorId)) {
                    if (ancestorId == sourceBundleId) {
                        isDescendant = true
                        break
                    }
                    ancestorId = bundleMap[ancestorId]?.parentId
                }
                !isDescendant
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Choose a destination. Moving keeps the item’s saved content.",
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            if (currentParentId != null) {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelect(null) },
                ) {
                    Text(
                        "⌂   Home",
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (destinations.isEmpty() && currentParentId == null) {
                Text(
                    "No other bundle destinations are available.",
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            destinations.forEach { bundle ->
                var depth = 0
                var parent = bundleMap[bundle.parentId]
                while (parent != null && depth < bundles.size) {
                    depth += 1
                    parent = bundleMap[parent.parentId]
                }
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelect(bundle.id) },
                ) {
                    Text(
                        "${"  ".repeat(depth)}▱   ${bundle.title}",
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HomeTopBar(
    onSearch: () -> Unit,
    onReminders: () -> Unit,
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    val date = java.text.SimpleDateFormat("EEEE d MMM", Locale.getDefault()).format(Date())

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(27.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "f",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                greeting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                date,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        HomeActionButton(glyph = "search", label = "Search", onClick = onSearch)
        Spacer(Modifier.width(6.dp))
        HomeActionButton(glyph = "reminders", label = "Reminders", onClick = onReminders)
    }
}

@Composable
private fun HomeActionButton(
    glyph: String,
    label: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(150),
        label = "home-action-press",
    )
    Box(
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (glyph == "search" || glyph == "reminders" || glyph == "record") {
            val iconColor = MaterialTheme.colorScheme.onSurface
            Canvas(Modifier.size(18.dp)) {
                val stroke = 1.8.dp.toPx()
                when (glyph) {
                    "search" -> {
                        drawCircle(
                            color = iconColor,
                            radius = size.minDimension * 0.28f,
                            center = Offset(size.width * 0.42f, size.height * 0.42f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                        )
                        drawLine(
                            color = iconColor,
                            start = Offset(size.width * 0.62f, size.height * 0.62f),
                            end = Offset(size.width * 0.88f, size.height * 0.88f),
                            strokeWidth = stroke,
                        )
                    }
                    "reminders" -> {
                        drawArc(
                            color = iconColor,
                            startAngle = 205f,
                            sweepAngle = 130f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.2f, size.height * 0.12f),
                            size = Size(size.width * 0.6f, size.height * 0.68f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                        )
                        drawLine(
                            color = iconColor,
                            start = Offset(size.width * 0.2f, size.height * 0.68f),
                            end = Offset(size.width * 0.8f, size.height * 0.68f),
                            strokeWidth = stroke,
                        )
                        drawLine(
                            color = iconColor,
                            start = Offset(size.width * 0.5f, size.height * 0.8f),
                            end = Offset(size.width * 0.5f, size.height * 0.9f),
                            strokeWidth = stroke,
                        )
                    }
                    else -> {
                        drawRoundRect(
                            color = iconColor,
                            topLeft = Offset(size.width * 0.38f, size.height * 0.08f),
                            size = Size(size.width * 0.24f, size.height * 0.52f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke * 2),
                        )
                        drawArc(
                            color = iconColor,
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.22f, size.height * 0.22f),
                            size = Size(size.width * 0.56f, size.height * 0.55f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                        )
                        drawLine(
                            color = iconColor,
                            start = Offset(size.width * 0.5f, size.height * 0.76f),
                            end = Offset(size.width * 0.5f, size.height * 0.94f),
                            strokeWidth = stroke,
                        )
                    }
                }
            }
        } else {
            Text(
                glyph,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun HomeFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "home-filter",
    )
    val content by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "home-filter-content",
    )
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = container,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            color = content,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun HomeBundleTiles(
    repository: FolioRepository,
    bundles: List<BundleEntity>,
    onOpenBundle: (BundleEntity) -> Unit,
    onOpenEntry: (EntryEntity) -> Unit,
    onAddBundle: () -> Unit,
    onOpenFiles: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (bundles.isEmpty()) {
            HomeAddBundleTile(
                modifier = Modifier.weight(1f).height(230.dp),
                title = "Start your library",
                onClick = onAddBundle,
            )
        } else {
            HomeBundleTile(
                repository = repository,
                bundle = bundles.first(),
                modifier = Modifier.weight(1f).height(230.dp),
                onOpenBundle = onOpenBundle,
                onOpenEntry = onOpenEntry,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (bundles.size > 1) {
                HomeCoverBundleTile(
                    bundle = bundles[1],
                    modifier = Modifier.height(157.dp),
                    onClick = { onOpenBundle(bundles[1]) },
                )
            } else {
                HomeAddBundleTile(
                    modifier = Modifier.height(157.dp),
                    title = if (bundles.isEmpty()) "Make a bundle" else "Add another bundle",
                    onClick = onAddBundle,
                )
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenFiles),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "▤",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Your files",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeBundleTile(
    repository: FolioRepository,
    bundle: BundleEntity,
    modifier: Modifier,
    onOpenBundle: (BundleEntity) -> Unit,
    onOpenEntry: (EntryEntity) -> Unit,
) {
    val childBundles by repository.observeBundles(bundle.id).collectAsState(initial = emptyList())
    val childEntries by repository.observeEntries(bundle.id).collectAsState(initial = emptyList())
    val tone = bundleTone(bundle.color)
    val paper = MaterialTheme.colorScheme.background
    val shortcuts = buildList<Pair<String, () -> Unit>> {
        childBundles.take(3).forEach { child ->
            add(child.title to { onOpenBundle(child) })
        }
        if (size < 3) {
            childEntries.take(3 - size).forEach { entry ->
                add(entry.title to { onOpenEntry(entry) })
            }
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(21.dp),
        color = blendColors(tone, paper, 0.16f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { onOpenBundle(bundle) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(2.dp, tone, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tone),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("›", color = tone, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                bundle.title,
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 7.dp)
                    .graphicsLayer(rotationZ = -3f)
                    .clickable { onOpenBundle(bundle) },
                color = tone,
                fontSize = 23.sp,
                lineHeight = 26.sp,
                fontFamily = FontFamily.Cursive,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (shortcuts.isEmpty()) {
                Text(
                    if (bundle.description.isBlank()) "Open to add notes and lists" else bundle.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                )
            } else {
                shortcuts.forEachIndexed { index, shortcut ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                            .clickable(onClick = shortcut.second)
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(tone),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            shortcut.first,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            maxLines = 1,
                        )
                        if (index == 0) {
                            Text("›", color = tone, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCoverBundleTile(
    bundle: BundleEntity,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val tone = bundleTone(bundle.color)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(21.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        color = blendColors(tone, MaterialTheme.colorScheme.background, 0.25f),
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .size(23.dp)
                    .border(2.dp, tone, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(tone))
            }
            Spacer(Modifier.weight(1f))
            Text(
                bundle.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
            )
            Text(
                bundle.description.ifBlank { "Open bundle" },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HomeAddBundleTile(
    modifier: Modifier,
    title: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(21.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Text("+", color = MaterialTheme.colorScheme.primary, fontSize = 28.sp, lineHeight = 30.sp)
            Spacer(Modifier.height(5.dp))
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Notes, lists, and more",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun QuickCaptureRow(
    value: String,
    onValueChange: (String) -> Unit,
    onOpenFiles: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f).padding(start = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        "What's on your mind?",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                    ),
                )
            }
            HomeActionButton(glyph = "record", label = "Record voice", onClick = onOpenFiles)
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (value.isBlank()) MaterialTheme.colorScheme.outlineVariant
                        else MaterialTheme.colorScheme.primary,
                    )
                    .clickable(enabled = value.isNotBlank(), onClick = onSave),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "↑",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HomeWidgets(
    entries: List<EntryEntity>,
    todayTasks: List<TodayTaskRow>,
    onOpenEntry: (Long) -> Unit,
    onCompleteTask: (Long) -> Unit,
) {
    val activity = remember(entries) { activityCounts(entries, 49) }
    val recentNotes = remember(entries) {
        entries
            .filter { it.type == EntryTypes.NOTE }
            .sortedByDescending { it.updatedAt }
            .take(2)
    }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            HomeActivityWidget(activity.takeLast(7), Modifier.weight(1f))
            HomeHeatmapWidget(activity, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            HomeTodayWidget(
                todayTasks,
                Modifier.weight(1f),
                onOpenEntry,
                onCompleteTask,
            )
            HomeRecentNotesWidget(
                recentNotes,
                Modifier.weight(1f),
                onOpenEntry,
            )
        }
    }
}

@Composable
private fun HomeActivityWidget(
    values: List<Int>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(19.dp),
        color = blendColors(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.background, 0.12f),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Activity",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(7.dp))
            if (values.none { it > 0 }) {
                Text(
                    "No activity yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            } else {
                val maxValue = (values.maxOrNull() ?: 1).coerceAtLeast(1)
                val barColor = MaterialTheme.colorScheme.primary
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 2.dp),
                ) {
                    val gap = size.width * 0.07f
                    val barWidth = (size.width - gap * (values.size - 1)) / values.size
                    values.forEachIndexed { index, value ->
                        val height = size.height * (value.toFloat() / maxValue).coerceAtLeast(0.08f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(index * (barWidth + gap), size.height - height),
                            size = Size(barWidth, height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeatmapWidget(
    values: List<Int>,
    modifier: Modifier = Modifier,
) {
    val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    val accent = MaterialTheme.colorScheme.primary
    val paper = MaterialTheme.colorScheme.background
    Surface(
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(19.dp),
        color = blendColors(accent, paper, 0.12f),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Activity map",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                values.chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        week.forEach { value ->
                            val tint = if (value == 0) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                blendColors(accent, paper, 0.28f + 0.68f * value / maxValue)
                            }
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(tint),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTodayWidget(
    tasks: List<TodayTaskRow>,
    modifier: Modifier,
    onOpenEntry: (Long) -> Unit,
    onCompleteTask: (Long) -> Unit,
) {
    Surface(
        modifier = modifier.height(122.dp),
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                "Today",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            if (tasks.isEmpty()) {
                Text(
                    "Nothing due today",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            } else {
                tasks.take(2).forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEntry(task.entryId) }
                            .padding(top = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = false,
                            onCheckedChange = { onCompleteTask(task.checklistItemId) },
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                task.text,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                maxLines = 1,
                            )
                            Text(
                                task.sourceTitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 8.sp,
                                lineHeight = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRecentNotesWidget(
    notes: List<EntryEntity>,
    modifier: Modifier,
    onOpenEntry: (Long) -> Unit,
) {
    Surface(
        modifier = modifier.height(122.dp),
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                "Recent notes",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            if (notes.isEmpty()) {
                Text(
                    "Your notes will show up here",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            } else {
                notes.forEach { entry ->
                    Text(
                        entry.title.ifBlank { "Untitled" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenEntry(entry.id) }
                            .padding(vertical = 5.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun activityCounts(entries: List<EntryEntity>, days: Int): List<Int> {
    val dayFormat = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val dayKeys = (days - 1 downTo 0).map { offset ->
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            .let { dayFormat.format(it.time) }
    }
    val counts = entries.groupingBy { dayFormat.format(Date(it.updatedAt)) }.eachCount()
    return dayKeys.map { counts[it] ?: 0 }
}

private fun safeColor(hex: String): Color =
    try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: IllegalArgumentException) {
        Color(0xFF164C39)
    }

@Composable
private fun bundleTone(hex: String): Color {
    val tone = safeColor(hex)
    return if (MaterialTheme.colorScheme.background.luminance() < 0.3f) {
        blendColors(tone, Color.White, 0.52f)
    } else {
        tone
    }
}

private fun blendColors(foreground: Color, background: Color, amount: Float): Color {
    val fraction = amount.coerceIn(0f, 1f)
    return Color(
        red = foreground.red * fraction + background.red * (1f - fraction),
        green = foreground.green * fraction + background.green * (1f - fraction),
        blue = foreground.blue * fraction + background.blue * (1f - fraction),
        alpha = 1f,
    )
}

@Composable
private fun TodayTasksCard(
    tasks: List<TodayTaskRow>,
    onOpenEntry: (Long) -> Unit,
    onComplete: (Long) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Today",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${tasks.size} due",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            if (tasks.isEmpty()) {
                Text(
                    "Nothing due today. Add a due date to a checklist task to see it here.",
                    modifier = Modifier.padding(top = 5.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            } else {
                tasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEntry(task.entryId) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = false,
                            onCheckedChange = { onComplete(task.checklistItemId) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                task.text,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "${task.entryTitle} · ${task.sourceTitle}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BundleRow(
    bundle: BundleEntity,
    depth: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val tone = bundleTone(bundle.color)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(150),
        label = "bundle-card-press",
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = blendColors(tone, MaterialTheme.colorScheme.background, 0.12f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .border(2.dp, tone, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(tone),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bundle.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = bundle.description.ifBlank {
                        if (depth == 0) "Bundle" else "Nested bundle"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
            Box {
                TextButton(onClick = { menuOpen = true }) {
                    Text("⋯", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(if (bundle.pinned) "Unpin bundle" else "Pin bundle") },
                        onClick = {
                            menuOpen = false
                            onPin()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename bundle") },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Move bundle") },
                        onClick = {
                            menuOpen = false
                            onMove()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate bundle") },
                        onClick = {
                            menuOpen = false
                            onDuplicate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Archive bundle") },
                        onClick = {
                            menuOpen = false
                            onArchive()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete bundle") },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: EntryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onMove: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(150),
        label = "entry-card-press",
    )
    val typeLabel = when (entry.type) {
        EntryTypes.CHECKLIST -> "Checklist"
        EntryTypes.NUMBERED_LIST -> "Numbered list"
        EntryTypes.CANVAS -> "Canvas"
        else -> "Note"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = blendColors(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.background,
            0.14f,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when (entry.type) {
                        EntryTypes.CHECKLIST -> "✓"
                        EntryTypes.CANVAS -> "✎"
                        else -> "▤"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title.ifBlank { "Untitled" },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = entry.body.trim().ifBlank { typeLabel },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                )
            }
            Box {
                TextButton(onClick = { menuOpen = true }) {
                    Text("⋯", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(if (entry.pinned) "Unpin item" else "Pin item") },
                        onClick = {
                            menuOpen = false
                            onPin()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Move item") },
                        onClick = {
                            menuOpen = false
                            onMove()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate item") },
                        onClick = {
                            menuOpen = false
                            onDuplicate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Archive item") },
                        onClick = {
                            menuOpen = false
                            onArchive()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete item") },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryEditorScreen(
    entry: EntryEntity,
    checklistItems: List<ChecklistItemEntity>,
    canvas: CanvasEntity?,
    availableTags: List<TagEntity>,
    assignedTags: List<TagEntity>,
    reminders: List<ReminderEntity>,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onSave: (EntryEntity) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (ChecklistItemEntity, Boolean) -> Unit,
    onSetTaskDue: (ChecklistItemEntity, Long?) -> Unit,
    onDeleteTask: (ChecklistItemEntity) -> Unit,
    onSetTags: (List<TagEntity>) -> Unit,
    onSetReminder: (ReminderEntity?, Long) -> Unit,
    onDismissReminder: (ReminderEntity) -> Unit,
    onDeleteEntry: () -> Unit,
    onSaveCanvas: (CanvasEntity) -> Unit,
) {
    val context = LocalContext.current
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var body by remember(entry.id) { mutableStateOf(TextFieldValue(entry.body)) }
    var taskText by remember(entry.id) { mutableStateOf("") }
    var deleteTask by remember { mutableStateOf<ChecklistItemEntity?>(null) }
    var readingMode by remember(entry.id) { mutableStateOf(false) }
    var noteTextSize by remember(entry.id) {
        mutableStateOf(entry.textSizeSp.coerceIn(12, 30).toFloat())
    }

    LaunchedEffect(title, body.text, noteTextSize) {
        delay(300)
        if (
            title != entry.title ||
            body.text != entry.body ||
            noteTextSize.toInt() != entry.textSizeSp
        ) {
            onSave(entry.copy(title = title, body = body.text, textSizeSp = noteTextSize.toInt()))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("‹  Back", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = when (entry.type) {
                    EntryTypes.CHECKLIST -> "CHECKLIST"
                    EntryTypes.NUMBERED_LIST -> "NUMBERED LIST"
                    EntryTypes.CANVAS -> "CANVAS"
                    else -> "NOTE"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onDeleteEntry, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("Delete", color = Color(0xFFB3261E))
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Title") },
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            ),
            singleLine = false,
        )
        Spacer(Modifier.height(14.dp))

        if (availableTags.isNotEmpty()) {
            Text(
                text = "Tags",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                availableTags.forEach { tag ->
                    val isAssigned = assignedTags.any { it.id == tag.id }
                    FilterChip(
                        selected = isAssigned,
                        onClick = {
                            val newTags = if (isAssigned) {
                                assignedTags.filterNot { it.id == tag.id }
                            } else {
                                assignedTags + tag
                            }
                            onSetTags(newTags)
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(tag.color))),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(tag.name)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Reminders",
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            TextButton(
                onClick = {
                    showReminderPicker(context, null) { atMillis ->
                        onSetReminder(null, atMillis)
                    }
                },
            ) {
                Text("Add reminder")
            }
        }
        reminders.forEach { reminder ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = java.text.SimpleDateFormat(
                        "EEE, d MMM · HH:mm",
                        Locale.getDefault(),
                    ).format(Date(reminder.scheduledAt)),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                TextButton(
                    onClick = {
                        showReminderPicker(context, reminder) { atMillis ->
                            onSetReminder(reminder, atMillis)
                        }
                    },
                ) {
                    Text("Reschedule", fontSize = 11.sp)
                }
                TextButton(onClick = { onDismissReminder(reminder) }) {
                    Text("Dismiss", color = Color(0xFFB3261E), fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (entry.type == EntryTypes.CANVAS) {
            CanvasEditorScreen(
                entryId = entry.id,
                canvas = canvas,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                onSave = onSaveCanvas,
            )
        } else if (entry.type == EntryTypes.CHECKLIST) {
            Text(
                text = if (checklistItems.isEmpty()) {
                    "Add the first task to this checklist."
                } else {
                    "${checklistItems.count { it.isComplete }} of ${checklistItems.size} complete"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(8.dp))
            checklistItems.forEach { item ->
                ChecklistRow(
                    item = item,
                    onToggle = { complete -> onToggleTask(item, complete) },
                    onSetDue = { dueAt -> onSetTaskDue(item, dueAt) },
                    onDelete = { deleteTask = item },
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = taskText,
                onValueChange = { taskText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("New task") },
                singleLine = true,
                trailingIcon = {
                    TextButton(
                        enabled = taskText.isNotBlank(),
                        onClick = {
                            onAddTask(taskText.trim())
                            taskText = ""
                        },
                    ) {
                        Text("Add")
                    }
                },
            )
        } else {
            if (entry.type == EntryTypes.NOTE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("B", "I", "S", "H1", "H2", "•", "1.", "Quote", "Code").forEach { action ->
                        TextButton(
                            onClick = {
                                body = when (action) {
                                    "B" -> wrapMarkdown(body, "**")
                                    "I" -> wrapMarkdown(body, "*")
                                    "S" -> wrapMarkdown(body, "~~")
                                    "Code" -> wrapMarkdown(body, "`")
                                    "H1" -> prefixMarkdownLine(body, "# ")
                                    "H2" -> prefixMarkdownLine(body, "## ")
                                    "•" -> prefixMarkdownLine(body, "- ")
                                    "1." -> prefixMarkdownLine(body, "1. ")
                                    else -> prefixMarkdownLine(body, "> ")
                                }
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 7.dp,
                                vertical = 2.dp,
                            ),
                        ) {
                            Text(
                                action,
                                fontWeight = if (action == "B" || action.startsWith("H")) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Medium
                                },
                            )
                        }
                    }
                    TextButton(
                        onClick = { readingMode = !readingMode },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 7.dp,
                            vertical = 2.dp,
                        ),
                    ) {
                        Text(if (readingMode) "Edit" else "Read")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { noteTextSize = (noteTextSize - 1f).coerceAtLeast(12f) }) {
                        Text("A−")
                    }
                    Text(
                        "${noteTextSize.toInt()} sp",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                    TextButton(onClick = { noteTextSize = (noteTextSize + 1f).coerceAtMost(30f) }) {
                        Text("A+")
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Auto-saved", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
            if (readingMode && entry.type == EntryTypes.NOTE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    body.text.lines().forEach { line ->
                        val headingLevel = when {
                            line.startsWith("### ") -> 3
                            line.startsWith("## ") -> 2
                            line.startsWith("# ") -> 1
                            else -> 0
                        }
                        val display = when {
                            headingLevel == 3 -> line.removePrefix("### ")
                            headingLevel == 2 -> line.removePrefix("## ")
                            headingLevel == 1 -> line.removePrefix("# ")
                            line.startsWith("- ") -> "• ${line.removePrefix("- ")}"
                            line.startsWith("> ") -> "│ ${line.removePrefix("> ")}"
                            else -> line
                        }
                        Text(
                            text = markdownAnnotated(
                                display,
                                MaterialTheme.colorScheme.secondaryContainer,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = when (headingLevel) {
                                1 -> (noteTextSize + 7).sp
                                2 -> (noteTextSize + 4).sp
                                3 -> (noteTextSize + 2).sp
                                else -> noteTextSize.sp
                            },
                            fontWeight = if (headingLevel > 0) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (line.startsWith("> ")) FontStyle.Italic else FontStyle.Normal,
                            lineHeight = (noteTextSize * 1.5f).sp,
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    placeholder = {
                        Text(
                            if (entry.type == EntryTypes.NUMBERED_LIST) {
                                "Write one item per line"
                            } else {
                                "Start writing…"
                            },
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = noteTextSize.sp,
                        lineHeight = (noteTextSize * 1.5f).sp,
                    ),
                )
            }
        }
        Spacer(Modifier.height(22.dp))
    }

    deleteTask?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTask = null },
            title = { Text("Remove this task?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTask = null
                        onDeleteTask(item)
                    },
                ) {
                    Text("Remove", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTask = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun CanvasEditorScreen(
    entryId: Long,
    canvas: CanvasEntity?,
    modifier: Modifier = Modifier,
    onSave: (CanvasEntity) -> Unit,
) {
    val loadState = remember(entryId, canvas?.entryId) {
        try {
            CanvasLoadState(
                strokes = canvas?.let { decodeCanvasStrokes(it.objectsJson) } ?: emptyList(),
                error = null,
            )
        } catch (_: org.json.JSONException) {
            CanvasLoadState(emptyList(), "This canvas could not be read. Its saved data was left unchanged.")
        } catch (_: IllegalArgumentException) {
            CanvasLoadState(emptyList(), "This canvas contains an invalid colour. Its saved data was left unchanged.")
        }
    }
    var strokes by remember(entryId, canvas?.entryId) { mutableStateOf(loadState.strokes) }
    var redoStrokes by remember(entryId, canvas?.entryId) { mutableStateOf(emptyList<CanvasStroke>()) }
    var activeStroke by remember { mutableStateOf<CanvasStroke?>(null) }
    var selectedTool by remember { mutableStateOf("Pen") }
    var pan by remember(entryId, canvas?.entryId) {
        mutableStateOf(Offset(canvas?.viewportX ?: 0f, canvas?.viewportY ?: 0f))
    }
    var zoom by remember(entryId, canvas?.entryId) {
        mutableStateOf((canvas?.zoom ?: 1f).coerceIn(0.35f, 4f))
    }
    val penColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    LaunchedEffect(strokes, pan, zoom, loadState.error) {
        if (loadState.error != null || (strokes.isEmpty() && canvas == null)) return@LaunchedEffect
        delay(400)
        onSave(
            CanvasEntity(
                entryId = entryId,
                objectsJson = encodeCanvasStrokes(strokes),
                viewportX = pan.x,
                viewportY = pan.y,
                zoom = zoom,
            ),
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Pen", "Marker", "Pan").forEach { tool ->
                FilterChip(
                    selected = selectedTool == tool,
                    onClick = { selectedTool = tool },
                    label = { Text(tool) },
                )
            }
            TextButton(
                enabled = strokes.isNotEmpty(),
                onClick = {
                    redoStrokes = redoStrokes + strokes.last()
                    strokes = strokes.dropLast(1)
                },
            ) {
                Text("Undo")
            }
            TextButton(
                enabled = redoStrokes.isNotEmpty(),
                onClick = {
                    strokes = strokes + redoStrokes.last()
                    redoStrokes = redoStrokes.dropLast(1)
                },
            ) {
                Text("Redo")
            }
            TextButton(
                enabled = zoom > 0.4f,
                onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.35f) },
            ) {
                Text("−")
            }
            Text("${(zoom * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(
                enabled = zoom < 3.9f,
                onClick = { zoom = (zoom * 1.2f).coerceAtMost(4f) },
            ) {
                Text("+")
            }
        }
        loadState.error?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .then(
                    if (loadState.error == null) {
                        Modifier.pointerInput(selectedTool, zoom, pan) {
                            if (selectedTool == "Pan") {
                                detectTransformGestures { _, gesturePan, gestureZoom, _ ->
                                    pan += gesturePan
                                    zoom = (zoom * gestureZoom).coerceIn(0.35f, 4f)
                                }
                            } else {
                                detectDragGestures(
                                    onDragStart = { position ->
                                        val point = Offset(
                                            (position.x - pan.x) / zoom,
                                            (position.y - pan.y) / zoom,
                                        )
                                        val color = if (selectedTool == "Marker") {
                                            Color(0x885B7CFA)
                                        } else {
                                            penColor
                                        }
                                        activeStroke = CanvasStroke(
                                            points = listOf(point),
                                            color = color,
                                            width = if (selectedTool == "Marker") 18f else 4f,
                                        )
                                    },
                                    onDragEnd = {
                                        activeStroke?.let {
                                            strokes = strokes + it
                                            redoStrokes = emptyList()
                                        }
                                        activeStroke = null
                                    },
                                    onDragCancel = { activeStroke = null },
                                ) { change, _ ->
                                    val point = Offset(
                                        (change.position.x - pan.x) / zoom,
                                        (change.position.y - pan.y) / zoom,
                                    )
                                    activeStroke = activeStroke?.let {
                                        it.copy(points = it.points + point)
                                    }
                                    change.consume()
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spacing = 32.dp.toPx()
                var x = (pan.x % spacing + spacing) % spacing
                while (x < size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                    x += spacing
                }
                var y = (pan.y % spacing + spacing) % spacing
                while (y < size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    y += spacing
                }
                (strokes + listOfNotNull(activeStroke)).forEach { stroke ->
                    val points = stroke.points.map { point ->
                        Offset(point.x * zoom + pan.x, point.y * zoom + pan.y)
                    }
                    if (points.size == 1) {
                        drawCircle(
                            color = stroke.color,
                            radius = stroke.width * zoom / 2f,
                            center = points.first(),
                        )
                    } else {
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = path,
                            color = stroke.color,
                            style = Stroke(
                                width = stroke.width * zoom,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            ),
                        )
                    }
                }
            }
            if (loadState.error != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                )
            }
        }
    }
}

private data class CanvasStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float,
)

private data class CanvasLoadState(
    val strokes: List<CanvasStroke>,
    val error: String?,
)

private fun encodeCanvasStrokes(strokes: List<CanvasStroke>): String {
    val array = org.json.JSONArray()
    strokes.forEach { stroke ->
        val points = org.json.JSONArray()
        stroke.points.forEach { point ->
            points.put(org.json.JSONArray().put(point.x).put(point.y))
        }
        array.put(
            org.json.JSONObject()
                .put("color", "#%08X".format(Locale.ROOT, stroke.color.toArgb()))
                .put("width", stroke.width)
                .put("points", points),
        )
    }
    return array.toString()
}

private fun decodeCanvasStrokes(value: String): List<CanvasStroke> {
    val array = org.json.JSONArray(value)
    return List(array.length()) { index ->
        val stroke = array.getJSONObject(index)
        val pointsArray = stroke.getJSONArray("points")
        val points = List(pointsArray.length()) { pointIndex ->
            val point = pointsArray.getJSONArray(pointIndex)
            Offset(point.getDouble(0).toFloat(), point.getDouble(1).toFloat())
        }
        CanvasStroke(
            points = points,
            color = Color(android.graphics.Color.parseColor(stroke.getString("color"))),
            width = stroke.getDouble("width").toFloat().coerceIn(1f, 40f),
        )
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItemEntity,
    onToggle: (Boolean) -> Unit,
    onSetDue: (Long?) -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = item.isComplete, onCheckedChange = onToggle)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(!item.isComplete) }
                    .padding(vertical = 5.dp),
                color = if (item.isComplete) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (item.isComplete) TextDecoration.LineThrough else null,
                fontSize = 15.sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        val current = Calendar.getInstance().apply {
                            item.dueAt?.let(::setTimeInMillis)
                        }
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                val due = Calendar.getInstance().apply {
                                    set(year, month, day, 9, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                onSetDue(due.timeInMillis)
                            },
                            current.get(Calendar.YEAR),
                            current.get(Calendar.MONTH),
                            current.get(Calendar.DAY_OF_MONTH),
                        ).show()
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 0.dp,
                        vertical = 0.dp,
                    ),
                ) {
                    Text(
                        item.dueAt?.let {
                            java.text.SimpleDateFormat("EEE, d MMM", Locale.getDefault())
                                .format(Date(it))
                        } ?: "Add due date",
                        fontSize = 11.sp,
                    )
                }
                if (item.dueAt != null) {
                    TextButton(
                        onClick = { onSetDue(null) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 5.dp,
                            vertical = 0.dp,
                        ),
                    ) {
                        Text("Clear", fontSize = 10.sp)
                    }
                }
            }
        }
        Box {
            TextButton(onClick = { menuOpen = true }) {
                Text("⋯", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Remove task") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

private fun wrapMarkdown(value: TextFieldValue, marker: String): TextFieldValue {
    val start = minOf(value.selection.start, value.selection.end)
    val end = maxOf(value.selection.start, value.selection.end)
    val selected = value.text.substring(start, end)
    val hasMarkers = selected.length >= marker.length * 2 &&
        selected.startsWith(marker) && selected.endsWith(marker)
    val replacement = if (hasMarkers) {
        selected.removePrefix(marker).removeSuffix(marker)
    } else {
        "$marker$selected$marker"
    }
    val updated = value.text.replaceRange(start, end, replacement)
    val selection = if (selected.isEmpty()) {
        TextRange(start + marker.length)
    } else {
        TextRange(start, start + replacement.length)
    }
    return TextFieldValue(updated, selection)
}

private fun prefixMarkdownLine(value: TextFieldValue, prefix: String): TextFieldValue {
    val start = minOf(value.selection.start, value.selection.end)
    val end = maxOf(value.selection.start, value.selection.end)
    val lineStart = if (start == 0) 0 else value.text.lastIndexOf('\n', start - 1) + 1
    val nextLine = value.text.indexOf('\n', end)
    val lineEnd = if (nextLine == -1) value.text.length else nextLine
    val selectedLines = value.text.substring(lineStart, lineEnd)
    val replacedLines = selectedLines.lines().joinToString("\n") { "$prefix$it" }
    val updated = value.text.replaceRange(lineStart, lineEnd, replacedLines)
    val added = replacedLines.length - selectedLines.length
    return TextFieldValue(updated, TextRange(start + prefix.length, (end + added).coerceAtLeast(start + prefix.length)))
}

private fun markdownAnnotated(text: String, codeBackground: Color) = buildAnnotatedString {
    val pattern = Regex("(\\*\\*.+?\\*\\*|~~.+?~~|\\*.+?\\*|`.+?`)")
    var cursor = 0
    pattern.findAll(text).forEach { match ->
        append(text.substring(cursor, match.range.first))
        val token = match.value
        when {
            token.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(token.removePrefix("**").removeSuffix("**"))
            }
            token.startsWith("~~") -> withStyle(
                SpanStyle(textDecoration = TextDecoration.LineThrough),
            ) {
                append(token.removePrefix("~~").removeSuffix("~~"))
            }
            token.startsWith("`") -> withStyle(
                SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = codeBackground,
                ),
            ) {
                append(token.removePrefix("`").removeSuffix("`"))
            }
            else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(token.removePrefix("*").removeSuffix("*"))
            }
        }
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}

@Composable
private fun CreateScreen(
    modifier: Modifier = Modifier,
    parentTitle: String?,
    onCreate: (CreateKind) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(30.dp))
        Text(
            text = if (parentTitle == null) "ON YOUR MIND" else "IN $parentTitle".uppercase(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Create",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Everything you make is saved on this device.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(21.dp))
        CreateKind.entries.forEach { kind ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp)
                    .clickable { onCreate(kind) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EmptyGlyph(
                        when (kind) {
                            CreateKind.Bundle -> "▱"
                            CreateKind.Note -> "▤"
                            CreateKind.Checklist -> "☑"
                            CreateKind.NumberedList -> "≡"
                            CreateKind.Canvas -> "✎"
                        },
                    )
                    Spacer(Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = kind.label,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = when (kind) {
                                CreateKind.Bundle -> "Group related notes and lists"
                                CreateKind.Note -> "Capture an idea or write something down"
                                CreateKind.Checklist -> "Keep track of tasks and plans"
                                CreateKind.NumberedList -> "Organize items in order"
                                CreateKind.Canvas -> "Draw and save an infinite-feeling sketch"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    Text("+", color = MaterialTheme.colorScheme.primary, fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
private fun TagManagerDialog(
    tags: List<TagEntity>,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
    onDelete: (TagEntity) -> Unit,
) {
    val palette = listOf(
        "#4D8065",
        "#D08A55",
        "#6F78B8",
        "#C65B69",
        "#3D8D98",
        "#A1844F",
    )
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(palette.first()) }
    val duplicateName = tags.any { it.name.equals(name.trim(), ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage tags") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (tags.isEmpty()) {
                    Text(
                        text = "Add tags to organize and filter this bundle.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                } else {
                    tags.forEach { tag ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(tag.color))),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = tag.name,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                            )
                            TextButton(onClick = { onDelete(tag) }) {
                                Text("Delete", color = Color(0xFFB3261E), fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("New tag") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    palette.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(27.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(swatch)))
                                .clickable { color = swatch },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (color == swatch) {
                                Text("✓", color = Color.White, fontSize = 15.sp)
                            }
                        }
                    }
                }
                if (duplicateName) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "A tag with this name already exists.",
                        color = Color(0xFFB3261E),
                        fontSize = 12.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !duplicateName,
                onClick = {
                    onAdd(name.trim(), color)
                    name = ""
                },
            ) {
                Text("Add tag")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun EmptyLibraryCard(isRoot: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyGlyph(if (isRoot) "⌂" else "▱")
            Spacer(Modifier.height(13.dp))
            Text(
                text = if (isRoot) "Your Folio starts here" else "This bundle is empty",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isRoot) {
                    "Create a bundle, note, or list. Your content is stored locally on this device."
                } else {
                    "Add a nested bundle, note, or list to get started."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, trailing: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        trailing?.let {
            Text(text = it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "f",
                color = Color.White,
                fontSize = 23.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "folio",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "A fresh page",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun EmptySection(
    modifier: Modifier = Modifier,
    eyebrow: String,
    title: String,
    message: String,
    glyph: String,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(34.dp))
        Text(
            text = eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(18.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyGlyph(glyph)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Nothing here yet",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modifier: Modifier = Modifier,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    accentColor: String,
    onAccentColorChange: (String) -> Unit,
    backgroundColor: String,
    onBackgroundColorChange: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(34.dp))
        Text(
            text = "MAKE IT YOURS",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Settings",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(18.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Appearance",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "Theme",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    listOf("system", "light", "dark", "oled").forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                ColorSettingRow(
                    title = "Accent colour",
                    color = accentColor,
                    onClick = { pickerTarget = "accent" },
                )
                ColorSettingRow(
                    title = "App background",
                    color = backgroundColor,
                    onClick = { pickerTarget = "background" },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        SettingsCard(
            title = "Backup and restore",
            message = "Backups include your database, appearance settings, and attached files. Each attachment is limited to 512 MB and total attachments to 1 GB. Restore copies files into Folio’s private storage.",
            onExport = onExportBackup,
            onImport = { confirmRestore = true },
        )
    }

    pickerTarget?.let { target ->
        val current = if (target == "accent") accentColor else backgroundColor
        FolioColorPicker(
            initialColor = current,
            onDismiss = { pickerTarget = null },
            onSelect = { color ->
                if (target == "accent") onAccentColorChange(color) else onBackgroundColorChange(color)
                pickerTarget = null
            },
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Replace Folio data?") },
            text = {
                Text("Restoring replaces the current Folio database. Export a backup first if you may need today's data.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestore = false
                        onImportBackup()
                    },
                ) {
                    Text("Choose backup")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ColorSettingRow(
    title: String,
    color: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(android.graphics.Color.parseColor(color))),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
        )
        Text(color.uppercase(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

@Composable
private fun FolioColorPicker(
    initialColor: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val vibeShades = listOf(
        "#8BE8E5", "#55DFE0", "#1FD5D6", "#11B9B5", "#159F98", "#087E77",
        "#83D3B8", "#20C58B", "#238FC1", "#7050B5", "#D08A55", "#C85443",
    )
    val matching = listOf("#E40717", "#E76F7B", "#E99A00", "#EDC56C", "#DF078D", "#DF69BD")
    val initialArgb = android.graphics.Color.parseColor(initialColor)
    val initialHsv = FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
    var mode by remember { mutableStateOf("vibe") }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var hex by remember { mutableStateOf(initialColor) }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var saturation by remember { mutableStateOf(initialHsv[1]) }
    var brightness by remember { mutableStateOf(initialHsv[2]) }
    val validHex = hex.matches(Regex("^#[0-9a-fA-F]{6}$"))

    fun updateHsv(newHue: Float, newSaturation: Float, newBrightness: Float) {
        hue = newHue
        saturation = newSaturation
        brightness = newBrightness
        val argb = android.graphics.Color.HSVToColor(
            floatArrayOf(newHue, newSaturation, newBrightness),
        )
        selectedColor = "#%06X".format(Locale.ROOT, 0xFFFFFF and argb)
        hex = selectedColor
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select colour") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(android.graphics.Color.parseColor(selectedColor)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Preview", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("vibe", "exact").forEach { pickerMode ->
                        FilterChip(
                            selected = mode == pickerMode,
                            onClick = { mode = pickerMode },
                            label = { Text(pickerMode.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                if (mode == "vibe") {
                    Text("Shades and similar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    SwatchRows(vibeShades, selectedColor) { color ->
                        selectedColor = color
                        hex = color
                        val hsv = FloatArray(3)
                        android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(color), hsv)
                        hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2]
                    }
                    Text("Matching", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    SwatchRows(matching, selectedColor) { color ->
                        selectedColor = color
                        hex = color
                        val hsv = FloatArray(3)
                        android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(color), hsv)
                        hue = hsv[0]
                        saturation = hsv[1]
                        brightness = hsv[2]
                    }
                    Text("Hue", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    androidx.compose.material3.Slider(
                        value = hue,
                        onValueChange = { updateHsv(it, saturation, brightness) },
                        valueRange = 0f..360f,
                    )
                } else {
                    OutlinedTextField(
                        value = hex,
                        onValueChange = {
                            hex = it
                            if (it.matches(Regex("^#[0-9a-fA-F]{6}$"))) {
                                selectedColor = it.uppercase()
                                val hsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(
                                    android.graphics.Color.parseColor(it),
                                    hsv,
                                )
                                hue = hsv[0]
                                saturation = hsv[1]
                                brightness = hsv[2]
                            }
                        },
                        label = { Text("Hex colour") },
                        singleLine = true,
                        isError = !validHex,
                    )
                    Text("Hue", fontSize = 12.sp)
                    androidx.compose.material3.Slider(
                        value = hue,
                        onValueChange = { updateHsv(it, saturation, brightness) },
                        valueRange = 0f..360f,
                    )
                    Text("Saturation", fontSize = 12.sp)
                    androidx.compose.material3.Slider(
                        value = saturation,
                        onValueChange = { updateHsv(hue, it, brightness) },
                    )
                    Text("Brightness", fontSize = 12.sp)
                    androidx.compose.material3.Slider(
                        value = brightness,
                        onValueChange = { updateHsv(hue, saturation, it) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = validHex,
                onClick = { onSelect(selectedColor.uppercase()) },
            ) {
                Text("Select colour")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun SwatchRows(
    colors: List<String>,
    selectedColor: String,
    onSelect: (String) -> Unit,
) {
    colors.chunked(6).forEach { row ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            row.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(color)))
                        .clickable { onSelect(color) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (color.equals(selectedColor, ignoreCase = true)) {
                        Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    message: String,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Text("Export")
                }
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Text("Restore")
                }
            }
        }
    }
}

@Composable
private fun EmptyGlyph(glyph: String) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 25.sp,
            lineHeight = 27.sp,
        )
    }
}

@Composable
private fun FilesScreen(
    repository: FolioRepository,
    modifier: Modifier = Modifier,
    onImport: () -> Unit,
    onSaveRecording: (File, String) -> Unit,
    onOpen: (AttachmentEntity) -> Unit,
    onDelete: (AttachmentEntity) -> Unit,
) {
    val attachments by repository.observeAttachments().collectAsState(initial = emptyList())
    var filter by rememberSaveable { mutableStateOf("All") }
    val filtered = attachments.filter { attachment ->
        when (filter) {
            "Images" -> attachment.mimeType.startsWith("image/")
            "Audio" -> attachment.mimeType.startsWith("audio/")
            "Video" -> attachment.mimeType.startsWith("video/")
            "Documents" -> !attachment.mimeType.startsWith("image/") &&
                !attachment.mimeType.startsWith("audio/") &&
                !attachment.mimeType.startsWith("video/")
            else -> true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(30.dp))
        Text(
            text = "YOUR LIBRARY",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Files",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Imported files stay in their original location. Folio keeps permission to open them.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(17.dp))
        Button(
            onClick = onImport,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Import files")
        }
        Spacer(Modifier.height(10.dp))
        VoiceRecorderCard(onSave = onSaveRecording)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("All", "Images", "Audio", "Video", "Documents").forEach { type ->
                FilterChip(
                    selected = filter == type,
                    onClick = { filter = type },
                    label = { Text(type) },
                )
            }
        }
        SectionHeading(
            title = "Your files",
            trailing = "${filtered.size} · ${formatBytes(attachments.sumOf { it.sizeBytes })}",
        )
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            EmptyLibraryCard(isRoot = false)
        } else {
            filtered.forEach { attachment ->
                FileRow(
                    attachment = attachment,
                    onOpen = { onOpen(attachment) },
                    onDelete = { onDelete(attachment) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun VoiceRecorderCard(onSave: (File, String) -> Unit) {
    val context = LocalContext.current
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var playback by remember { mutableStateOf<MediaPlayer?>(null) }
    var recording by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var previewing by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableStateOf(0) }
    var recordingName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun startRecording() {
        val directory = File(context.filesDir, "recordings")
        if (!directory.exists() && !directory.mkdirs()) {
            errorMessage = "Folio could not create its private recordings folder."
            return
        }
        val file = File(directory, "voice-${System.currentTimeMillis()}.m4a")
        val newRecorder = createMediaRecorder(context)
        try {
            newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setAudioEncodingBitRate(128000)
            newRecorder.setAudioSamplingRate(44100)
            newRecorder.setOutputFile(file.absolutePath)
            newRecorder.prepare()
            newRecorder.start()
            recorder = newRecorder
            recordingFile = file
            recordingName = "Voice note"
            elapsedSeconds = 0
            recording = true
            paused = false
            errorMessage = null
        } catch (error: Exception) {
            newRecorder.release()
            file.delete()
            errorMessage = "Recording could not start: ${error.message ?: "microphone unavailable"}"
        }
    }

    fun stopRecording() {
        val current = recorder
        val file = recordingFile
        try {
            current?.stop()
            recording = false
            paused = false
            if (file == null || file.length() == 0L) {
                file?.delete()
                recordingFile = null
                errorMessage = "The recording was empty. Try speaking closer to the microphone."
            } else {
                errorMessage = null
            }
        } catch (error: RuntimeException) {
            file?.delete()
            recordingFile = null
            recording = false
            paused = false
            errorMessage = "The recording could not be finalized: ${error.message ?: "audio data was unavailable"}"
        } finally {
            current?.release()
            recorder = null
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startRecording() else {
            errorMessage = "Microphone permission is required to record a voice note."
        }
    }
    val currentRecorder by rememberUpdatedState(recorder)
    val currentRecordingFile by rememberUpdatedState(recordingFile)
    val isRecording by rememberUpdatedState(recording)
    val currentPlayback by rememberUpdatedState(playback)
    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) {
                try {
                    currentRecorder?.stop()
                } catch (_: RuntimeException) {
                    currentRecordingFile?.delete()
                }
                currentRecordingFile?.delete()
            }
            currentRecorder?.release()
            currentPlayback?.release()
        }
    }
    LaunchedEffect(recording, paused) {
        while (recording && !paused) {
            delay(1000)
            elapsedSeconds += 1
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Voice notes",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (recording) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCE4545)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (paused) "Paused" else "Recording",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
            }
            if (recording) {
                Text(
                    "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                    modifier = Modifier.padding(top = 5.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val current = recorder ?: return@OutlinedButton
                            if (paused) {
                                current.resume()
                            } else {
                                current.pause()
                            }
                            paused = !paused
                        },
                    ) {
                        Text(if (paused) "Resume" else "Pause")
                    }
                    Button(
                        onClick = ::stopRecording,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Text("Stop")
                    }
                }
            } else if (recordingFile == null) {
                Text(
                    "Recorded only on this device. Folio does not upload audio.",
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                TextButton(
                    onClick = {
                        if (
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            startRecording()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                ) {
                    Text("Start recording")
                }
            } else {
                OutlinedTextField(
                    value = recordingName,
                    onValueChange = { recordingName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Recording name") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !previewing,
                        onClick = {
                            val file = recordingFile ?: return@OutlinedButton
                            try {
                                val player = MediaPlayer().apply {
                                    setDataSource(file.absolutePath)
                                    setOnCompletionListener {
                                        it.release()
                                        playback = null
                                        previewing = false
                                    }
                                    prepare()
                                    start()
                                }
                                playback = player
                                previewing = true
                            } catch (error: Exception) {
                                playback?.release()
                                playback = null
                                errorMessage = "Preview failed: ${error.message ?: "audio could not be played"}"
                            }
                        },
                    ) {
                        Text(if (previewing) "Playing…" else "Preview")
                    }
                    Button(
                        enabled = recordingName.isNotBlank(),
                        onClick = {
                            val file = recordingFile ?: return@Button
                            playback?.release()
                            playback = null
                            previewing = false
                            onSave(file, recordingName.trim())
                            recordingFile = null
                        },
                    ) {
                        Text("Save to Files")
                    }
                    TextButton(
                        onClick = {
                            playback?.release()
                            playback = null
                            recordingFile?.delete()
                            recordingFile = null
                            previewing = false
                        },
                    ) {
                        Text("Discard")
                    }
                }
            }
            errorMessage?.let { message ->
                Text(
                    message,
                    modifier = Modifier.padding(top = 5.dp),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun createMediaRecorder(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()

@Composable
private fun FileRow(
    attachment: AttachmentEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(start = 13.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmptyGlyph(
                when {
                    attachment.mimeType.startsWith("image/") -> "▧"
                    attachment.mimeType.startsWith("audio/") -> "♫"
                    attachment.mimeType.startsWith("video/") -> "▶"
                    else -> "▤"
                },
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${attachment.mimeType} · ${formatBytes(attachment.sizeBytes)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            }
            Box {
                TextButton(onClick = { menuOpen = true }) {
                    Text("⋯", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Open") },
                        onClick = {
                            menuOpen = false
                            onOpen()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Remove from Folio") },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsScreen(
    repository: FolioRepository,
    modifier: Modifier = Modifier,
    onCreateTracker: (String, String, String, Double) -> Unit,
    onLogValue: (TrackerEntity, Double) -> Unit,
    onDeleteTracker: (TrackerEntity) -> Unit,
    onDeleteLog: (TrackerLogEntity) -> Unit,
) {
    val trackers by repository.observeTrackers().collectAsState(initial = emptyList())
    var addTracker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(30.dp))
        Text(
            text = "YOUR ACTIVITY",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Insights",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Charts use your actual tracker logs; empty periods stay empty.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(18.dp))
        SectionHeading(
            title = "Trackers",
            trailing = "${trackers.size} tracked",
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { addTracker = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Create tracker")
        }
        Spacer(Modifier.height(12.dp))
        if (trackers.isEmpty()) {
            EmptyLibraryCard(isRoot = false)
        } else {
            trackers.forEach { tracker ->
                TrackerCard(
                    repository = repository,
                    tracker = tracker,
                    onLog = { value -> onLogValue(tracker, value) },
                    onDelete = { onDeleteTracker(tracker) },
                    onDeleteLog = onDeleteLog,
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (addTracker) {
        CreateTrackerDialog(
            onDismiss = { addTracker = false },
            onCreate = { name, kind, unit, goal ->
                addTracker = false
                onCreateTracker(name, kind, unit, goal)
            },
        )
    }
}

@Composable
private fun TrackerCard(
    repository: FolioRepository,
    tracker: TrackerEntity,
    onLog: (Double) -> Unit,
    onDelete: () -> Unit,
    onDeleteLog: (TrackerLogEntity) -> Unit,
) {
    val logs by repository.observeTrackerLogs(tracker.id).collectAsState(initial = emptyList())
    var showLogDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val dailyValues = (6 downTo 0).map { offset ->
        val date = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -offset)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = date.timeInMillis
        val end = start + 24 * 60 * 60 * 1000L
        logs.filter { it.loggedAt in start until end }.sumOf { it.value }
    }
    val total = logs.sumOf { it.value }
    val maxValue = dailyValues.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val chartPrimary = MaterialTheme.colorScheme.primary
    val chartEmpty = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tracker.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${tracker.kind.replaceFirstChar { it.uppercase() }} · ${tracker.unit.ifBlank { "count" }}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                TextButton(onClick = { showDeleteDialog = true }) {
                    Text("Delete", color = Color(0xFFB3261E), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "All-time total  ${"%.1f".format(Locale.getDefault(), total)} ${tracker.unit}",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (tracker.goal > 0) {
                Text(
                    text = "Daily goal  ${tracker.goal} ${tracker.unit}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .padding(top = 8.dp, bottom = 4.dp),
            ) {
                val gap = 7.dp.toPx()
                val barWidth = (size.width - gap * 6) / 7
                dailyValues.forEachIndexed { index, value ->
                    val barHeight = (size.height * (value / maxValue).toFloat()).coerceAtLeast(
                        if (value > 0) 3.dp.toPx() else 0f,
                    )
                    drawRoundRect(
                        color = if (value > 0) chartPrimary else chartEmpty,
                        topLeft = androidx.compose.ui.geometry.Offset(
                            x = index * (barWidth + gap),
                            y = size.height - barHeight,
                        ),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
                    )
                }
            }
            Text(
                text = "Past 7 days · ${logs.size} log${if (logs.size == 1) "" else "s"}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
            )
            if (logs.isEmpty()) {
                Text(
                    text = "No values logged yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                logs.take(3).forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${"%.1f".format(Locale.getDefault(), log.value)} ${tracker.unit} · " +
                                java.text.SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
                                    .format(Date(log.loggedAt)),
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                        TextButton(onClick = { onDeleteLog(log) }) {
                            Text("×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { showLogDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Log value")
            }
        }
    }

    if (showLogDialog) {
        LogTrackerValueDialog(
            tracker = tracker,
            onDismiss = { showLogDialog = false },
            onSave = { value ->
                showLogDialog = false
                onLog(value)
            },
        )
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${tracker.name}?") },
            text = { Text("This also deletes its recorded values.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) {
                    Text("Delete", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CreateTrackerDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Double) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("number") }
    var unit by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var kindMenu by remember { mutableStateOf(false) }
    val validGoal = goal.isBlank() || goal.toDoubleOrNull() != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New tracker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
                Box {
                    OutlinedButton(onClick = { kindMenu = true }) {
                        Text("Type: ${kind.replaceFirstChar { it.uppercase() }}")
                    }
                    DropdownMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
                        listOf("boolean", "counter", "duration", "number", "status", "rating", "percentage")
                            .forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.replaceFirstChar { it.uppercase() }) },
                                    onClick = {
                                        kind = option
                                        kindMenu = false
                                    },
                                )
                            }
                    }
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (minutes, episodes...)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("Optional daily goal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = !validGoal,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && validGoal,
                onClick = { onCreate(name.trim(), kind, unit.trim(), goal.toDoubleOrNull() ?: 0.0) },
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun LogTrackerValueDialog(
    tracker: TrackerEntity,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    var value by remember { mutableStateOf(if (tracker.kind == "boolean") "1" else "") }
    val parsed = value.toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log ${tracker.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tracker.kind == "boolean") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = value == "1",
                            onClick = { value = "1" },
                            label = { Text("Done") },
                        )
                        FilterChip(
                            selected = value == "0",
                            onClick = { value = "0" },
                            label = { Text("Not done") },
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("Value ${tracker.unit}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = parsed == null,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsed != null,
                onClick = { parsed?.let(onSave) },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${"%.1f".format(Locale.getDefault(), bytes / 1024.0)} KB"
    else -> "${"%.1f".format(Locale.getDefault(), bytes / (1024.0 * 1024.0))} MB"
}

private fun deletePrivateVoiceRecording(context: Context, attachment: AttachmentEntity) {
    val uri = Uri.parse(attachment.uri)
    if (
        attachment.mimeType != "audio/mp4" ||
        uri.authority != "${context.packageName}.fileprovider"
    ) {
        return
    }
    val fileName = uri.lastPathSegment
        ?.takeIf { it.matches(Regex("^voice-[0-9]+\\.m4a$")) }
        ?: return
    val directory = File(context.filesDir, "recordings").canonicalFile
    val file = File(directory, fileName).canonicalFile
    if (file.parentFile == directory && file.exists() && !file.delete()) {
        throw java.io.IOException("Folio could not delete the local file.")
    }
}

private fun showReminderPicker(
    context: Context,
    current: ReminderEntity?,
    onPicked: (Long) -> Unit,
) {
    val calendar = Calendar.getInstance().apply {
        current?.let { timeInMillis = it.scheduledAt }
    }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    calendar.set(year, month, day, hour, minute, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    onPicked(calendar.timeInMillis)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                android.text.format.DateFormat.is24HourFormat(context),
            ).show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH),
    ).show()
}

private fun persistReminder(
    request: PendingReminder,
    repository: FolioRepository,
    context: Context,
    scope: CoroutineScope,
    snackbar: SnackbarHostState,
) {
    scope.launch {
        if (request.atMillis <= System.currentTimeMillis()) {
            snackbar.showSnackbar("Choose a reminder time in the future.")
            return@launch
        }
        try {
            val id = request.existing?.id ?: repository.addReminder(
                entryId = request.entry.id,
                scheduledAt = request.atMillis,
                message = "",
            )
            request.existing?.let {
                repository.updateReminder(it.copy(scheduledAt = request.atMillis, enabled = true))
            }
            FolioReminderWorker.schedule(
                context = context,
                id = id,
                atMillis = request.atMillis,
                title = request.entry.title,
                message = request.existing?.message.orEmpty(),
            )
            snackbar.showSnackbar("Reminder saved.")
        } catch (_: Exception) {
            snackbar.showSnackbar("Could not save this reminder.")
        }
    }
}

private fun readAttachmentDetails(
    resolver: ContentResolver,
    uri: Uri,
): Pair<String, Long> {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Attachment"
    var size = 0L
    resolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
        null,
        null,
        null,
    )?.use { cursor: Cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                size = cursor.getLong(sizeIndex)
            }
        }
    }
    return name to size
}

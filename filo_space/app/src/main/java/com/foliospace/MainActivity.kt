@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class,androidx.compose.foundation.ExperimentalFoundationApi::class,androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.foliospace
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.*
import androidx.compose.runtime.*

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.conflate
import androidx.compose.ui.semantics.contentDescription

import android.Manifest
import android.app.Activity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.core.widget.doAfterTextChanged
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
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

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.animateContentSize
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
import kotlin.math.roundToInt
import kotlin.math.max

private enum class Destination(val title: String, val glyph: String) {
    Home("Home", "⌂"),
    Files("Files", "▤"),
    Create("Create", "+"),
    Insights("Insights", "◔"),
    Settings("Settings", "⚙"),
}

private enum class CreateKind(val label: String, val type: String?) {
    Bundle("Stack", null),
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
    internal val tapCheck by lazy { TapCheck(window) }

    override fun dispatchTouchEvent(event:android.view.MotionEvent):Boolean {
        tapCheck.touch(event)
        return super.dispatchTouchEvent(event)
    }


    private var linkPoll:kotlinx.coroutines.Job?=null
    override fun onStart(){
        super.onStart()
        PCLink.foreground=true;launchLink(applicationContext)
        PCLink.modified()
        linkPoll=widgetScope.launch{
            launch{PCLink.watch(applicationContext)}
            while(true){
                if(PCLink.linked(applicationContext))PCLink.sync(applicationContext)
                val edit=kotlinx.coroutines.withTimeoutOrNull(if(PCLink.state.value.message.startsWith("Up to date"))20000L else 4000L){PCLink.wake.receive()}
                if(edit!=null)delay(110)
            }
        }
    }

    override fun onStop() {
        linkPoll?.cancel()
        PCLink.foreground=false
        if(PCLink.linked(applicationContext)) widgetScope.launch{delay(650);PCLink.modified();PCLink.sync(applicationContext)}

        tapCheck.finish()
        super.onStop()
        val ctx=applicationContext
        widgetScope.launch { refreshWidgets(ctx) }
    }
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
    var themeMode by remember {
        mutableStateOf(preferences.getString("theme", "system") ?: "system")
    }
    var accentColor by remember {
        mutableStateOf(preferences.getString("accent", "#6656AE") ?: "#6656AE")
    }
    var backgroundColor by remember {
        mutableStateOf(preferences.getString("background", "#FFFFFF") ?: "#FFFFFF")
    }

    val motion by option("motion","Smooth")
    val systemScale=rememberCoroutineScope().coroutineContext[androidx.compose.ui.MotionDurationScale]?.scaleFactor ?: 1f
    androidx.compose.runtime.CompositionLocalProvider(LocalMotion provides if(systemScale<=0f||!android.animation.ValueAnimator.areAnimatorsEnabled())"Reduced" else motion) {
      FolioTheme(themeMode, accentColor, backgroundColor) { PanelHost {
        DeveloperIntro()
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
      } }
    }
}

internal val LocalMotion=androidx.compose.runtime.compositionLocalOf { "Smooth" }

@Composable
private fun motionTime(ms:Int)=when(LocalMotion.current){
    "Reduced" -> 0
    "Quick" -> ms*2/3
    else -> ms
}

@Composable
internal fun FolioTheme(
    themeMode: String,
    accentHex: String,
    backgroundHex: String,
    content: @Composable () -> Unit,
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val oled = themeMode == "oled"
    val target = when {
        oled -> Color.Black
        themeMode == "dark" || (themeMode == "system" && systemDark) -> Color(0xFF15191D)
        themeMode == "light" || themeMode == "system" -> Color(0xFFF6F7F5)
        else -> safeColor(backgroundHex)
    }
    val dark = target.luminance() < 0.18f
    val background=target
    val accent=remember(accentHex,target){readableAccent(safeColor(accentHex),target)}
    val ink = if (dark) Color.White else if (target.luminance()<0.36f) Color.Black else Color(0xFF283332)
    val muted = blendColors(ink,background,0.71f)
    val line = blendColors(ink,background,0.16f)
    val surface = if(oled)Color(0xFF171717) else paperTone(background)
    val softAccent = surface
    val context = LocalContext.current
    LaunchedEffect(target, dark) {
        (context as? Activity)?.window?.let { win ->
            win.statusBarColor = target.toArgb()
            win.navigationBarColor = target.toArgb()
            androidx.core.view.WindowCompat.getInsetsController(win,win.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val face by option("face", "Rubik")
    val rubik = remember(face){ when (face) {
        "Apple Style" -> FontFamily(Font(R.font.inter400,FontWeight.W400),Font(R.font.inter500,FontWeight.W500),Font(R.font.inter600,FontWeight.W600),Font(R.font.inter700,FontWeight.W700))
        "DM Sans" -> FontFamily(Font(R.font.dmsans))
        "System" -> FontFamily.Default
        else -> FontFamily(Font(R.font.rubik400, FontWeight.W400),Font(R.font.rubik500, FontWeight.W500),Font(R.font.rubik600, FontWeight.W600),Font(R.font.rubik700, FontWeight.W700),Font(R.font.rubik800, FontWeight.W800))
    }
    }
    val baseTypography = MaterialTheme.typography
    val folioTypography = remember(baseTypography,rubik) { baseTypography.copy(
        displayLarge = baseTypography.displayLarge.copy(fontFamily = rubik, letterSpacing=0.sp),
        displayMedium = baseTypography.displayMedium.copy(fontFamily = rubik, letterSpacing=0.sp),
        displaySmall = baseTypography.displaySmall.copy(fontFamily = rubik, letterSpacing=0.sp),
        headlineLarge = baseTypography.headlineLarge.copy(fontFamily = rubik, letterSpacing=0.sp),
        headlineMedium = baseTypography.headlineMedium.copy(fontFamily = rubik, letterSpacing=0.sp),
        headlineSmall = baseTypography.headlineSmall.copy(fontFamily = rubik, letterSpacing=0.sp),
        titleLarge = baseTypography.titleLarge.copy(fontFamily = rubik, letterSpacing=0.sp),
        titleMedium = baseTypography.titleMedium.copy(fontFamily = rubik, letterSpacing=0.sp),
        titleSmall = baseTypography.titleSmall.copy(fontFamily = rubik, letterSpacing=0.sp),
        bodyLarge = baseTypography.bodyLarge.copy(fontFamily = rubik, letterSpacing=0.sp),
        bodyMedium = baseTypography.bodyMedium.copy(fontFamily = rubik, letterSpacing=0.sp),
        bodySmall = baseTypography.bodySmall.copy(fontFamily = rubik, letterSpacing=0.sp),
        labelLarge = baseTypography.labelLarge.copy(fontFamily = rubik, letterSpacing=0.sp),
        labelMedium = baseTypography.labelMedium.copy(fontFamily = rubik, letterSpacing=0.sp),
        labelSmall = baseTypography.labelSmall.copy(fontFamily = rubik, letterSpacing=0.sp),
    ) }

    MaterialTheme(
        colorScheme = (if (dark) androidx.compose.material3.darkColorScheme() else androidx.compose.material3.lightColorScheme()).copy(
            primary = accent,
            onPrimary = if (accent.luminance() > 0.18f) Color.Black else Color.White,
            background = background,
            onBackground = ink, secondary = accent, tertiary = accent,
            primaryContainer = softAccent, onPrimaryContainer = ink,
            surfaceContainer = surface, surfaceContainerLow = surface,
            surfaceContainerHigh = surface, surfaceContainerHighest = surface,
            surfaceContainerLowest = background, surfaceVariant = surface,
            onSecondaryContainer = ink, surfaceTint = surface, outline = muted,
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
    hidden:Boolean, selected: Destination,
    themeMode: String,
    accentColor: String,
    onSelect: (Destination) -> Unit,
) {
    val c=MaterialTheme.colorScheme
    val ink=c.primary
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=15.dp,vertical=9.dp),contentAlignment=Alignment.BottomCenter){
        Surface(Modifier.retreat(hidden).widthIn(max=450.dp).fillMaxWidth(),shape=CircleShape,
            color=blendColors(c.surface,c.background,.55f),shadowElevation=3.dp) {
            Row(Modifier.padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
                Destination.entries.filter{it!=Destination.Create}.forEach{d->
                    val active=selected==d
                    val fade by animateFloatAsState(if(active)1f else 0f,tween(motionTime(150)),label="Tab")
                    Column(Modifier.weight(1f).clip(CircleShape).pressClick{onSelect(d)},horizontalAlignment=Alignment.CenterHorizontally){
                        Box(Modifier.widthIn(max=60.dp).fillMaxWidth(.9f).height(34.dp).clip(CircleShape),contentAlignment=Alignment.Center){
                            Mark(d.title,c.onSurface)
                            Box(Modifier.matchParentSize().graphicsLayer{alpha=fade}.background(ink),contentAlignment=Alignment.Center){
                                Mark(d.title,onFill(ink))
                            }
                        }
                        Text(d.title,fontSize=12.sp,lineHeight=18.sp,fontWeight=if(active)FontWeight.SemiBold else FontWeight.Medium,
                            color=if(active)ink else c.onSurface,maxLines=1)
                    }
                }
                Box(Modifier.size(56.dp).clip(CircleShape).background(ink).semantics{contentDescription="Create"}.pressClick{onSelect(Destination.Create)},contentAlignment=Alignment.Center){
                    Mark("Create",onFill(ink))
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
    val route=(context as? Activity)?.intent?.getStringExtra("route")
    var selected by rememberSaveable { mutableStateOf(if (route=="insights") Destination.Insights else Destination.Home) }
    var capture by rememberSaveable { mutableStateOf(route=="capture") }
    DisposableEffect(repository) {
        val db=FolioDatabase.getInstance(context)
        val ctx=context.applicationContext
        // Room's addObserver can block while it installs SQLite triggers. Collect this
        // flow on IO so neither registration nor removal stalls the Activity thread.
        val preferences=ctx.getSharedPreferences("folio_preferences",0)
        val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{_,key->
            if(key=="heat" || key=="includeNotes" || key=="rollover")widgetScope.launch{refreshWidgets(ctx)}
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        val job=widgetScope.launch {
            db.invalidationTracker.createFlow("entries","bundles","checklist_items","trackers","tracker_logs","status_events","tags","entry_tags","canvases")
                .conflate().collect {
                    PCLink.modified()
                    delay(180)
                    refreshWidgets(ctx)
                }
        }
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener);job.cancel() }
    }
    var bundlePath by rememberSaveable { mutableStateOf(listOfNotNull((context as? Activity)?.intent?.getLongExtra("folioStack",0L)?.takeIf{it>0})) }
    var activeEntryId by rememberSaveable {
        mutableStateOf((context as? Activity)?.intent?.getLongExtra("folioEntry", -1L)?.takeIf { it > 0L })
    }
    val directoryState=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var showKinds by remember { mutableStateOf(false) }
    var createTarget by remember { mutableStateOf<Long?>(null) }
    var createTag by remember { mutableStateOf<Long?>(null) }
    var createKind by remember { mutableStateOf<CreateKind?>(null) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var bundleToDelete by remember { mutableStateOf<BundleEntity?>(null) }
    var bundleToEdit by remember { mutableStateOf<BundleEntity?>(null) }

    var entryToDelete by remember { mutableStateOf<EntryEntity?>(null) }
    var pendingReminder by remember { mutableStateOf<PendingReminder?>(null) }
    LaunchedEffect(repository) {
        withContext(Dispatchers.IO) {
        repository.snapshotReminders().filter { it.enabled && it.scheduledAt > System.currentTimeMillis() }.forEach { reminder ->
            repository.dao.liveEntry(reminder.entryId)?.let { entry ->
                FolioReminderWorker.schedule(context, reminder.id, reminder.scheduledAt, entry.title.take(500), reminder.message.take(500))
            }
        }
    }
    }
    val currentBundleId = bundlePath.lastOrNull()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(snackbar){PCLink.alerts.collect{snackbar.showSnackbar(it)}}
    val scope = rememberCoroutineScope()
    if (capture) {
        var draft by rememberSaveable { mutableStateOf("") }
        AlertDialog(onDismissRequest={capture=false},title={Text("Quick capture")},text={
            SoftField("New note",draft,{draft=it},multi=true)
        },confirmButton={
            PressTextButton(enabled=draft.isNotBlank(),onClick={
                val text=draft.trim()
                capture=false
                scope.launch {
                    val id=repository.dao.insertEntry(EntryEntity(title=text.lineSequence().first().take(72),body=text,type=EntryTypes.NOTE))
                    activeEntryId=id
                }
            }) { Text("Save note") }
        },dismissButton={PressTextButton(onClick={capture=false}) { Text("Cancel") }})
    }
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
                    withContext(Dispatchers.IO) {
                        if(PCLink.linked(context))PCLink.disconnect(context)
                        FolioBackup.restore(context, uri)
                    }
                    android.widget.Toast.makeText(context, "Backup restored", 0).show()
                    (context as? Activity)?.recreate()
                } catch (error: Exception) {
                    snackbar.showSnackbar(
                        "Restore failed: ${error.message ?: "The backup could not be restored."}",
                    )
                }
            }
        }
    }
    val editor=key(activeEntryId) {
        remember(activeEntryId){activeEntryId?.let(repository::editorData)}?.collectAsState(initial=null)
    }
    val activeEntry by remember(editor){androidx.compose.runtime.derivedStateOf { editor?.value?.entry }}
    var preview by remember { mutableStateOf<AttachmentEntity?>(null) }
    preview?.let { item -> MediaView(item) { preview = null } }
    val library by remember(repository) { repository.observeAttachments() }.collectAsState(emptyList())
    fun importFiles(uris:List<Uri>) {
        val owner=activeEntryId
        val parent=activeEntry?.bundleId ?: currentBundleId
        if (uris.isNotEmpty()) {
            scope.launch {
                var used = library.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                uris.forEach { uri ->
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                        val file = withContext(Dispatchers.IO) {
                            readAttachmentDetails(context.contentResolver, uri)
                        }
                        require(file.second <= 512L*1024*1024 && used + file.second <= 1024L*1024*1024)
                        used += file.second.coerceAtLeast(0L)
                        repository.addAttachment(
                            AttachmentEntity(
                                entryId = owner,
                                sourceBundleId = parent,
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
    val filePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { importFiles(it) }
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { importFiles(it) }
    val currentBundleFlow = remember(currentBundleId) {
        currentBundleId?.let(repository::observeBundle)
    }
    val currentBundle by currentBundleFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf(null) }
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

    var details by remember(activeEntryId) { mutableStateOf(false) }
    DisposableEffect(activeEntryId){
        PCLink.activeId=activeEntryId
        onDispose{PCLink.activeId=null}
    }
    val visibleEditor=activeEntry?.id?.takeIf{it==activeEntryId}
    val studio = activeEntry?.type == EntryTypes.CANVAS && activeEntry?.id == activeEntryId && !details
    androidx.compose.runtime.SideEffect {
        (context as? MainActivity)?.tapCheck?.screen=when {
            studio -> "Canvas"
            visibleEditor!=null -> "Editor"
            selected==Destination.Home && currentBundleId!=null -> "Stack"
            else -> selected.title
        }
    }
    BackHandler(
        enabled = activeEntryId != null || bundlePath.isNotEmpty() || selected != Destination.Home,
    ) {
        when {
            details -> details = false
            activeEntryId != null -> activeEntryId = null
            selected!=Destination.Home -> selected=Destination.Home
            bundlePath.isNotEmpty() -> bundlePath = bundlePath.dropLast(1)
            else -> selected = Destination.Home
        }
    }

    val homeBar=rememberBar(Triple(selected,currentBundleId,visibleEditor))

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (visibleEditor==null && !(selected==Destination.Home && currentBundleId!=null)) FolioBottomNavigation(
                homeBar.hidden,selected = selected,
                themeMode = themeMode,
                accentColor = accentColor,
                onSelect = { destination ->
                    activeEntryId = null
                    if(destination==Destination.Create){
                        createTarget=currentBundleId;createTag=null;showKinds=true
                    } else {
                        if(destination==Destination.Home) bundlePath=emptyList()
                        selected = destination
                    }
                },
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top=contentPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
        Box(
            modifier = Modifier
                .widthIn(max = if (studio) androidx.compose.ui.unit.Dp.Infinity else 480.dp)
                .fillMaxSize()
                .pageMotion(selected.ordinal,bundlePath.size,null,studio),
        ) {
          val rootCount=Destination.entries.size
          val routeIndex=when{
              selected==Destination.Home && currentBundleId!=null -> rootCount
              else -> selected.ordinal
          }
          val duration=motionTime(MotionTokens.expand)
          SharedTransitionLayout(Modifier.fillMaxSize()){
          CompositionLocalProvider(LocalMorph provides this,LocalOpen provides visibleEditor){
          Box(Modifier.fillMaxSize().then(if(visibleEditor==null)Modifier else Modifier.clearAndSetSemantics{hideFromAccessibility()})){
          RootPages(routeIndex, rootCount) { index ->
            val page=Destination.entries.getOrNull(index)
            val tabSurface=if(index==routeIndex && page!=Destination.Home && index!=rootCount)
                Modifier.nestedScroll(homeBar) else Modifier
            when {
            page == Destination.Home || index==rootCount -> {
                val parent=if(index==rootCount)currentBundleId else null
                directoryState.SaveableStateProvider(parent ?: 0L) {
                DirectoryScreen(
                homeBar=homeBar,
                createFromHome={kind->createTarget=null;createTag=null;newTitle="";createKind=kind},
                onNew={target,tag -> createTarget=target;createTag=tag;showKinds=true},
                importFiles={filePicker.launch(arrayOf("*/*"))},
                importPhotos={photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))},
                repository = repository,
                parentId = parent,
                parentTitle = if(parent==null)null else currentBundle?.title,
                parentBundle=if(parent==null)null else currentBundle,
                bundlePath = if(parent==null)emptyList() else bundlePath,
                modifier = Modifier,
                onCreate = { createTarget=parent;createTag=null;showKinds=true },
                onQuickCapture = { title ->
                    launchDatabaseAction {
                        activeEntryId=repository.dao.insertEntry(EntryEntity(bundleId=parent,type=EntryTypes.NOTE,title=title.lineSequence().first().take(72),body=if(title.contains('\n'))title else ""))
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

            }
            }
            page == Destination.Create -> CreateScreen(
                modifier = Modifier,
                parentTitle = currentBundle?.title,
                onCreate = { kind ->
                    createKind = kind
                    newTitle = ""
                },
            )

            page == Destination.Files -> FilesScreen(
                onEntry={activeEntryId=it},
                repository = repository,
                modifier = tabSurface,
                onPhotos = { photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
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
                onOpen = { preview = it },
                onDelete = { attachment ->
                    var canRemove = true
                    try {
                        if(library.count { it.uri==attachment.uri }==1) deletePrivateVoiceRecording(context, attachment)
                        if (library.count { it.uri == attachment.uri } == 1) context.contentResolver.releasePersistableUriPermission(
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

            page == Destination.Insights -> InsightsScreen(
                repository = repository,
                modifier = tabSurface,
                onCreateTracker = { name, kind, unit, goal ->
                    launchDatabaseAction {
                        repository.addTracker(name, kind, unit, goal, currentBundleId)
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
                repository=repository,
                modifier = tabSurface,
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
          if(studio){
              key(activeEntryId){Studio(activeEntry!!, repository, { activeEntryId=null }, { details=true })}
          }else{
            androidx.compose.animation.AnimatedVisibility(visibleEditor!=null,enter=fadeIn(tween(duration)),exit=fadeOut(tween(duration))){
                val retained=remember{arrayOfNulls<EditorData>(1)}
                val live=editor?.value
                if(live?.entry!=null)retained[0]=live
                val data=retained[0]?:return@AnimatedVisibility
                val activeEntry=data.entry?:return@AnimatedVisibility
                NoteBounds(activeEntry.id){
                key(activeEntry.id){
                val editingId=activeEntry.id
                val checklistItems=data.tasks
                EntryEditorScreen(
                owner=data.owner,
                repository=repository,
                onAudio = { file, name ->
                    try {
                        val fileUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        launchDatabaseAction {
                            repository.addAttachment(
                                AttachmentEntity(
                                    entryId = editingId, sourceBundleId = activeEntry.bundleId,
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
                entry = activeEntry,
                media = library.filter { it.entryId == editingId },
                onAttach = { filePicker.launch(arrayOf("*/*")) },
                onView = { preview = it },
                checklistItems = checklistItems,
                availableTags = data.tags,
                assignedTags = data.assigned,
                modifier = Modifier,
                onBack = { if (details) details=false else activeEntryId=null },
                onSave = { entry -> launchDatabaseAction { repository.saveEntry(entry) } },
                onAddTask = { text ->
                    val entryId = editingId
                    launchDatabaseAction {
                        repository.addChecklistItem(entryId, text, (checklistItems.maxOfOrNull{it.position}?:-1)+1)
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
                onMoveTask = { item, step -> launchDatabaseAction { repository.dao.moveTask(item,step) } },
                onRenameTask = { id, text -> launchDatabaseAction { repository.renameTask(id, text) } },
                onDeleteTask = { item ->
                    launchDatabaseAction { repository.deleteChecklistItem(item) }
                },
                onSetTags = { tags ->
                    val entryId = editingId
                    launchDatabaseAction { repository.setEntryTags(entryId, tags) }
                },
                reminders = data.reminders,
                onSetReminder = { reminder, atMillis ->
                    requestReminder(activeEntry, atMillis, reminder)
                },
                onDismissReminder = { reminder ->
                    FolioReminderWorker.cancel(context, reminder.id)
                    launchDatabaseAction { repository.deleteReminder(reminder) }
                },
                onDeleteEntry = { entryToDelete = activeEntry },
            )

            
                }}
            }
          }
          }}
        }}
    }

    if(showKinds)Sheet("Create",{showKinds=false}){
        NewKinds { showKinds=false;newTitle="";createKind=it }
    }
    createKind?.let{kind->
        val parents by remember(repository){repository.searchBundles("")}.collectAsState(emptyList())
        var description by rememberSaveable{mutableStateOf("")}
        var layout by rememberSaveable{mutableStateOf("List")}
        var open by remember{mutableStateOf(false)}
        val isBundle=kind==CreateKind.Bundle
        Sheet("Create "+kind.label.lowercase(),{createKind=null}){
            Box{
                Row(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface).pressClick{open=true}
                    .padding(horizontal=18.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
                    Mark("Stack")
                    Text(parents.find{it.id==createTarget}?.title?:"No group",Modifier.padding(horizontal=10.dp).widthIn(max=193.dp),
                        fontWeight=FontWeight.Medium,maxLines=1)
                    Mark("Down")
                }
                DropdownMenu(open,{open=false}){
                    PressDropdownMenuItem(text={Text("No group")},onClick={createTarget=null;createTag=null;open=false})
                    parents.forEach{b->PressDropdownMenuItem(text={Text(b.title)},onClick={createTarget=b.id;createTag=null;open=false})}
                }
            }
            SectionLabel("Details")
            SoftField("Name",newTitle,{newTitle=it},0,if(isBundle)2 else 1,if(isBundle)"Movies & TV watchlist" else kind.label+" title")
            if(isBundle){
                SoftField("Description",description,{description=it},1,2,"What belongs here?",true)
                SectionLabel("Layout")
                LayoutPicker(layout){layout=it}
            }
            PressButton(enabled=newTitle.isNotBlank(),onClick={
                val parent=createTarget
                val tag=createTag
                val name=newTitle.trim()
                createKind=null
                launchDatabaseAction {
                    if(isBundle) {
                        val id=repository.createBundle(parent,name,description.trim())
                        context.getSharedPreferences("folio_preferences",0).edit().putString("layout$id",layout).apply()
                        bundlePath=(if(parent==currentBundleId)bundlePath else listOfNotNull(parent))+id
                    } else {
                        val id=repository.createEntry(parent,kind.type!!,name)
                        if(tag!=null && parent!=null)repository.setEntryTags(id,repository.observeTags(parent).first().filter{it.id==tag})
                        activeEntryId=id
                    }
                    selected=Destination.Home
                }
            },modifier=Modifier.align(Alignment.End).padding(top=18.dp).heightIn(min=49.dp)){
                Text(if(isBundle)"Create stack" else "Create",fontWeight=FontWeight.Medium,fontSize=16.sp)
            }
        }
    }
    bundleToEdit?.let{b->
        BundleDetails(b,{bundleToEdit=null}) {updated->
            bundleToEdit=null
            launchDatabaseAction{repository.updateBundle(updated)}
        }
    }


    bundleToDelete?.let { bundle ->
        AlertDialog(
            onDismissRequest = { bundleToDelete = null },
            title = { Text("Delete “${bundle.title}”?") },
            text = {
                Text("This also deletes the stacks, notes, and lists inside it.")
            },
            confirmButton = {
                PressTextButton(
                    onClick = {
                        bundleToDelete = null

                        if(bundle.id==currentBundleId)bundlePath=bundlePath.dropLast(1)
                        launchDatabaseAction { repository.deleteBundle(bundle) }
                    },
                ) {
                    Text("Delete", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                PressTextButton(onClick = { bundleToDelete = null }) {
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
                PressTextButton(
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
                PressTextButton(onClick = { entryToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DirectoryScreen(
    homeBar:BarScroll,
    onNew:(Long?,Long?)->Unit,
    createFromHome:(CreateKind)->Unit,
    importFiles:()->Unit,
    importPhotos:()->Unit,
    repository: FolioRepository,
    parentId: Long?,
    parentTitle: String?,
    parentBundle:BundleEntity?,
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
    val bundleLoad=key(parentId){remember{repository.observeBundles(parentId)}.collectAsState(initial=null)}
    val bundles=bundleLoad.value.orEmpty()
    var selectedTagId by rememberSaveable(parentId) { mutableStateOf<Long?>(null) }
    val entryLoad=key(parentId){remember{repository.observeEntries(parentId,null)}.collectAsState(initial=null)}
    val entries=entryLoad.value.orEmpty()
    val loading=entryLoad.value==null||bundleLoad.value==null
    var query by rememberSaveable(parentId) { mutableStateOf("") }
    val searchBundles by remember(query){if(query.isBlank())kotlinx.coroutines.flow.flowOf(emptyList()) else repository.searchBundles(query)}.collectAsState(initial = emptyList())
    val searchEntries by remember(query){if(query.isBlank())kotlinx.coroutines.flow.flowOf(emptyList()) else repository.searchEntries(query)}.collectAsState(initial = emptyList())
    
    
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
    var compact by option("compactHome","off")
    val compactHome=compact=="on"
    val quickDraft = rememberSaveable(parentId) { mutableStateOf("") }
    val isRoot = parentId == null
    val allEntries = if(showReminders || (isRoot && ((!compactHome && homeFilter=="All") || homeFilter=="Recent")))
        remember(repository){repository.searchEntries("")}.collectAsState(emptyList()).value else emptyList()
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
    val rollover by option("rollover","Refresh Every Day")
    val todayTasksFlow = remember(isRoot, todayStart,compactHome,rollover) {
        if (isRoot && !compactHome) repository.observeTodayTasks(taskStart(rollover,todayStart), nextDay) else null
    }
    val todayTasks by todayTasksFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val allReminders by remember(repository){repository.observeReminders()}.collectAsState(initial = emptyList())
    val workScope = rememberCoroutineScope()
    val allActiveBundles = if((isRoot && compactHome) || movingBundle!=null || movingEntry!=null)
        remember(repository){repository.searchBundles("")}.collectAsState(emptyList()).value else emptyList()
    val bundle = parentBundle
    val assignments = if(isRoot)emptyList() else remember(repository) { repository.dao.assignments() }.collectAsState(emptyList()).value
    val dated by remember(repository) { repository.dao.datedTasks() }.collectAsState(emptyList())
    var day by remember(parentId) { mutableStateOf<java.time.LocalDate?>(null) }
    var layout by option("layout$parentId", "List")
    var calendar by option("calendar$parentId", "off")
    val byDate=remember(dated,allReminders){
        val index=mutableMapOf<Long,MutableList<Long>>()
        dated.forEach { task-> task.dueAt?.let { index.getOrPut(task.entryId){mutableListOf()}.add(it) } }
        allReminders.filter { it.enabled }.forEach { r-> r.entryId.let { index.getOrPut(it){mutableListOf()}.add(r.scheduledAt) } }
        index
    }
    fun dates(id:Long)=byDate[id].orEmpty()
    val remindersByEntry = remember(showReminders,allEntries){if(showReminders)allEntries.associateBy { it.id } else emptyMap()}

    var manage by rememberSaveable(parentId){mutableStateOf(false)}
    var sort by option("sort$parentId","Newest")
    var sorting by remember{mutableStateOf(false)}
    var adding by remember {mutableStateOf(false)}
    var other by remember{mutableStateOf("")}
    var draft by remember{mutableStateOf("")}
    val ctx=LocalContext.current
    val files=if(isRoot)emptyList() else remember{repository.observeAttachments()}.collectAsState(emptyList()).value
    val camera=rememberCamera(repository,parentId,null)
    val here=remember(files,parentId){files.filter{it.sourceBundleId==parentId && it.entryId==null}}
    var preview by remember{mutableStateOf<AttachmentEntity?>(null)}
    val tint=tags.find{it.id==selectedTagId}?.color
    val scroll=key(parentId){androidx.compose.foundation.lazy.rememberLazyListState()}
    val stackBar=rememberBar(parentId)
    val dock=if(isRoot)homeBar else stackBar
    LaunchedEffect(showSearch,selectedTagId){dock.reset()}
    BundlePaper(parentId,bundle?.color,tint){
      val c=MaterialTheme.colorScheme
      Box(Modifier.fillMaxSize().then(if(isRoot)Modifier else Modifier.navigationBarsPadding())){
      fun closeSearch(){showSearch=false;query=""}
      BackHandler(showSearch && PageVisible.current && LocalOpen.current==null){closeSearch()}
        val showDashboard = isRoot && !searching && homeFilter == "All" && !compactHome
        var firstKey by option("firstSlot","")
        var coverKey by option("coverSlot","")
        val featured = remember(bundles,firstKey,coverKey) {
            val daily = bundles.firstOrNull { it.title.equals("Daily Tasks",true) }
            val entertainment = bundles.firstOrNull { it.title.equals("Entertainment",true) }
            val first = bundles.find { it.id.toString()==firstKey } ?: daily ?: bundles.firstOrNull { it != entertainment } ?: entertainment
            listOfNotNull(first, bundles.find { it.id.toString()==coverKey && it!=first } ?: entertainment?.takeIf { it != first } ?: bundles.firstOrNull { it != first })
        }
        val visibleBundles=remember(searching,searchBundles,parentId,selectedTagId,bundles,homeFilter,showDashboard,featured,sort){
        val candidates=when{
            searching->if(isRoot)searchBundles else searchBundles.filter{it.parentId==parentId}
            selectedTagId!=null->emptyList()
            isRoot && homeFilter=="Pinned"->bundles.filter{it.pinned}
            isRoot && homeFilter=="Recent"->bundles.sortedByDescending{it.updatedAt}.take(12)
            showDashboard->bundles.filterNot{it in featured}
            else->bundles
        }
        StackModel.order(candidates,if(homeFilter=="Recent")"Edited recently" else sort,{it.createdAt},{it.updatedAt},{it.title},{it.pinned})
        }
        val grouped=remember(assignments){assignments.groupBy{it.entryId}}
        val visibleEntries=remember(searching,searchEntries,parentId,homeFilter,entries,allEntries,day,byDate,selectedTagId,grouped,sort){
        val found=when {
            searching -> if(isRoot)searchEntries else searchEntries.filter{it.bundleId==parentId}
            isRoot && homeFilter=="Pinned"->entries.filter{it.pinned}
            isRoot && homeFilter=="Recent"->allEntries.sortedByDescending{it.updatedAt}.take(12)
            else->entries
        }.filter{e-> (day==null || dates(e.id).any{dayOf(it)==day}) &&
            (selectedTagId==null || StackModel.matches(selectedTagId,grouped[e.id].orEmpty().map{it.tagId}))}
        StackModel.order(found,if(homeFilter=="Recent")"Edited recently" else sort,{it.createdAt},{it.updatedAt},{it.title},{it.pinned})

        }
        val (pinned,others)=remember(visibleEntries){visibleEntries.partition{it.pinned}}
        val allRings=if(visibleBundles.isEmpty())emptyList() else remember(repository){repository.dao.allTags()}.collectAsState(emptyList()).value
        val rings=remember(allRings){allRings.sortedWith(compareBy<TagEntity>{it.position}.thenBy{it.id}).groupBy{it.bundleId}}
        val nested=remember(allActiveBundles){allActiveBundles.groupBy{it.parentId}}

        @Composable fun branch(group:List<BundleEntity>,level:Int,rootIndex:Int?=null){
        val range=if(rootIndex==null)group.indices else rootIndex..rootIndex
        for(index in range){val bundle=group[index];key(bundle.id){
            val children=if(isRoot && compactHome && !searching && homeFilter=="All" && level<6)nested[bundle.id].orEmpty() else emptyList()
            var open by rememberSaveable{mutableStateOf(true)}
            val parentOpen=children.isNotEmpty() && open
            Box(Modifier) {
                BundleRow(index,group.size,
                    ring=rings[bundle.id].orEmpty(),
                    count=children.size,expanded=open,toggle={open=!open},onAdd={onNew(bundle.id,null)},
                    bundle = bundle,
                    depth = bundlePath.size,
                    onClick = { onOpenBundle(bundle, searching || level>0) },
                    onDelete = { onDeleteBundle(bundle) },
                    onPin = { onPinBundle(bundle, !bundle.pinned) },
                    onRename = { onRenameBundle(bundle) },
                    onMove = { movingBundle = bundle },
                    onDuplicate = { onDuplicateBundle(bundle) },
                    onArchive = { onArchiveBundle(bundle, true) },
                )
            }
            Spacer(Modifier.height(3.dp))
            if(parentOpen){
                val primary=c.onSurfaceVariant
                val indent=if(level<3)25.dp else 10.dp
                Column(Modifier.fillMaxWidth().drawBehind{
                    val x=indent.toPx()/2
                    val y=(size.height-21.dp.toPx()).coerceAtLeast(0f)
                    drawLine(primary.copy(alpha=.26f),Offset(x,0f),Offset(x,y),2.dp.toPx())
                    drawCircle(primary,2.3.dp.toPx(),Offset(x,y))
                }.padding(start=indent)){branch(children,level+1)}
                Spacer(Modifier.height(9.dp))
            }
        }}
        }
        val cardsArrival=sectionArrival(Triple(parentId,selectedTagId,layout))
        val grid=!isRoot && layout=="Grid"
        @Composable fun tile(e:EntryEntity,i:Int,n:Int,small:Boolean=false) {
          key(e.id){
            var actions by remember{mutableStateOf(false)}
            val tagIds=grouped[e.id].orEmpty().map{it.tagId}
            val priority=remember(e.id,tagIds){ctx.getSharedPreferences("folio_preferences",0).getString("frontTag"+e.id,"")}
            val tag=tags.firstOrNull{it.id==selectedTagId && it.id in tagIds}
                ?: tags.firstOrNull{it.id.toString()==priority && it.id in tagIds}
                ?: tags.firstOrNull{it.id in tagIds}
            val tone=tag?.let{safeColor(it.color)}
            val paper=tone?.let{blendColors(it,c.background,MotionTokens.tint)} ?: c.surface
            val shape=if(grid || small)RoundedCornerShape(18.dp) else groupShape(i,n)
            val tasks=if(e.type==EntryTypes.CHECKLIST)remember(e.id){repository.dao.previewTasks(e.id)}.collectAsState(emptyList()).value else emptyList()
            val previewText=remember(e.body,tasks,e.type){
                if(tasks.isNotEmpty())tasks.take(3).joinToString("\n"){(if(it.isComplete)"✓ " else "○ ")+it.text}
                else if(e.type==EntryTypes.NUMBERED_LIST)e.body.take(380).lineSequence().take(3).mapIndexed{j,v->"${j+1}. "+withoutNumber(v)}.joinToString("\n")
                else e.body.trim().take(380)
            }
            SwipePaper(e.id,e.pinned,small,{onPinEntry(e,!e.pinned)},{onDeleteEntry(e)}){
            StackCard(tone,shape,i,grid||small,Modifier.arrive(cardsArrival,i),{onOpenEntry(e)},{actions=true}){
                if((small||grid) && tag!=null && tone!=null){
                    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(bottom=5.dp)){
                        Box(Modifier.size(8.dp).clip(CircleShape).background(tone))
                        Spacer(Modifier.width(6.dp))
                        Text(tag.name,color=readableAccent(tone,paper),fontSize=12.sp,fontWeight=FontWeight.Medium,
                            maxLines=1,lineHeight=16.sp,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                Text(e.title.ifBlank{"Untitled"},Modifier.padding(bottom=3.dp),fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
                if(previewText.isNotBlank())Text(remember(previewText,c.surface){markdownAnnotated(previewText,c.surface)},color=blendColors(androidx.compose.material3.LocalContentColor.current,paper,.91f),fontSize=14.sp,
                    lineHeight=19.sp,maxLines=if(grid || small)5 else 2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                dates(e.id).minOrNull()?.let{Text("Due "+dayOf(it),fontSize=12.sp)}
                val status=bundle?.completionTagId
                if(bundle!=null && status!=null && bundle.workflowTagId!=null && tags.any{it.id==status} && tags.any{it.id==bundle.workflowTagId}){
                    val done=status in tagIds
                    PressTextButton(onClick={workScope.launch{repository.dao.transition(e.id,bundle.id,!done)}}){
                        Text(if(done)"Reopen" else "Complete")
                    }
                }
                Text(remember(e.updatedAt){editedAt(e.updatedAt)},Modifier.padding(top=3.dp),fontSize=12.sp,lineHeight=16.sp,color=blendColors(androidx.compose.material3.LocalContentColor.current,paper,.83f))
            }
            }
            if(actions)Sheet(e.title,{actions=false}){
                ActionRow(0,5,"Pin",if(e.pinned)"Unpin" else "Pin"){actions=false;onPinEntry(e,!e.pinned)}
                ActionRow(1,5,"Stack","Move"){actions=false;movingEntry=e}
                ActionRow(2,5,"NoteAdd","Duplicate"){actions=false;onDuplicateEntry(e)}
                ActionRow(3,5,"Archive","Archive"){actions=false;onArchiveEntry(e,true)}
                ActionRow(4,5,"Close","Delete"){actions=false;onDeleteEntry(e)}
            }
          }
        }

      Box(Modifier.fillMaxSize().background(c.background)){
      StackScreen(modifier.nestedScroll(dock),scroll,isRoot,Triple(parentId,compactHome,loading)){
        item("header"){ Column(Modifier.fillMaxWidth()){
        if(isRoot){
            Row(Modifier.fillMaxWidth().padding(top=14.dp,bottom=13.dp),verticalAlignment=Alignment.CenterVertically){
                val launcher=remember{androidx.core.content.ContextCompat.getDrawable(ctx,R.mipmap.ic_launcher)?.let{
                    it.toBitmap(128,128).asImageBitmap()
                }}
                if(launcher!=null){
                    androidx.compose.foundation.Image(launcher,null,Modifier.size(34.dp))
                    Spacer(Modifier.width(9.dp))
                }
                Text("Folio",Modifier.weight(1f),fontSize=28.sp,lineHeight=34.sp,letterSpacing=(-.8).sp,fontWeight=FontWeight.SemiBold)
                Text(remember(dayAnchor){java.text.SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(Date(dayAnchor))},color=c.onSurfaceVariant,fontSize=14.sp,fontWeight=FontWeight.Medium)
            }
        } else {
            StackHeading(parentTitle?:bundle?.title.orEmpty(),tags.map{safeColor(it.color)},onBack){manage=true}
        }
        if(isRoot || showSearch){
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(c.surface)
                .pressClick(enabled=!showSearch){showSearch=true}.heightIn(min=54.dp).padding(horizontal=17.dp),
                verticalAlignment=Alignment.CenterVertically){
                val zoom=androidx.compose.animation.core.animateFloatAsState(if(showSearch&&LocalMotion.current!="Reduced")1.2f else 1f,androidx.compose.animation.core.spring(MotionTokens.lensDamping,MotionTokens.stiffness),label="Lens")
                Box(Modifier.graphicsLayer{scaleX=zoom.value;scaleY=scaleX}){Mark("Find")}
                val hint=if(isRoot)"Search everything…" else "Search this stack…"
                Spacer(Modifier.width(14.dp))
                if(showSearch){
                    val requester=remember{androidx.compose.ui.focus.FocusRequester()}
                    BasicTextField(query,{query=it},Modifier.touchFeedback().weight(1f).focusRequester(requester),singleLine=true,
                        textStyle=MaterialTheme.typography.bodyLarge.copy(color=c.onSurface),cursorBrush=SolidColor(c.primary),
                        decorationBox={input->Box{if(query.isEmpty())Text(hint,color=c.onSurfaceVariant);input()}})
                    LaunchedEffect(Unit){requester.requestFocus()}
                    Tool("Close","Clear search",disc=false){closeSearch()}
                }else Text(hint,fontWeight=FontWeight.Medium,color=c.onSurface.copy(alpha=.62f))
            }
            Spacer(Modifier.height(15.dp))
        }
        if(isRoot){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Tool(if(compactHome)"Dashboard" else "Menu","Switch layout"){compact=if(compactHome)"off" else "on";homeFilter="All"}
                Tool("Sort","Sort stacks"){sorting=true}
                Tool("Archive","Archive"){showArchive=true}
                Tool("Pin","Pinned",if(homeFilter=="Pinned")c.primary else c.onSurface){homeFilter=if(homeFilter=="Pinned")"All" else "Pinned"}
                Tool("Timer","Recent",if(homeFilter=="Recent")c.primary else c.onSurface){homeFilter=if(homeFilter=="Recent")"All" else "Recent"}
                Tool("Checklist","Reminders"){showReminders=true}
            }
            if(homeFilter!="All")SectionLabel(homeFilter)
        } else {
            StackFilters(tags,selectedTagId,{selectedTagId=it},{manage=true},{manageTags=true})
            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Row(Modifier.clip(CircleShape).background(blendColors(c.surface,c.background,.65f)).pressClick{sorting=true}
                    .heightIn(min=41.dp).padding(horizontal=17.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(sort,Modifier.padding(end=7.dp),fontWeight=FontWeight.Medium,fontSize=15.sp)
                    Mark(if(sort=="Created oldest"||sort=="Title A–Z")"Up" else "Down")
                }
                Tool("Archive","Archive"){showArchive=true}
            }
            if(calendar=="on") CalendarFilter(day){day=it}
        }
        Spacer(Modifier.height(17.dp))

        if(loading)ShimmerCards()
        if(!loading && showDashboard) {
            Column {
            LaunchedEffect(featured) {
                if(firstKey.isBlank() && featured.isNotEmpty()) firstKey=featured.first().id.toString()
                if(coverKey.isBlank() && featured.size>1) coverKey=featured[1].id.toString()
            }
            HomeBundleTiles(
                edit=onRenameBundle,
                repository = repository,
                bundles = featured,
                onOpenBundle = { onOpenBundle(it, false) },
                onOpenEntry = onOpenEntry,
                onAddBundle = onCreate,
                onOpenFiles = onOpenFiles,
            )
            Spacer(Modifier.height(10.dp))
            QuickCaptureRow(
                draft = quickDraft,

                onOpenFiles = onOpenFiles,
                onSave = {
                    val title = quickDraft.value.trim()
                    if (title.isNotEmpty()) {
                        onQuickCapture(title)
                        quickDraft.value = ""
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            HomeWidgets(
                create=createFromHome,
                repository = repository,
                entries = allEntries,
                todayTasks = todayTasks,
                onOpenEntry = onOpenEntryById,
                onCompleteTask = onCompleteTodayTask,
            )
            Spacer(Modifier.height(18.dp))
        }

        }
        if(showDashboard && (visibleBundles.isNotEmpty() || visibleEntries.isNotEmpty()))SectionLabel("Library")
        if(!isRoot && selectedTagId==null && !searching && here.isNotEmpty()){
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                here.forEach{f->Row(Modifier.widthIn(max=190.dp).clip(RoundedCornerShape(18.dp)).background(c.surface).pressClick{preview=f}.padding(11.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    if(f.mimeType.startsWith("image/"))Photo(f.uri,Modifier.size(48.dp).clip(RoundedCornerShape(9.dp))) else Mark("Import")
                    Text(f.name,Modifier.padding(start=8.dp),fontSize=14.sp,maxLines=2)
                }}
            }
            Spacer(Modifier.height(10.dp))
        }
        if(!loading && visibleBundles.isEmpty() && visibleEntries.isEmpty() && !showDashboard && selectedTagId==null){
            if(searching || homeFilter!="All" || day!=null)Text("No matches",Modifier.padding(16.dp))
            else if(here.isEmpty()||isRoot) ActionRow(0,1,"NoteAdd",if(isRoot)"Create your first stack" else "Add to this stack",onClick=onCreate)
        }

        }}
        if(isRoot && visibleBundles.isNotEmpty())item("stacks-heading"){
            Row(Modifier.fillMaxWidth().padding(start=4.dp,end=5.dp,top=4.dp,bottom=11.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Stacks",Modifier.weight(1f),fontSize=21.sp,fontWeight=FontWeight.SemiBold)
                Text(visibleBundles.size.toString(),color=c.onSurfaceVariant,fontSize=14.sp,fontWeight=FontWeight.Medium)
            }
        }
        itemsIndexed(visibleBundles,key={_,b->"bundle-"+b.id}){i,_ ->Column(if(LocalMotion.current=="Reduced")Modifier else Modifier.animateItem()){branch(visibleBundles,0,i)}}
        if(visibleBundles.isNotEmpty())item{Spacer(Modifier.height(12.dp))}
        if(!isRoot && layout=="Board"){item("board"){
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                (tags+listOf<TagEntity?>(null)).forEach{t->
                    val items=visibleEntries.filter{e->val ids=grouped[e.id].orEmpty();if(t==null)ids.isEmpty() else ids.any{it.tagId==t.id}}
                    Column(Modifier.width(211.dp)){
                        Text((t?.name?:"Untagged")+" · "+items.size,Modifier.padding(9.dp),fontWeight=FontWeight.SemiBold)
                        items.forEachIndexed{i,e->tile(e,i,items.size,true)}
                    }
                }
            }
        }}else{
            if(pinned.isNotEmpty()){item("pinned-title"){
                Row(Modifier.padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                    Text("Pinned",Modifier.weight(1f),fontWeight=FontWeight.Medium)
                    Mark("Pin")
                }
                }
                itemsIndexed(pinned,key={_,e->"note-"+e.id}){i,e->Box(if(LocalMotion.current=="Reduced")Modifier else Modifier.animateItem()){tile(e,i,pinned.size)}}
                item{Spacer(Modifier.height(12.dp))}
            }
            if(grid){item("grid"){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    repeat(2){col->Column(Modifier.weight(1f)){
                        others.forEachIndexed{i,e->if(i%2==col)tile(e,i,others.size)}
                    }}
                }
            }}else itemsIndexed(others,key={_,e->"note-"+e.id}){i,e->Box(if(LocalMotion.current=="Reduced")Modifier else Modifier.animateItem()){tile(e,i,others.size)}}
        }
        if(!isRoot && (selectedTagId!=null || day!=null || searching)){item("filtered"){
            val hidden=(entries.size-visibleEntries.size).coerceAtLeast(0)
            Row(Modifier.fillMaxWidth().padding(top=16.dp).clip(CircleShape).background(c.surface).pressClick{
                selectedTagId=null;day=null;closeSearch()
            }.padding(horizontal=21.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
                Text(if(hidden==1)"1 entry hidden by filters" else "$hidden entries hidden by filters",Modifier.weight(1f),fontSize=15.sp,fontWeight=FontWeight.Medium)
                Mark("Filter")
            }
        }
        }
        item{Spacer(Modifier.height(104.dp))}
      }}
      if(!isRoot){
        val compact=stackBar.hidden
        FlatDock(c.surface,Modifier.align(Alignment.BottomCenter).padding(end=72.dp,bottom=12.dp).width(184.dp).height(60.dp).retreat(compact)){
            Row(Modifier.fillMaxSize().padding(horizontal=6.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Tool("Menu","Manage",disc=false){manage=true}
                Tool("Find","Search stack",disc=false){showSearch=true;workScope.launch{scroll.scrollToItem(0)}}
                Tool("Clip","Add to stack",disc=false){adding=true}
            }
        }
        val tuck=animateFloatAsState(if(compact)1f else 0f,if(LocalMotion.current=="Reduced")androidx.compose.animation.core.snap() else MotionTokens.dock(),label="Stack add")
        FlatDock(c.surface,Modifier.align(Alignment.BottomCenter).padding(start=196.dp,bottom=12.dp).size(60.dp).graphicsLayer{
            val t=tuck.value
            scaleX=1f-t*.13f;scaleY=scaleX
            translationX=-98.dp.toPx()*t
        }){
            Box(Modifier.fillMaxSize().clip(CircleShape).background(c.primary).pillClick{onNew(parentId,selectedTagId)}
                .semantics{contentDescription="New entry"},contentAlignment=Alignment.Center){Mark("Create",c.onPrimary)}
        }
      }
      if(manage && bundle!=null)Surface(Modifier.fillMaxSize().pageMotion(0,1,null,false),color=c.background){
        ManagePage(bundle,layout,sort,calendar=="on",{manage=false},{onRenameBundle(bundle)},
            {layout=it},{sort=it},{calendar=if(calendar=="on")"off" else "on";day=null},
            {manageTags=true},{movingBundle=bundle},{manage=false;onArchiveBundle(bundle,true);onBack()},
            {onDeleteBundle(bundle)},{onPinBundle(bundle,!bundle.pinned)},{onDuplicateBundle(bundle);manage=false})
      }
      if(sorting)Sheet("Sort by",{sorting=false}){SortList(sort){sort=it;sorting=false}}
      if(adding)Sheet("Add to stack",{adding=false}){
        SectionLabel("Files & photos")
        val used=files.sumOf{it.sizeBytes.coerceAtLeast(0)}
        Column(Modifier.fillMaxWidth().padding(bottom=3.dp).clip(groupShape(0,5)).background(c.surface).padding(21.dp)){
            Text(android.text.format.Formatter.formatShortFileSize(ctx,used)+" / 1 GB of media",fontSize=15.sp,fontWeight=FontWeight.Medium)
            Spacer(Modifier.height(9.dp))
            LinearProgressIndicator(progress={(used/(1024f*1024*1024)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),trackColor=c.outlineVariant)
        }
        ActionRow(1,5,"Photo","Photos and videos","Pick from your library"){adding=false;importPhotos()}
        ActionRow(2,5,"Camera","Take photo or video","Open your camera"){adding=false;other="Camera"}
        ActionRow(3,5,"Import","Files","Choose from device storage"){adding=false;importFiles()}
        ActionRow(4,5,"Clip","Paste image"){adding=false;workScope.launch{pasteFile(ctx,repository,null,parentId)}}
        SectionLabel("Other")
        ActionRow(0,2,"Link","Add link"){other="Add link";draft="";adding=false}
        ActionRow(1,2,"NoteAdd","Add multiple notes","One title per line"){other="Add multiple notes";draft="";adding=false}
      }
      if(other=="Camera")CaptureOptions({other=""},camera) else if(other!="")Sheet(other,{other=""}){
        val link=other=="Add link"
        SoftField(if(link)"Link" else "Titles",draft,{draft=it},multi=!link,hint=if(link)"https://" else "One per line")
        PressButton(enabled=if(link)noteLinks(draft).isNotEmpty() else draft.isNotBlank(),onClick={
            val lines=draft.lines().map{it.trim()}.filter{it.isNotEmpty()}
            other=""
            workScope.launch{
                lines.forEach{v->
                    val title=if(link)Uri.parse(v).host?:v else v
                    val id=repository.createEntry(parentId,EntryTypes.NOTE,title)
                    if(link)repository.dao.saveContent(id,title,v,16,System.currentTimeMillis())
                    if(selectedTagId!=null)repository.setEntryTags(id,tags.filter{it.id==selectedTagId})
                }
            }
        }){Text("Add")}
      }
      preview?.let{f->MediaView(f){preview=null}}
      }
    }

    val bundleIdForTags = parentId
    if (manageTags && bundleIdForTags != null) {
        TagManagerDialog(
            repository = repository, bundle = bundle, tags = tags,
            onDismiss = { manageTags = false },
            onAdd = { name, color ->
                onAddTag(bundleIdForTags, name, color, (tags.maxOfOrNull { it.position } ?: -1) + 1)
            },
            onDelete = { tag ->
                if (selectedTagId == tag.id) selectedTagId = null
                onDeleteTag(tag)
            },
        )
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
                    fontWeight = FontWeight.SemiBold,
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
                        PressTextButton(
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

                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
                    if (showArchive) {
    val archivedBundles by remember{repository.observeArchivedBundles()}.collectAsState(initial = emptyList())
    val archivedEntries by remember{repository.observeArchivedEntries()}.collectAsState(initial = emptyList())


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
                            title = if (movingBundle != null) "Move stack" else "Move item",
                            onDismiss = {
                                movingBundle = null
                                movingEntry = null
                            },
                            onSelect = { targetId ->
                                movingBundle?.let { onMoveBundle(it, targetId);if(it.id==parentId)onBack() }
                                movingEntry?.let { onMoveEntry(it, targetId) }
                                movingBundle = null
                                movingEntry = null
                            },
                        )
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
                fontWeight = FontWeight.SemiBold,
            )
            if (bundles.isEmpty() && entries.isEmpty()) {
                Text(
                    "Archived stacks and items will appear here. You can restore them anytime.",
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            bundles.forEach { bundle ->
                ArchivedItemRow(
                    title = bundle.title,
                    subtitle = "Stack",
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
        PressTextButton(onClick = onRestore) { Text("Restore", fontSize = 12.sp) }
        PressTextButton(onClick = onDelete) {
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
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Choose a destination. Moving keeps the item’s saved content.",
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            if (currentParentId != null) {
                PressTextButton(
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
                    "No other stack destinations are available.",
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
                PressTextButton(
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
private fun HomeBundleTiles(
    edit:(BundleEntity)->Unit,
    repository: FolioRepository,
    bundles: List<BundleEntity>,
    onOpenBundle: (BundleEntity) -> Unit,
    onOpenEntry: (EntryEntity) -> Unit,
    onAddBundle: () -> Unit,
    onOpenFiles: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var template by remember { mutableStateOf(false) }
    if (template) AlertDialog(
        onDismissRequest = { template = false },
        title = { Text("Set up your dashboard") },
        text = { Text("Add Daily Tasks with Personal, Shopping and Workout checklists, plus Entertainment with Movies, Anime and Games. Your activity starts empty.") },
        confirmButton = { PressTextButton(onClick = {
            template = false
            scope.launch { repository.dao.setupDashboard() }
        }) { Text("Add stacks") } },
        dismissButton = { PressTextButton(onClick = { template = false }) { Text("Cancel") } },
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (bundles.isEmpty()) {
            HomeAddBundleTile(
                modifier = Modifier.weight(1f).height(230.dp),
                title = "Set up Daily Tasks & Entertainment",
                onClick = { template = true },
            )
        } else {
            HomeBundleTile(
                edit=edit,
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
            if (bundles.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(157.dp).clip(RoundedCornerShape(22.dp)).pressClick { template = true }) {
                    val cover by option("cover","")
                    val saved by option("coverFrame","")
                    CoverImage(cover,Framing.read(saved),Modifier.fillMaxSize())
                    Box(Modifier.align(Alignment.TopEnd).padding(8.dp).clip(CircleShape)){CoverControl(true)}

                    Text("Use template ↗",Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha=0.68f)).padding(12.dp),
                        fontSize=14.sp,color=Color.White,fontWeight=FontWeight.SemiBold)
                }
            } else if (bundles.size > 1) {
                HomeCoverBundleTile(
                    repository=repository,edit=edit,
                    bundle = bundles[1],
                    modifier = Modifier.height(157.dp),
                    onClick = { onOpenBundle(bundles[1]) },
                )
            } else {
                HomeAddBundleTile(
                    modifier = Modifier.height(157.dp),
                    title = "Add another stack",
                    onClick = onAddBundle,
                )
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface)
                    .pressClick(onClick = onOpenFiles),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Mark("Files",MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Your files",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeBundleTile(
    edit:(BundleEntity)->Unit,
    repository: FolioRepository,
    bundle: BundleEntity,
    modifier: Modifier,
    onOpenBundle: (BundleEntity) -> Unit,
    onOpenEntry: (EntryEntity) -> Unit,
) {
    val childBundles by remember(bundle.id){repository.observeBundles(bundle.id)}.collectAsState(initial = emptyList())
    val childEntries by remember(bundle.id){repository.observeEntries(bundle.id)}.collectAsState(initial = emptyList())
    val tone=MaterialTheme.colorScheme.onSurfaceVariant
    val textInk=MaterialTheme.colorScheme.onSurface
    val ringTags by remember(bundle.id) { repository.observeTags(bundle.id) }.collectAsState(emptyList())
    val ringColors = ringTags.distinctBy{it.id}.sortedBy{it.position}.map { safeColor(it.color) }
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
        modifier = modifier.deck().clip(RoundedCornerShape(21.dp)).background(MaterialTheme.colorScheme.surface).pressClick{onOpenBundle(bundle)},
        shape = RoundedCornerShape(21.dp),
        color = Color.Transparent,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StackGlyph(ringColors,26,tone)
                Spacer(Modifier.weight(1f))
                Box(Modifier.pressClick{edit(bundle)}.semantics{contentDescription="Edit "+bundle.title}.padding(5.dp)){Mark("Edit",textInk)}
            }
            Text(
                bundle.title,
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 7.dp),
                color = textInk,
                fontSize = 21.sp,
                lineHeight = 25.sp,
                
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (shortcuts.isEmpty()) {
                Text(
                    if (bundle.description.isBlank()) "Open to add notes and lists" else bundle.description,
                    color = textInk.copy(alpha=.85f),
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
                            .background(tone.copy(alpha=MotionTokens.ambient))
                            .pressClick(onClick = shortcut.second)
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(textInk),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            shortcut.first,
                            modifier = Modifier.weight(1f),
                            color = textInk,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            maxLines = 1,
                        )
                        val entry = childEntries.getOrNull(index-childBundles.size.coerceAtMost(3))
                        if (entry?.type == EntryTypes.CHECKLIST) {
                            val tasks by remember(entry.id) { repository.observeChecklistItems(entry.id) }.collectAsState(emptyList())
                            Text("${tasks.count { it.isComplete }}/${tasks.size}",fontSize=11.sp,color=textInk.copy(alpha=.85f))
                        } else Text("›", color = textInk, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCoverBundleTile(
    repository:FolioRepository,
    edit:(BundleEntity)->Unit,
    bundle: BundleEntity,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val coverTags by remember(bundle.id){repository.observeTags(bundle.id)}.collectAsState(emptyList())
    val cover by option("cover","")
    val frame by option("coverFrame","")
    val custom=cover.isNotBlank()||frame.isNotBlank()||bundle.title.trim().equals("Entertainment",true)
    val label=if(!custom)MaterialTheme.colorScheme.onSurface else Color.White
    Surface(
        modifier = modifier.deck(1).clip(RoundedCornerShape(21.dp)).background(MaterialTheme.colorScheme.surface)
            .fillMaxWidth()
            .clip(RoundedCornerShape(21.dp))
            .pressClick(onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        color = Color.Transparent,
    ) {

        if(custom)CoverImage(cover,Framing.read(frame),Modifier.fillMaxSize())
        if(custom)Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha=0.85f)))))
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Box(Modifier.clip(CircleShape).background(Color.Black.copy(alpha=.6f)).pressClick{edit(bundle)}.semantics{contentDescription="Edit "+bundle.title}.padding(8.dp)){Mark("Edit",Color.White)}
                if(!custom)StackGlyph(coverTags.map{safeColor(it.color)},27)
                Box(Modifier.clip(CircleShape),contentAlignment=Alignment.Center){CoverControl(true)}
            }
            Spacer(Modifier.weight(1f))
            Text(
                bundle.title,
                color = label,
                fontSize = if(bundle.title.length>11)15.sp else 18.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                bundle.description.ifBlank { "Open stack" },
                color = label,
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
            .clip(RoundedCornerShape(21.dp)).background(MaterialTheme.colorScheme.surface)
            .pressClick(onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        color = Color.Transparent,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background.copy(alpha=MotionTokens.neutral)),contentAlignment=Alignment.Center){Mark("AddCircle",MaterialTheme.colorScheme.primary)}
            Spacer(Modifier.height(5.dp))
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Notes, lists, and more",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,lineHeight=16.sp,
            )
        }
    }
}

@Composable
private fun QuickCaptureRow(
    draft: MutableState<String>,
    onOpenFiles: () -> Unit,
    onSave: () -> Unit,
) {
    val value by draft
    var open by rememberSaveable{mutableStateOf(false)}
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(c.surface)
        .pressClick{open=true}.heightIn(min=54.dp).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
        Mark("Edit")
        Text(value.ifBlank{"What’s on your mind?"},Modifier.weight(1f).padding(horizontal=12.dp),fontSize=15.sp,maxLines=1,color=c.onSurfaceVariant)
        Tool("Import","Your media",disc=false,action=onOpenFiles)
    }
    if(open)DashboardSheet("Quick capture",{open=false}){
        SoftField("Note",value,{draft.value=it},hint="What’s on your mind?",multi=true)
        PressButton(onClick={open=false;onSave()},enabled=value.isNotBlank(),modifier=Modifier.align(Alignment.End)){Text("Save")}
    }
}

private val homeCards=listOf("Activity","Heatmap","Today","Recent notes","Recent canvases")
internal fun orderedCards(value:String)=(value.split("|").filter { it in homeCards }+homeCards).distinct()
private fun cardDefault(label:String)=if(label=="Productivity" || label=="Recent canvases") "off" else "on"

@Composable
private fun HomeWidgets(
    create:(CreateKind)->Unit,
    repository: FolioRepository,
    entries: List<EntryEntity>,
    todayTasks: List<TodayTaskRow>,
    onOpenEntry: (Long) -> Unit,
    onCompleteTask: (Long) -> Unit,
) {

    val layout by option("homeLayout","Pairs")
    val order by option("homeOrder","")
    val active=mutableListOf<String>()
    homeCards.forEach { label ->
        if(option("show"+label,cardDefault(label)).value=="on") active.add(label)
    }
    val rowClock=sectionArrival(layout)
    val displayed=orderedCards(order).filter { it in active }
    val feed=if("Activity" in displayed || "Heatmap" in displayed)
        activityFeed(repository,entries,java.time.LocalDate.now(),77) else emptyList()
    if (option("showProductivity", "off").value == "on") Productivity(repository)
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        displayed.chunked(if(layout=="Full width") 1 else 2).forEachIndexed { index,row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).arrive(rowClock,index+1),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                row.forEach { card -> androidx.compose.runtime.key(card) {
                    val slot=Modifier.weight(1f).fillMaxHeight()
                    when(card) {
                        "Activity" -> HomeActivityWidget(feed.takeLast(7),slot,onOpenEntry)
                        "Heatmap" -> HomeHeatmapWidget(repository,entries,feed,slot,onOpenEntry)
                        "Today" -> HomeTodayWidget(todayTasks,slot,onOpenEntry,onCompleteTask){create(CreateKind.Checklist)}
                        else -> {
                            val canvases=card=="Recent canvases"
                            val items=remember(entries,canvases) {
                                val type=if(canvases) EntryTypes.CANVAS else EntryTypes.NOTE
                                entries.filter { it.type==type }.sortedByDescending { it.updatedAt }.take(2)
                            }
                            HomeRecentNotesWidget(items,slot,onOpenEntry,canvases){create(if(canvases)CreateKind.Canvas else CreateKind.Note)}
                        }
                    }
                } }
            }
        }
    }
}

@Composable
private fun Modifier.dashboardTile(index:Int):Modifier =
    clip(RoundedCornerShape(22.dp)).background(dashboardTone(index))

@Composable
private fun TileLabel(title:String,icon:String){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(title,Modifier.weight(1f),fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=19.sp)
        Box(Modifier.size(21.dp),contentAlignment=Alignment.Center){
            Box(Modifier.graphicsLayer{scaleX=.79f;scaleY=.79f}){Mark(icon,MaterialTheme.colorScheme.onSurfaceVariant)}
        }
    }
}

@Composable
private fun EmptyTileAction(text:String){
    Row(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.background.copy(alpha=MotionTokens.neutral)).padding(horizontal=8.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(18.dp)){Mark("Create",MaterialTheme.colorScheme.primary)}
        Text(text,Modifier.padding(start=4.dp),fontSize=12.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium)
    }
}

@Composable
private fun HomeActivityWidget(
    week:List<Pair<java.time.LocalDate,List<PulseEvent>>>,
    modifier:Modifier,
    open:(Long)->Unit
) {
    val values=remember(week){week.map{it.second.size}}
    var expanded by rememberSaveable{mutableStateOf(false)}
    if(expanded)DashboardSheet("Activity this week",{expanded=false}){
        week.asReversed().forEach{(day,events)->
            SectionLabel(day.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM d")))
            if(events.isEmpty())Text("No activity",Modifier.padding(start=18.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
            events.forEachIndexed{i,e->
                val time=java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(e.time))
                if(e.entry!=null)ActionRow(i,events.size,"Note",e.title,time){expanded=false;open(e.entry)}
                else Text(time+"   "+e.title,Modifier.padding(horizontal=18.dp,vertical=6.dp))
            }
        }
    }
    Column(modifier.heightIn(min=144.dp).dashboardTile(1).pressClick{expanded=true}.padding(13.dp)){
        TileLabel("Activity","Insights")
        Text("${values.sum()} in 7 days",Modifier.padding(top=5.dp),fontSize=20.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold)
        val barColor=MaterialTheme.colorScheme.onSurface
        val grow=revealProgress()
        val peak=(values.maxOrNull()?:1).coerceAtLeast(1)
        Canvas(Modifier.fillMaxWidth().height(47.dp).padding(top=7.dp)){
            val slot=size.width/7f
            val w=slot*.59f
            repeat(7){i->
                val v=values.getOrNull(i)?:0
                val factor=(grow.value*1.4f-i*.06f).coerceIn(0f,1f)
                val x=slot*(i+.5f)-w/2
                val rad=androidx.compose.ui.geometry.CornerRadius(w/2)
                drawRoundRect(barColor.copy(alpha=MotionTokens.ambient),Offset(x,0f),androidx.compose.ui.geometry.Size(w,size.height),rad)
                if(v>0){
                    val h=(v.toFloat()/peak*size.height).coerceAtLeast(3.dp.toPx())*factor
                    drawRoundRect(barColor,Offset(x,size.height-h),androidx.compose.ui.geometry.Size(w,h),rad)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top=4.dp)){
            val last=week.lastOrNull()?.first?:java.time.LocalDate.now()
            repeat(7){i->
                Text(last.minusDays(6L-i).dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW,Locale.getDefault()),
                    Modifier.weight(1f),fontSize=10.sp,lineHeight=14.sp,textAlign=TextAlign.Center,color=MaterialTheme.colorScheme.onSurfaceVariant)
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
    create:()->Unit,
) {
    Box(modifier.heightIn(min=144.dp).dashboardTile(2).pressClick(enabled=tasks.isEmpty(),onClick=create)){
        Column(Modifier.padding(13.dp)) {
            TileLabel("Today","Checklist")
            if (tasks.isEmpty()) {
                Text("Nothing due today",Modifier.padding(top=9.dp,bottom=16.dp),fontSize=13.sp,lineHeight=18.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                EmptyTileAction("New checklist")
            } else {
                tasks.take(2).forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressClick { onOpenEntry(task.entryId) }
                            .padding(top = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = false,
                            onCheckedChange = { onCompleteTask(task.checklistItemId) },
                            modifier = Modifier.size(29.dp).touchFeedback(),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                task.text,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                maxLines = 1,
                            )
                            Text(
                                task.entryTitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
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
    canvases:Boolean,
    create:()->Unit,
) {
    Box(modifier.heightIn(min=144.dp).dashboardTile(if(canvases)5 else 3).pressClick(enabled=notes.isEmpty(),onClick=create)){
        Column(Modifier.padding(13.dp)) {
            TileLabel(if(canvases)"Recent canvases" else "Recent notes",if(canvases)"Canvas" else "Note")
            if (notes.isEmpty()) {
                Text(if(canvases)"No canvases yet" else "No notes yet",Modifier.padding(top=9.dp,bottom=16.dp),fontSize=13.sp,lineHeight=18.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                EmptyTileAction(if(canvases)"New canvas" else "New note")
            } else {
                notes.forEach { entry ->
                    Text(
                        entry.title.ifBlank { "Untitled" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .pressClick { onOpenEntry(entry.id) }
                            .padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        maxLines = 1, overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

internal fun safeColor(hex: String): Color =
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

internal fun blendColors(foreground: Color, background: Color, amount: Float): Color {
    val fraction = amount.coerceIn(0f, 1f)
    return Color(
        red = foreground.red * fraction + background.red * (1f - fraction),
        green = foreground.green * fraction + background.green * (1f - fraction),
        blue = foreground.blue * fraction + background.blue * (1f - fraction),
        alpha = 1f,
    )
}

// Three overlapping pages carry the stack's tag colours at both dashboard sizes.
@Composable
private fun BundleRow(index:Int,total:Int,
    count:Int,expanded:Boolean,toggle:()->Unit,
    onAdd:()->Unit,
    ring:List<TagEntity>,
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
    var menuOpen by remember(bundle.id) { mutableStateOf(false) }
    StackRow(bundle.title,ring.map{safeColor(it.color)},index,total,onClick,{menuOpen=true},onAdd){
                if(count>0)Row(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.background)
                    .pressClick(onClick=toggle).padding(horizontal=8.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(count.toString(),fontWeight=FontWeight.Medium,fontSize=14.sp)
                    Mark(if(expanded)"Down" else "Next")
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    PressDropdownMenuItem(
                        text = { Text(if (bundle.pinned) "Unpin stack" else "Pin stack") },
                        onClick = {
                            menuOpen = false
                            onPin()
                        },
                    )
                    PressDropdownMenuItem(
                        text = { Text("Edit stack") },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    PressDropdownMenuItem(
                        text = { Text("Move stack") },
                        onClick = {
                            menuOpen = false
                            onMove()
                        },
                    )
                    PressDropdownMenuItem(
                        text = { Text("Duplicate stack") },
                        onClick = {
                            menuOpen = false
                            onDuplicate()
                        },
                    )
                    PressDropdownMenuItem(
                        text = { Text("Archive stack") },
                        onClick = {
                            menuOpen = false
                            onArchive()
                        },
                    )
                    PressDropdownMenuItem(
                        text = { Text("Delete stack") },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
    }
}

@Composable
private fun EntryEditorScreen(
    owner:BundleEntity?,
    repository:FolioRepository,
    media: List<AttachmentEntity>,
    onAttach: () -> Unit,
    onAudio: (File, String) -> Unit,
    onView: (AttachmentEntity) -> Unit,
    entry: EntryEntity,
    checklistItems: List<ChecklistItemEntity>,
    availableTags: List<TagEntity>,
    assignedTags: List<TagEntity>,
    reminders: List<ReminderEntity>,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onSave: (EntryEntity) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (ChecklistItemEntity, Boolean) -> Unit,
    onSetTaskDue: (ChecklistItemEntity, Long?) -> Unit,
    onMoveTask:(ChecklistItemEntity,Int)->Unit,
    onRenameTask: (Long, String) -> Unit,
    onDeleteTask: (ChecklistItemEntity) -> Unit,
    onSetTags: (List<TagEntity>) -> Unit,
    onSetReminder: (ReminderEntity?, Long) -> Unit,
    onDismissReminder: (ReminderEntity) -> Unit,
    onDeleteEntry: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    val positions = remember { context.getSharedPreferences("editor_positions", 0) }
    val scroll = rememberScrollState(remember(entry.id){positions.getInt("scroll" + entry.id, 0)})
    val isNumbered=entry.type==EntryTypes.NUMBERED_LIST
    val originalBody=remember(entry.id){entry.body}
    val initialDraft=remember(entry.id){openDraft(originalBody,positions.getInt("cursor"+entry.id,0),isNumbered)}
    var body by remember(entry.id) { mutableStateOf(initialDraft) }
    var typingStyles by remember(entry.id){mutableStateOf<Set<String>?>(null)}
    // Keep serialization out of the typing and selection path.
    fun savedText()=if(body.annotatedString==initialDraft.annotatedString)originalBody else body.stored(isNumbered)
    var undo by remember(entry.id) { mutableStateOf(emptyList<TextFieldValue>()) }
    var redo by remember(entry.id) { mutableStateOf(emptyList<TextFieldValue>()) }
    var recording by remember { mutableStateOf(false) }
    fun edit(next: TextFieldValue) {
        if (next.annotatedString != body.annotatedString) {
            undo = undo.takeLast(29) + body
            redo = emptyList()
        }
        body = next
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) runCatching { context.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { it.write(savedText()) } }
            .onFailure { android.widget.Toast.makeText(context,"Export failed",0).show() }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val input = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { reader ->
                val buffer = CharArray(300001)
                var count = 0
                while (count < buffer.size) {
                    val n = reader.read(buffer,count,buffer.size-count)
                    if (n < 0) break
                    count += n
                }
                require(count <= 300000)
                String(buffer,0,count)
            }
            edit(openDraft(input,0))
        }.onFailure { android.widget.Toast.makeText(context,"Cannot import. Limit 300,000 characters.",0).show() }
    }

    var deleteTask by remember { mutableStateOf<ChecklistItemEntity?>(null) }
    var readingMode by rememberSaveable(entry.id) { mutableStateOf(entry.type == EntryTypes.NUMBERED_LIST && entry.body.isNotBlank()) }
    var noteTextSize by remember(entry.id) {
        mutableStateOf(entry.textSizeSp.coerceIn(12, 30).toFloat())
    }

    // Track the last persisted text independently of Compose's current Room
    // emission. Incoming changes must never be echoed back by the old debounce.
    var sentTitle by remember(entry.id){mutableStateOf(entry.title)}
    var sentBody by remember(entry.id){mutableStateOf(entry.body)}
    var sentSize by remember(entry.id){mutableIntStateOf(entry.textSizeSp)}
    val ownSaves=remember(entry.id){mutableListOf<Triple<String,String,Int>>()}
    LaunchedEffect(entry.title,entry.body,entry.textSizeSp){
        val echo=ownSaves.indexOf(Triple(entry.title,entry.body,entry.textSizeSp))
        if(echo>=0){
            ownSaves.subList(0,echo+1).clear()
        }else{
            ownSaves.clear()
            if(entry.title!=sentTitle){
                if(title==sentTitle)title=entry.title
                else if(title!=entry.title)title=Collaboration.text(sentTitle,title,entry.title)?:title
                sentTitle=entry.title
            }
            if(entry.body!=sentBody){
                val draft=savedText()
                val next=Collaboration.text(sentBody,draft,entry.body)
                sentBody=entry.body
                if(next!=null && next!=draft){
                    val parsed=openDraft(next,numbered=isNumbered)
                    val offset=Collaboration.cursor(body.text,parsed.text,body.selection.start)
                    body=parsed.copy(selection=TextRange(offset))
                    undo=emptyList();redo=emptyList()
                }else if(next==null){
                    // A new local keystroke landed between a pull and the Room
                    // emission. Protect the incoming text before the next save.
                    val copy=entry.copy(id=0,title=entry.title+" · PC copy",type=EntryTypes.NOTE)
                    widgetScope.launch{repository.dao.insertEntry(copy);PCLink.alerts.tryEmit("Both versions saved. Look for the PC copy.")}
                }
            }
            if(noteTextSize.toInt()==sentSize)noteTextSize=entry.textSizeSp.coerceIn(12,30).toFloat()
            sentSize=entry.textSizeSp
        }
    }
    val flushDraft by rememberUpdatedState(newValue = {
        val raw=savedText()
        if(title!=sentTitle || raw!=sentBody || noteTextSize.toInt()!=sentSize){
            sentTitle=title;sentBody=raw;sentSize=noteTextSize.toInt()
            ownSaves.add(Triple(title,raw,sentSize))
            if(ownSaves.size>5)ownSaves.removeAt(0)
            onSave(entry.copy(title=title,body=raw,textSizeSp=sentSize))
        }
    })
    DisposableEffect(entry.id) { onDispose {
        positions.edit().putInt("scroll"+entry.id,scroll.value).putInt("cursor"+entry.id,body.selection.start).apply()
        flushDraft()
    } }
    LaunchedEffect(title,body.annotatedString,noteTextSize,sentBody,sentTitle){
        delay(300)
        flushDraft()
    }

    val scope=rememberCoroutineScope()
    val focus=androidx.compose.ui.platform.LocalFocusManager.current
    val checklist=entry.type==EntryTypes.CHECKLIST
    val numbered=entry.type==EntryTypes.NUMBERED_LIST
    val note=entry.type==EntryTypes.NOTE
    var front by option("frontTag"+entry.id,"")
    val tag=assignedTags.firstOrNull{it.id.toString()==front} ?: assignedTags.firstOrNull()
    var panel by rememberSaveable(entry.id){mutableStateOf("")}
    var searching by rememberSaveable{mutableStateOf(false)}
    var filter by rememberSaveable{mutableStateOf("")}
    var format by rememberSaveable{mutableStateOf(false)}
    var selectedTask by remember{mutableStateOf<Long?>(null)}
    var taskDraft by remember{mutableStateOf(TextFieldValue(""))}
    var doneUndo by remember{mutableStateOf(emptyList<Pair<ChecklistItemEntity,Boolean>>())}
    var doneRedo by remember{mutableStateOf(emptyList<Pair<ChecklistItemEntity,Boolean>>())}
    fun commitTask(){
        val id=selectedTask
        val value=taskDraft.stored().trim()
        if(value.isNotBlank()){
            if(id==null)onAddTask(value) else if(checklistItems.find{it.id==id}?.text!=value)onRenameTask(id,value)
        }
        selectedTask=null
        taskDraft=TextFieldValue("")
    }
    val latestTask by rememberUpdatedState{commitTask()}
    DisposableEffect(entry.id){onDispose{if(checklist)latestTask()}}
    val camera=rememberCamera(repository,entry.bundleId,entry.id)
    fun attachImage(){
        scope.launch{
            val file=pasteFile(context,repository,entry.id,entry.bundleId)
            if(file!=null && note){
                val marker="\n![[file:$file]]\n"
                val i=body.selection.max
                edit(body.typed(TextFieldValue(body.text.replaceRange(i,i,marker),TextRange(i+marker.length)),false))
                readingMode=true
            }
        }
    }
    val currentDraft=if(checklist)taskDraft else body
    val lineMarker=remember(currentDraft.text,currentDraft.selection){activeList(currentDraft)}
    val activeStyles=if(currentDraft.selection.collapsed)typingStyles?:currentDraft.stylesHere() else currentDraft.stylesHere()
    fun typedDraft(next:TextFieldValue):TextFieldValue{
        if(next.text==currentDraft.text && next.selection!=currentDraft.selection)typingStyles=null
        return currentDraft.typed(next,null,!checklist,activeStyles)
    }
    fun changeFormat(action:String){
        val value=if(checklist)taskDraft else body
        val changed=when(action){
            in formats.keys->{
                if(value.selection.collapsed){
                    typingStyles=if(action in activeStyles)activeStyles-action else activeStyles+action
                    return
                }
                typingStyles=null
                value.withFormat(action,action !in activeStyles)
            }
            "Bullets"->value.prefixLines("• ")
            "Numbers"->if(numbered && value.text=="1. ")value.copy(selection=TextRange(3)) else value.prefixLines("1. ")
            else->value
        }
        if(checklist)taskDraft=changed else edit(changed)
    }
    BundlePaper(entry.bundleId,owner?.color,tag?.color,true){
        val c=MaterialTheme.colorScheme
        val hue=tag?.let{listAccentInk(safeColor(it.color),c.background)} ?: c.primary
        val toolInk=if(tag==null)c.onSurface else readableAccent(hue,c.background)
        val ink=blendColors(c.onSurface,c.background,.81f)
        val bar=c.surface
        val bodyStyle=MaterialTheme.typography.bodyLarge.copy(color=ink,fontSize=noteTextSize.sp,lineHeight=(noteTextSize*1.34f).sp)
        val editorKeyboard=androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val editingField=remember{androidx.compose.ui.focus.FocusRequester()}
        if(panel=="Link tracker"){
            BackHandler{panel=""}
            EntryProgress(repository,entry){panel=""}
            return@BundlePaper
        }
        BackHandler(searching||format){
            if(searching){filter="";searching=false}
            else {format=false;focus.clearFocus()}
        }
        val controls=rememberBar(entry.id)
        LaunchedEffect(format,readingMode,searching){controls.reset()}
        Box(modifier.fillMaxSize().navigationBarsPadding().imePadding()){
          Column(Modifier.fillMaxSize().nestedScroll(controls).verticalScroll(scroll).padding(horizontal=17.dp)){
            Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
                Tool("Back","Back",toolInk,false,onBack)
                Column(Modifier.weight(1f).padding(start=2.dp)){
                    Text(owner?.title?:"Folio",color=toolInk,fontSize=16.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                    Text(editedAt(entry.updatedAt),color=c.onSurfaceVariant,fontSize=14.sp,lineHeight=17.sp,maxLines=1)
                }
                if(!readingMode){
                    val canUndo=if(checklist)doneUndo.isNotEmpty() else undo.isNotEmpty()
                    val canRedo=if(checklist)doneRedo.isNotEmpty() else redo.isNotEmpty()
                    Tool("Undo","Undo",toolInk.copy(alpha=if(canUndo)1f else .36f),false){
                        if(checklist && canUndo){
                            val p=doneUndo.last();doneUndo=doneUndo.dropLast(1);doneRedo=doneRedo+p;onToggleTask(p.first,!p.second)
                        }else if(undo.isNotEmpty()){redo=redo+body;typingStyles=null;body=undo.last();undo=undo.dropLast(1)}
                    }
                    Tool("Redo","Redo",toolInk.copy(alpha=if(canRedo)1f else .36f),false){
                        if(checklist && canRedo){
                            val p=doneRedo.last();doneRedo=doneRedo.dropLast(1);doneUndo=doneUndo+p;onToggleTask(p.first,p.second)
                        }else if(redo.isNotEmpty()){undo=undo+body;typingStyles=null;body=redo.last();redo=redo.dropLast(1)}
                    }
                }
            }
            BasicTextField(title,{title=it},Modifier.touchFeedback().fillMaxWidth().padding(horizontal=3.dp,vertical=6.dp).onFocusChanged{if(it.isFocused)format=false},
                readOnly=readingMode,textStyle=MaterialTheme.typography.headlineMedium.copy(color=c.onSurface,fontWeight=FontWeight.SemiBold,fontSize=26.sp,lineHeight=32.sp),
                cursorBrush=SolidColor(hue),decorationBox={inner->Box{if(title.isEmpty())Text("Title",style=MaterialTheme.typography.headlineMedium);inner()}})
            Spacer(Modifier.height(10.dp))
            if(entry.bundleId!=null){
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                    availableTags.forEach{t->
                        val assigned=assignedTags.any{it.id==t.id}
                        TagPill(t.name,safeColor(t.color),assigned){
                            val next=if(assigned)assignedTags.filterNot{it.id==t.id} else assignedTags+t
                            front=next.lastOrNull()?.id?.toString().orEmpty()
                            onSetTags(next)
                        }
                    }
                    Tool("More","Entry options",toolInk){panel="Options"}
                    Tool("Tag","Manage tags",toolInk){panel="Tags"}
                }
                Spacer(Modifier.height(15.dp))
            }
            if(searching){
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(bar).padding(start=17.dp),verticalAlignment=Alignment.CenterVertically){
                    val qFocus=remember{androidx.compose.ui.focus.FocusRequester()}
                    BasicTextField(filter,{filter=it},Modifier.touchFeedback().weight(1f).focusRequester(qFocus),singleLine=true,textStyle=bodyStyle,cursorBrush=SolidColor(hue),
                        decorationBox={inner->Box{if(filter.isEmpty())Text("Find in this entry");inner()}})
                    LaunchedEffect(Unit){qFocus.requestFocus()}
                    Tool("Close","End search",toolInk,false){filter="";searching=false}
                }
                Spacer(Modifier.height(12.dp))
            }
            if(entry.type==EntryTypes.CANVAS)PressButton(onClick=onBack){Text("Return to canvas")}
            else if(checklist) {
                val peers=remember(checklistItems){checklistItems.groupBy{it.isComplete}}
                val matches=remember(checklistItems,filter){if(filter.isEmpty())checklistItems else checklistItems.filter{it.text.contains(filter,true)}}
                if(filter.isNotBlank() && matches.isEmpty())Text("No matching tasks")
                matches.forEach{item->key(item.id){
                    val list=peers.getValue(item.isComplete)
                    TaskLine(item,hue,ink,noteTextSize,selectedTask==item.id,if(selectedTask==item.id)taskDraft else TextFieldValue(),{taskDraft=typedDraft(it)},readingMode,
                        toggle={
                            val done=!item.isComplete
                            doneUndo=doneUndo.takeLast(29)+(item to done);doneRedo=emptyList()
                            onToggleTask(item,done)
                        },start={
                            commitTask();selectedTask=item.id;typingStyles=null;taskDraft=openDraft(item.text);format=true
                        },finish={commitTask();format=false},due={onSetTaskDue(item,it)},
                        up=if(list.first()!=item)({onMoveTask(item,-1)})else null,
                        down=if(list.last()!=item)({onMoveTask(item,1)})else null,
                        delete={deleteTask=item})
                }}
                if(!readingMode && !searching && selectedTask==null){
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Tool(if(taskDraft.text.isBlank())"Create" else "Check","Add task",toolInk,false){
                            if(taskDraft.text.isNotBlank())commitTask()
                            editingField.requestFocus()
                            editorKeyboard?.show()
                        }
                        val typing=typingLight(taskDraft)
                        BasicTextField(taskDraft,{v->
                            if('\n' in v.text){
                                taskDraft=typedDraft(TextFieldValue(v.text.substringBefore('\n')));commitTask()
                                taskDraft=TextFieldValue(v.text.substringAfter('\n'))
                            }else taskDraft=typedDraft(v)
                        },Modifier.touchFeedback().weight(1f).focusRequester(editingField).onFocusChanged{if(it.isFocused)format=true}.padding(vertical=5.dp).then(typing.layer(hue)),
                            onTextLayout={typing.layout=it},textStyle=bodyStyle,cursorBrush=SolidColor(hue),
                            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Done),
                            keyboardActions=androidx.compose.foundation.text.KeyboardActions(onDone={commitTask()}),
                            decorationBox={inner->Box{if(taskDraft.text.isBlank())Text("New task",style=bodyStyle,color=ink.copy(alpha=.6f));inner()}})
                    }
                }
            } else if(filter.isNotBlank()){
                val lines=savedText().lines().withIndex().filter{it.value.contains(filter,true)}
                if(lines.isEmpty())Text("No matches")
                lines.forEach{(i,line)->Text("${i+1}.  $line",Modifier.padding(vertical=5.dp),style=bodyStyle)}
            } else if(readingMode && numbered) {
                val lines=savedText().lines().map{withoutNumber(it)}.filter{it.isNotBlank()}
                lines.forEachIndexed{i,line->
                    var menu by remember{mutableStateOf(false)}
                    fun move(step:Int){
                        val list=lines.toMutableList()
                        list.add(i+step,list.removeAt(i))
                        edit(openDraft(list.joinToString("\n"),0,true))
                        menu=false
                    }
                    Row(Modifier.fillMaxWidth().pressHold(onClick={readingMode=false},onLongClick={menu=true})
                        .padding(horizontal=4.dp,vertical=5.dp)){
                        Text("${i+1}. ",color=hue,fontWeight=FontWeight.SemiBold,style=bodyStyle)
                        Text(markdownAnnotated(line,bar),Modifier.weight(1f),style=bodyStyle)
                        DropdownMenu(menu,{menu=false}){
                            if(i>0)PressDropdownMenuItem(text={Text("Move up")},onClick={move(-1)})
                            if(i<lines.lastIndex)PressDropdownMenuItem(text={Text("Move down")},onClick={move(1)})
                            PressDropdownMenuItem(text={Text("Edit lines")},onClick={menu=false;readingMode=false})
                        }
                    }
                }
            } else if(readingMode && note){
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    val files=media.associateBy { it.id }
                    savedText().lines().forEach { line ->
                        val fileId=com.foliospace.data.inlineFile.matchEntire(line)?.groupValues?.get(1)?.toLongOrNull()
                        if(fileId!=null) {
                            val file=files[fileId]
                            if(file==null) Text("Attachment unavailable",color=MaterialTheme.colorScheme.onSurfaceVariant)
                            else {
                                if(file.mimeType.startsWith("image/")) Photo(file.uri, Modifier.fillMaxWidth().height(170.dp).pressClick { onView(file) })
                                PressTextButton(onClick={onView(file)}) { Text("↗  "+file.name) }
                            }
                            return@forEach
                        }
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
                            text = listMarkers(markdownAnnotated(
                                display,
                                MaterialTheme.colorScheme.secondaryContainer,
                            ),hue),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = when (headingLevel) {
                                1 -> (noteTextSize + 7).sp
                                2 -> (noteTextSize + 4).sp
                                3 -> (noteTextSize + 2).sp
                                else -> noteTextSize.sp
                            },
                            fontWeight = if (headingLevel > 0) FontWeight.SemiBold else FontWeight.Normal,
                            fontStyle = if (line.startsWith("> ")) FontStyle.Italic else FontStyle.Normal,
                            lineHeight = (noteTextSize * 1.5f).sp,
                        )
                    }

                }
            } else {
                val listStyle=remember(hue){androidx.compose.ui.text.input.VisualTransformation{source->
                    androidx.compose.ui.text.input.TransformedText(listMarkers(source,hue),androidx.compose.ui.text.input.OffsetMapping.Identity)
                }}
                val typing=typingLight(body)
                BasicTextField(body,{edit(typedDraft(it))},Modifier.touchFeedback().fillMaxWidth().padding(horizontal=8.dp,vertical=5.dp).heightIn(min=265.dp).focusRequester(editingField)
                    .onFocusChanged{if(it.isFocused)format=true}.padding(horizontal=4.dp,vertical=4.dp).then(typing.layer(hue)),
                    onTextLayout={typing.layout=it},textStyle=bodyStyle,cursorBrush=SolidColor(hue),visualTransformation=listStyle,
                    decorationBox={inner->Box{if(body.text.isEmpty()) Text(if(numbered)"Write one item per line" else "Start writing…",style=bodyStyle,
                        color=c.onSurfaceVariant);inner()}})
            }
        if (recording) VoiceRecorderCard(onSave = onAudio)
        media.filterNot{readingMode && note && body.text.contains("![[file:"+it.id+"]]")}.forEach { item ->
            if (item.mimeType.startsWith("image/")) Photo(item.uri, Modifier.fillMaxWidth().height(145.dp).pressClick { onView(item) })
            Row(verticalAlignment=Alignment.CenterVertically) {
                PressTextButton(modifier=Modifier.weight(1f),onClick = { onView(item) }) { Text(item.name,maxLines=2) }
                if(entry.type==EntryTypes.NOTE && !readingMode) PressTextButton(onClick={
                    val offset=body.selection.max
                    val marker="\n![[file:"+item.id+"]]\n"
                    edit(body.typed(TextFieldValue(body.text.replaceRange(offset,offset,marker),TextRange(offset+marker.length)),false))
                    readingMode=true
                }) { Text("Insert inline") }
            }
        }

            Spacer(Modifier.height(99.dp))
          }
          val toolbarArrival=sectionArrival(format && !readingMode && !searching)
          FlatDock(bar,Modifier.align(Alignment.BottomCenter).padding(horizontal=10.dp,vertical=8.dp).retreat(controls.hidden).arrive(toolbarArrival)){
          Row(Modifier.fillMaxWidth().heightIn(min=57.dp).padding(horizontal=9.dp),
              verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly){
              if(format && !readingMode && !searching){
                  listOf("Bold","Italic","Type","Strike","Code","Quote","Bullets","Numbers","AddCircle").forEach{action->
                      val active=when(action){
                          in formats.keys->action in activeStyles
                          "Numbers"->lineMarker=="Numbers"
                          "Bullets"->lineMarker=="Bullets"
                          else->false
                      }
                      val activation by animateFloatAsState(if(active)1f else 0f,tween(motionTime(MotionTokens.toggle)),label="Format")
                      Box(Modifier.weight(1f).height(40.dp).graphicsLayer{
                          scaleX=1f+activation*.04f;scaleY=scaleX
                      }.clip(RoundedCornerShape(13.dp)).drawBehind{drawRect(toolInk.copy(alpha=.15f*activation))}
                          .semantics{contentDescription=action;if(action!="AddCircle")this[androidx.compose.ui.semantics.SemanticsProperties.Selected]=active}.pressClick{
                          if(action=="AddCircle")panel="Formatting" else {
                              changeFormat(action)
                              if(selectedTask==null)runCatching{editingField.requestFocus();editorKeyboard?.show()}
                          }
                      },contentAlignment=Alignment.Center){
                          when(action){
                              "Bold","Italic","Quote"->Text(if(action=="Bold")"B" else if(action=="Italic")"I" else "❞",fontWeight=FontWeight((470+310*activation).toInt()),
                                  fontStyle=if(action=="Italic")FontStyle.Italic else FontStyle.Normal,fontSize=19.sp,color=toolInk)
                              else->Mark(action,toolInk)
                          }
                      }
                  }
              }else{
                  Tool("Menu","Entry menu",toolInk,false){panel="Options"}
                  Tool("Clip","Attach",toolInk,false){panel="Attach"}
                  Tool("Find","Find in entry",toolInk,false){searching=!searching;filter="";if(searching)scope.launch{scroll.scrollTo(0)}}
                  Spacer(Modifier.weight(1f))
                  if(note||checklist||numbered){
                      Tool("Type","Formatting",toolInk,false){
                          readingMode=false;searching=false;filter="";format=true
                          if(selectedTask==null)scope.launch{withFrameNanos{};runCatching{editingField.requestFocus()}}
                      }
                      Tool(if(readingMode)"Edit" else "Book",if(readingMode)"Edit" else "Read",toolInk,false){
                          focus.clearFocus();if(checklist)commitTask();readingMode=!readingMode;format=false
                      }
                  }
              }
          }}
        }
        fun dismiss(){panel=""}
        when(panel){
            "Options"->Sheet("Entry options",::dismiss){
                ActionRow(0,4,"Timer","Reminders",if(reminders.isEmpty())"" else "${reminders.size} scheduled"){panel="Reminders"}
                ActionRow(1,4,"Insights","Link tracker"){focus.clearFocus();format=false;panel="Link tracker"}
                ActionRow(2,4,"Type","Text size","${noteTextSize.toInt()} sp"){panel="Formatting"}
                ActionRow(3,4,"Clip","Attachments"){panel="Attach"}
                if(note){
                    SectionLabel("Markdown")
                    ActionRow(0,2,"Note","Import Markdown"){dismiss();load.launch(arrayOf("text/*"))}
                    ActionRow(1,2,"Backup","Export Markdown"){dismiss();export.launch(title.ifBlank{"Note"}+".md")}
                }
                PressTextButton(onClick={dismiss();onDeleteEntry()}){Text("Delete entry",color=c.error)}
            }
            "Formatting"->Sheet("Formatting",::dismiss){
                Text("Text size · ${noteTextSize.toInt()} sp")
                Slider(noteTextSize,{noteTextSize=it},modifier=Modifier.touchFeedback(),valueRange=12f..30f,steps=17)
                if(note)Row{repeat(3){level->PressTextButton(onClick={
                    edit(prefixMarkdownLine(body,"#".repeat(level+1)+" "));dismiss()
                }){Text("H${level+1}")}}}
                ActionRow(0,2,"Book","Read"){focus.clearFocus();if(checklist)commitTask();format=false;readingMode=true;dismiss()}
                ActionRow(1,2,"Clip","Attach"){panel="Attach"}
                PressTextButton(onClick={focus.clearFocus();format=false;dismiss()}){Text("Close toolbar")}
            }
            "Camera"->CaptureOptions(::dismiss,camera)
            "Attach"->Sheet("Add to entry",::dismiss){
                ActionRow(0,4,"Photo","Paste image"){dismiss();attachImage()}
                ActionRow(1,4,"Import","Attach files"){dismiss();onAttach()}
                ActionRow(2,4,"Camera","Take photo or video"){panel="Camera"}
                ActionRow(3,4,"Record",if(recording)"Hide recorder" else "Voice note"){
                    dismiss();recording=!recording;scope.launch{withFrameNanos{};scroll.scrollTo(scroll.maxValue)}
                }
            }
            "Tags"->owner?.let{b->TagManagerDialog(repository,b,availableTags,::dismiss,{name,color->
                scope.launch{repository.createTag(b.id,name,color,(availableTags.maxOfOrNull{it.position}?:-1)+1)}
            },{t->scope.launch{repository.deleteTag(t)}})}
            "Reminders"->Sheet("Reminders",::dismiss){
                ActionRow(0,1,"Timer","Add reminder"){showReminderPicker(context,null){onSetReminder(null,it)}}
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
                PressTextButton(
                    onClick = {
                        showReminderPicker(context, reminder) { atMillis ->
                            onSetReminder(reminder, atMillis)
                        }
                    },
                ) {
                    Text("Reschedule", fontSize = 11.sp)
                }
                PressTextButton(onClick = { onDismissReminder(reminder) }) {
                    Text("Dismiss", color = Color(0xFFB3261E), fontSize = 11.sp)
                }
            }
        }

            }
        }
    }
    deleteTask?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTask = null },
            title = { Text("Remove this task?") },
            confirmButton = {
                PressTextButton(
                    onClick = {
                        deleteTask = null
                        onDeleteTask(item)
                    },
                ) {
                    Text("Remove", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                PressTextButton(onClick = { deleteTask = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}


@Composable
private fun TaskLine(item:ChecklistItemEntity,hue:Color,ink:Color,size:Float,editing:Boolean,draft:TextFieldValue,
    edit:(TextFieldValue)->Unit,readOnly:Boolean,toggle:()->Unit,start:()->Unit,finish:()->Unit,due:(Long?)->Unit,
    up:(()->Unit)?,down:(()->Unit)?,delete:()->Unit){
    var menu by remember{mutableStateOf(false)}
    val ctx=LocalContext.current
    val fill by animateFloatAsState(if(item.isComplete)1f else 0f,tween(motionTime(MotionTokens.toggle)),label="Check")
    val taskPaper=MaterialTheme.colorScheme.surface
    val taskInk=blendColors(hue,ink,fill)
    val style=MaterialTheme.typography.bodyLarge.copy(fontSize=size.sp,lineHeight=(size*1.32f).sp,color=taskInk,
        textDecoration=if(item.isComplete)TextDecoration.LineThrough else null)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(44.dp,48.dp).clip(CircleShape).semantics{contentDescription=if(item.isComplete)"Reopen task" else "Complete task"}
            .pressHold(onClick=toggle,onLongClick={menu=true}),contentAlignment=Alignment.Center){
            Canvas(Modifier.size(21.dp).graphicsLayer{
                val n=1f+.10f*kotlin.math.sin(fill*3.141593f)
                scaleX=n;scaleY=n
            }){
                val radius=this.size.minDimension/2
                val stroke=2.dp.toPx()
                drawCircle(hue,radius-stroke/2,style=Stroke(stroke))
                if(fill>0f)drawCircle(hue,radius*fill)
            }
        }
        Column(Modifier.weight(1f)){
            if(editing){
                val focus=remember{androidx.compose.ui.focus.FocusRequester()}
                val typing=typingLight(draft)
                BasicTextField(draft,edit,Modifier.touchFeedback().fillMaxWidth().focusRequester(focus).padding(vertical=5.dp).then(typing.layer(hue)),
                    onTextLayout={typing.layout=it},textStyle=style,cursorBrush=SolidColor(hue),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(
                        imeAction=androidx.compose.ui.text.input.ImeAction.Done),
                    keyboardActions=androidx.compose.foundation.text.KeyboardActions(onDone={finish()}))
                LaunchedEffect(Unit){focus.requestFocus()}
            }else Text(remember(item.text,taskPaper){markdownAnnotated(item.text,taskPaper)},
                Modifier.fillMaxWidth().pressHold(onClick={if(readOnly)toggle() else start()},onLongClick={menu=true},
                    onLongClickLabel="Task options").padding(vertical=5.dp),style=style,color=taskInk,
                textDecoration=if(item.isComplete)TextDecoration.LineThrough else null)
            item.dueAt?.let{Text("Due "+dayOf(it),Modifier.pressClick{menu=true},fontSize=12.sp,color=hue)}
            DropdownMenu(menu,{menu=false}){
                PressDropdownMenuItem(text={Text("Set due date")},onClick={
                    menu=false
                    val now=java.time.LocalDate.now()
                    DatePickerDialog(ctx,{_,y,m,d->due(java.time.LocalDate.of(y,m+1,d).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())},
                        now.year,now.monthValue-1,now.dayOfMonth).show()
                })
                if(item.dueAt!=null)PressDropdownMenuItem(text={Text("Clear due date")},onClick={menu=false;due(null)})
                if(up!=null)PressDropdownMenuItem(text={Text("Move up")},onClick={menu=false;up()})
                if(down!=null)PressDropdownMenuItem(text={Text("Move down")},onClick={menu=false;down()})
                PressDropdownMenuItem(text={Text("Remove task")},onClick={menu=false;delete()})
            }
        }
        if(editing)Tool("Check","Save task",hue,false,finish)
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
    return value.typed(TextFieldValue(updated, selection),false,false)
}

private fun prefixMarkdownLine(value:TextFieldValue,prefix:String)=value.prefixLines(prefix)

private val markdownPattern = Regex("(https?://[^\\s<>]+|\\*\\*.+?\\*\\*|~~.+?~~|\\*.+?\\*|`.+?`)")
private fun markdownAnnotated(text: String, codeBackground: Color) = buildAnnotatedString {
    if(Regex("<(i|big|s|code|mark)>").containsMatchIn(text)){append(openDraft(text).annotatedString);return@buildAnnotatedString}
    val pattern = markdownPattern

    var cursor = 0
    pattern.findAll(text).forEach { match ->
        append(text.substring(cursor, match.range.first))
        val token = match.value
        when {
            token.startsWith("https://") || token.startsWith("http://") -> {
                pushLink(androidx.compose.ui.text.LinkAnnotation.Url(token))
                withStyle(SpanStyle(textDecoration=TextDecoration.Underline)) { append(token) }
                pop()
            }
            token.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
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
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=18.dp)) {
        Text("Create", Modifier.padding(vertical=20.dp),fontSize=27.sp,fontWeight=FontWeight.SemiBold)
        if(parentTitle!=null) SectionLabel("In $parentTitle")
        NewKinds(onCreate)
    }
}

@Composable
internal fun TagManagerDialog(
    repository: FolioRepository?, bundle: BundleEntity?,
    tags: List<TagEntity>,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
    onDelete: (TagEntity) -> Unit,
    privateEdit:((TagEntity)->Unit)?=null, privateSwap:((TagEntity,TagEntity)->Unit)?=null,
) {
    val palette=stackPalette
    var name by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf(palette[tags.size%palette.size]) }
    var editing by remember { mutableStateOf<TagEntity?>(null) }
    var picking by remember { mutableStateOf(false) }
    var workflow by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<TagEntity?>(null) }
    val scope=rememberCoroutineScope()
    val c=MaterialTheme.colorScheme
    val duplicate=tags.any{it.id!=editing?.id && it.name.equals(name.trim(),true)}
    fun reset(){
        editing=null;name="";color=palette[(tags.size+1)%palette.size]
    }
    Sheet("Manage tags",onDismiss){
        SoftField("Tag name",name,{name=it},hint="Movies, to do, ideas…")
        ColorSettingRow("Tag colour",color){picking=true}
        palette.chunked(6).forEach{line->Row(Modifier.fillMaxWidth().padding(vertical=3.dp),horizontalArrangement=Arrangement.SpaceEvenly){
            line.forEach{swatch->
                Box(Modifier.size(37.dp).clip(CircleShape).background(safeColor(swatch)).pressClick{color=swatch},
                    contentAlignment=Alignment.Center){
                    if(color==swatch)Mark("Check",onFill(safeColor(swatch)))
                }
            }
        }
        }
        if(duplicate)Text("This name is already in use.",color=c.error)
        Row(Modifier.fillMaxWidth().padding(vertical=13.dp),horizontalArrangement=Arrangement.End){
            PressTextButton(onClick={if(editing!=null)reset() else onDismiss()}){Text(if(editing!=null)"Cancel" else "Done")}
            PressButton(enabled=name.isNotBlank() && !duplicate,onClick={
                val item=editing?.copy(name=name.trim(),color=color)
                if(item==null)onAdd(name.trim(),color) else if(privateEdit!=null)privateEdit(item) else scope.launch{requireNotNull(repository).dao.editTag(item)}
                reset()
            }){Text(if(editing==null)"Add tag" else "Save tag")}
        }
        if(tags.isNotEmpty())SectionLabel("Tag order")
        tags.forEachIndexed{i,t->
            Row(Modifier.fillMaxWidth().padding(bottom=3.dp).clip(groupShape(i,tags.size)).background(c.surface)
                .pressClick{editing=t;name=t.name;color=t.color}.padding(start=18.dp,end=8.dp,top=6.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(17.dp).clip(CircleShape).background(safeColor(t.color)))
                Text(t.name,Modifier.weight(1f).padding(horizontal=11.dp),fontWeight=FontWeight.Medium)
                if(i>0)Tool("Up","Move "+t.name+" up",disc=false){if(privateSwap!=null)privateSwap(t,tags[i-1]) else scope.launch{requireNotNull(repository).dao.swapTags(t,tags[i-1])}}
                Tool("Edit","Edit "+t.name,disc=false){editing=t;name=t.name;color=t.color}
                Tool("Close","Remove "+t.name,disc=false){pending=t}
            }
        }
        if(tags.size>1 && bundle!=null && repository!=null){
            Spacer(Modifier.height(16.dp))
            ActionRow(0,1,"Checklist","Task workflow",if(workflow)"Hide options" else "Choose open and completed tags"){workflow=!workflow}
            if(workflow)StatusSettings(repository,bundle,tags)
        }
        if(picking)FolioColorPicker(color,{picking=false}){color=it;picking=false}
        pending?.let{tag->AlertDialog(onDismissRequest={pending=null},title={Text("Remove "+tag.name+"?")},
            text={Text("This removes the tag from entries in this stack.")},
            confirmButton={PressTextButton(onClick={if(tag.id==editing?.id)reset();onDelete(tag);pending=null}){Text("Remove")}},
            dismissButton={PressTextButton(onClick={pending=null}){Text("Cancel")}})}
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
            fontWeight = FontWeight.SemiBold,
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
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "folio",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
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
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 32.sp,
            fontWeight = FontWeight.SemiBold,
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
                    fontWeight = FontWeight.SemiBold,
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
    repository:FolioRepository,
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
    val settingsScroll=rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(settingsScroll)
            .navigationBarsPadding().padding(start=18.dp,end=18.dp,bottom=98.dp),
    ) {
        val sections=listOf("Theme","Font and motion","Dashboard","Home screen widgets","Backup and restore","Connect PC","Private","About us")
        val descriptions=listOf("Colours and appearance","Typography and animation speed","Cards, heatmap and cover","Notes, tasks and progress","Export or restore your library","Pair a computer and sync","Locked stacks, tags and notes","Meet the developer and support Folio")
        var page by rememberSaveable { mutableStateOf(-1) }
        val settingsArrival=sectionArrival(page)
        LaunchedEffect(page){settingsScroll.scrollTo(0)}
        val shown=PageVisible.current
        BackHandler(shown && page>=0){page=-1}
        LaunchedEffect(shown){if(!shown)page=-1}

        Row(Modifier.arrive(settingsArrival).padding(top=18.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
            if(page>=0) Box(Modifier.pressClick{page=-1}.padding(10.dp)){Mark("Back")}
            Text(if(page<0)"Settings" else sections[page],fontWeight=FontWeight.SemiBold,fontSize=26.sp)
        }
        if(page<0) {
            sections.forEachIndexed { i,label ->
                if(i==0 || i==2 || i==4) Text(listOf("Appearance","","Features","","Library")[i],Modifier.padding(start=10.dp,top=15.dp,bottom=8.dp),color=MaterialTheme.colorScheme.onSurface,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                val c=MaterialTheme.colorScheme
                val shape=if(i<4)groupShape(i%2,2) else groupShape(i-4,4)
                Row(Modifier.fillMaxWidth().arrive(settingsArrival,i).padding(bottom=4.dp).clip(shape).background(c.surface).pressClick{page=i}.padding(horizontal=14.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(38.dp).clip(CircleShape).background(c.background),contentAlignment=Alignment.Center){
                        Mark(listOf("Sun","Font","Dashboard","Home","Backup","PC","Private","Book")[i],c.onSurface)
                    }
                    Column(Modifier.weight(1f).padding(horizontal=14.dp)){
                        Text(label,fontWeight=FontWeight.Medium,fontSize=16.sp,lineHeight=20.sp)
                        Text(descriptions[i],fontSize=13.sp,lineHeight=17.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Mark("Next")
                }
            }
        }
        if(page==0){
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Appearance",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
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
                    listOf("system", "light", "dark", "oled", "custom").forEach { mode ->
                        PressFilterChip(
                            shape=CircleShape, selected = themeMode == mode,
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
                    title = "Custom background",
                    color = backgroundColor,
                    onClick = { pickerTarget = "background" },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        AppearancePreview(themeMode,backgroundColor,accentColor,onThemeModeChange,onBackgroundColorChange,onAccentColorChange)
        }
        if(page==1 || page==2) DashboardControls(page)
        if(page==7) AboutFolio()
        if(page==3) LauncherControls(repository)
        if(page==5){LinkScreen();AutoLinkControl()}
        if(page==6){
            val ctx=LocalContext.current
            Text("Private notes and drawings are encrypted separately. Use the same passcode on your paired PC. A lost passcode cannot be reset.")
            PressButton(onClick={ctx.startActivity(android.content.Intent(ctx,PrivateActivity::class.java))}){Text("Open Private")}
        }
        if(page==4) SettingsCard(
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
                if (target == "accent") onAccentColorChange(color) else {
                    onBackgroundColorChange(color)
                    onThemeModeChange("custom")
                }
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
                PressTextButton(
                    onClick = {
                        confirmRestore = false
                        onImportBackup()
                    },
                ) {
                    Text("Choose backup")
                }
            },
            dismissButton = {
                PressTextButton(onClick = { confirmRestore = false }) {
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
            .pressClick(onClick = onClick)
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
internal fun FolioColorPicker(
    initialColor: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val fallbackShades = listOf(
        "#8BE8E5", "#55DFE0", "#1FD5D6", "#11B9B5", "#159F98", "#087E77",
        "#83D3B8", "#20C58B", "#238FC1", "#7050B5", "#D08A55", "#C85443",
    )

    val initialArgb = android.graphics.Color.parseColor(initialColor)
    val initialHsv = FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
    var mode by remember { mutableStateOf("vibe") }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var hex by remember { mutableStateOf(initialColor) }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var saturation by remember { mutableStateOf(initialHsv[1]) }
    var brightness by remember { mutableStateOf(initialHsv[2]) }
    fun swatch(h: Float, s: Float, v: Float): String = "#%06X".format(Locale.ROOT,
        android.graphics.Color.HSVToColor(floatArrayOf((h+360f)%360f,s,v)) and 0xFFFFFF)
    val vibeShades = (0..5).map { swatch(hue,0.14f+it*0.15f,1f-it*0.11f) } +
        listOf(-42,-28,-14,14,28,42).map { swatch(hue+it,saturation.coerceAtLeast(0.5f),brightness.coerceAtLeast(0.65f)) }
    val matching = listOf(120,150,165,180,195,240).map { swatch(hue+it,saturation.coerceAtLeast(0.55f),brightness.coerceAtLeast(0.65f)) }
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
                    .heightIn(max=470.dp)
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
                        Text("Preview", color = if (safeColor(selectedColor).luminance()>0.18f) Color.Black else Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("vibe", "exact").forEach { pickerMode ->
                        PressFilterChip(
                            selected = mode == pickerMode,
                            onClick = { mode = pickerMode },
                            label = { Text(pickerMode.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                if (mode == "vibe") {
                    Text("Shades and similar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    SwatchRows(vibeShades + fallbackShades.takeLast(6), selectedColor) { color ->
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
                    ToneSlider("hue",hue,saturation,brightness,
                        value = hue,
                        onValueChange = { updateHsv(it, saturation.coerceAtLeast(0.35f), brightness.coerceAtLeast(0.4f)) },
                        valueRange = 0f..360f,
                    )
                } else {
                    Text("Hex colour",fontSize=12.sp)
                    fun setHex(input: String) {
                        hex = input
                        if (input.matches(Regex("^#[0-9a-fA-F]{6}$"))) {
                            selectedColor = input.uppercase()
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(input), hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            brightness = hsv[2]
                        }
                    }
                    val textInk = MaterialTheme.colorScheme.onSurface
                    androidx.compose.ui.viewinterop.AndroidView(
                        modifier = Modifier.fillMaxWidth().height(54.dp).semantics {
                            setText { setHex(it.text); true }
                        },
                        factory = { c -> android.widget.EditText(c).apply {
                            setSingleLine()
                            setSelectAllOnFocus(true)
                            doAfterTextChanged { setHex(it.toString()) }
                        } },
                        update = { field ->
                            field.setTextColor(textInk.toArgb())
                            if (field.text.toString()!=hex) field.setText(hex)
                        },
                    )
                    if (!validHex) Text("Use # followed by six hex digits",color=MaterialTheme.colorScheme.error)
                    Text("Hue", fontSize = 12.sp)
                    ToneSlider("hue",hue,saturation,brightness,
                        value = hue,
                        onValueChange = { updateHsv(it, saturation, brightness) },
                        valueRange = 0f..360f,
                    )
                    Text("Saturation", fontSize = 12.sp)
                    ToneSlider("saturation",hue,saturation,brightness,
                        value = saturation,
                        onValueChange = { updateHsv(hue, it, brightness) },
                    )
                    Text("Brightness", fontSize = 12.sp)
                    ToneSlider("brightness",hue,saturation,brightness,
                        value = brightness,
                        onValueChange = { updateHsv(hue, saturation, it) },
                    )
                }
            }
        },
        confirmButton = {
            PressTextButton(
                enabled = validHex,
                onClick = { onSelect(selectedColor.uppercase()) },
            ) {
                Text("Select colour")
            }
        },
        dismissButton = {
            PressTextButton(onClick = onDismiss) { Text("Cancel") }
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
                        .pressClick { onSelect(color) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (color.equals(selectedColor, ignoreCase = true)) {
                        Text("✓", color = Color.White, fontWeight = FontWeight.SemiBold)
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
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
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
                PressOutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Text("Export")
                }
                PressOutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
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
        Mark(when(glyph) {
            "▧"->"Photo"
            "♫"->"Record"
            "▶"->"Video"
            "⌂"->"Home"
            "▱"->"Stack"
            else->"Note"
        },MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun FilesScreen(
    onEntry:(Long)->Unit,
    onPhotos:()->Unit,
    repository: FolioRepository,
    modifier: Modifier = Modifier,
    onImport: () -> Unit,
    onSaveRecording: (File, String) -> Unit,
    onOpen: (AttachmentEntity) -> Unit,
    onDelete: (AttachmentEntity) -> Unit,
) {
    val attachments by remember(repository){repository.observeAttachments()}.collectAsState(initial = emptyList())
    var filter by rememberSaveable { mutableStateOf("All") }
    var search by rememberSaveable { mutableStateOf("") }
    var period by rememberSaveable { mutableStateOf("Any time") }
    val bundles by remember(repository) { repository.searchBundles("") }.collectAsState(emptyList())
    val tags by remember(repository) { repository.dao.allTags() }.collectAsState(emptyList())
    val assigned by remember(repository) { repository.dao.assignments() }.collectAsState(emptyList())
    var tagId by rememberSaveable { mutableStateOf<Long?>(null) }
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var replace by remember { mutableStateOf<AttachmentEntity?>(null) }
    val relink=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val old=replace
        replace=null
        if(uri!=null && old!=null) scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val info=withContext(Dispatchers.IO) { readAttachmentDetails(context.contentResolver,uri) }
                require(info.second <= 512L*1024*1024 && attachments.filter { it.id!=old.id }.sumOf { it.sizeBytes }+info.second<=1024L*1024*1024)
                repository.dao.relink(old.id,uri.toString(),info.first,info.second,context.contentResolver.getType(uri)?:"application/octet-stream")
            }.onFailure { android.widget.Toast.makeText(context,"Unable to relink this file",0).show() }
        }
    }
    val names=remember(bundles){bundles.associate{it.id to it.title}}
    val tagged=remember(tagId,assigned){assigned.filter{it.tagId==tagId}.mapTo(hashSetOf()){it.entryId}}
    val filtered = remember(attachments,tagId,tagged,names,period,search,filter){
        val cutoff=java.time.LocalDate.now().minusDays(when(period){"Today"->0L;"Week"->6L;else->999999L})
        attachments.filter { attachment ->
        if (tagId!=null && attachment.entryId !in tagged) return@filter false
        val source=names[attachment.sourceBundleId]?:"Home"
        if (!attachment.name.contains(search,true) && !source.contains(search,true)) return@filter false
        if (period!="Any time" && dayOf(attachment.addedAt) < cutoff) return@filter false
        when (filter) {
            "Images" -> attachment.mimeType.startsWith("image/")
            "Audio" -> attachment.mimeType.startsWith("audio/")
            "Video" -> attachment.mimeType.startsWith("video/")
            "Documents" -> !attachment.mimeType.startsWith("image/") &&
                !attachment.mimeType.startsWith("audio/") &&
                !attachment.mimeType.startsWith("video/")
            else -> true
        }
    }}
    var filters by rememberSaveable { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var recording by rememberSaveable { mutableStateOf(false) }
    val shown=PageVisible.current
    LaunchedEffect(shown){if(!shown){recording=false;importing=false}}
    val links=if(filter=="Links"){
        val entries by remember(repository){repository.searchEntries("")}.collectAsState(emptyList())
        androidx.compose.runtime.produceState<List<Pair<EntryEntity,String>>>(emptyList(),entries,search,period,tagId,tagged,names) {
            value=withContext(Dispatchers.Default){
                val cutoff=java.time.LocalDate.now().minusDays(when(period){"Today"->0L;"Week"->6L;else->999999L})
                entries.filter { e -> e.type==EntryTypes.NOTE && dayOf(e.updatedAt)>=cutoff && (tagId==null || e.id in tagged) }
                    .flatMap { e -> noteLinks(e.body).map { link -> e to link } }
                    .filter { (e,link) -> link.contains(search,true) || e.title.contains(search,true) || names[e.bundleId]?.contains(search,true)==true }
            }
        }.value
    }else emptyList()
    androidx.compose.foundation.lazy.LazyColumn(modifier.fillMaxSize().padding(horizontal=20.dp),contentPadding=PaddingValues(bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+98.dp)){
        item("media"){Column(Modifier.fillMaxWidth()){
        if(recording){
            val container=androidx.compose.ui.layout.LocalPinnableContainer.current
            DisposableEffect(container){val pin=container?.pin();onDispose{pin?.release()}}
        }
        Row(Modifier.fillMaxWidth().padding(vertical=18.dp),verticalAlignment=Alignment.CenterVertically){
            Text("Media",Modifier.weight(1f),fontWeight=FontWeight.SemiBold,fontSize=26.sp)
            Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface).pressClick{filters=!filters}.semantics{contentDescription="Media filters"}.padding(12.dp)){Mark("Settings")}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Box{
                PressButton(onClick={importing=true},shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.surface,contentColor=MaterialTheme.colorScheme.onSurface)){
                    Mark("Import");Spacer(Modifier.width(7.dp));Text("Import",fontWeight=FontWeight.SemiBold)
                }
                DropdownMenu(expanded=importing,onDismissRequest={importing=false}){
                    PressDropdownMenuItem(text={Text("Photos and videos")},onClick={importing=false;onPhotos()})
                    PressDropdownMenuItem(text={Text("Browse files")},onClick={importing=false;onImport()})
                    PressDropdownMenuItem(text={Text("Paste image")},onClick={importing=false;scope.launch{if(pasteFile(context,repository,null,null)!=null){filter="All";period="Any time";tagId=null;search=""}}})
                }
            }
            PressButton(onClick={recording=!recording},shape=RoundedCornerShape(16.dp)){
                Mark("Record",MaterialTheme.colorScheme.onPrimary);Spacer(Modifier.width(6.dp));Text(if(recording)"Close" else "Record",fontWeight=FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(18.dp))
        if(recording) VoiceRecorderCard(onSave={file,name->onSaveRecording(file,name);recording=false})
        androidx.compose.material3.TextField(search,{search=it},Modifier.touchFeedback().fillMaxWidth(),placeholder={Text("Search files")},singleLine=true,shape=RoundedCornerShape(18.dp),colors=androidx.compose.material3.TextFieldDefaults.colors(unfocusedIndicatorColor=Color.Transparent,focusedIndicatorColor=Color.Transparent))
        Spacer(Modifier.height(14.dp))
        if(filters || filter!="All" || tagId!=null || period!="Any time"){
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("All", "Images", "Audio", "Video", "Documents","Links").forEach { type ->
                PressFilterChip(
                    selected = filter == type,
                    onClick = { filter = type },
                    label = { Text(type) },
                )
            }
        }
        Text("Backup limits · 512 MB per file, 1 GB total media", fontSize = 12.sp)
        Choices(listOf("Any time", "Today", "Week"), period) { period = it }
        if(tags.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            val usedTags=remember(assigned,attachments){
                val ids=attachments.mapNotNullTo(hashSetOf()){it.entryId}
                assigned.filter{it.entryId in ids}.mapTo(hashSetOf()){it.tagId}
            }
            tags.filter { t -> filter=="Links" || t.id in usedTags }.forEach { tag ->
                PressFilterChip(selected=tag.id==tagId,onClick={tagId=if(tagId==tag.id)null else tag.id},label={Text(tag.name)})
            }
            if(tagId!=null) PressTextButton(onClick={tagId=null}) { Text("Clear") }
        }
        if(filter!="All" || period!="Any time" || tagId!=null) PressTextButton(onClick={filter="All";period="Any time";tagId=null;filters=false}){Text("Clear filters")}
        }
        if(filter=="Links") {
            SectionHeading(title="Links in notes",trailing=links.size.toString())
            Text("Dates follow the last note edit.",fontSize=12.sp)
            if(links.isEmpty()) Text("Save a web address in a note to see it here.",Modifier.padding(vertical=16.dp))
        }else if(filtered.isEmpty()){
            Text(if(attachments.isEmpty()) "Import a file, paste an image or record your first voice note." else "No matching files",fontSize=15.sp)
        }else if(filters)Text(formatBytes(attachments.sumOf{it.sizeBytes}))
        }}
        if(filter=="Links"){
            itemsIndexed(links) { _,(entry,url) ->
                Surface(modifier=Modifier.padding(vertical=5.dp).fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(14.dp)) {
                        Text(Uri.parse(url).host.orEmpty(),fontWeight=FontWeight.SemiBold)
                        Text(url,Modifier.pressClick {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }
                                .onFailure { android.widget.Toast.makeText(context,"No browser available",0).show() }
                        }.padding(vertical=10.dp),color=MaterialTheme.colorScheme.primary,maxLines=3)
                        PressTextButton(onClick={onEntry(entry.id)}) { Text("Open note · "+entry.title,maxLines=2) }
                    }
                }
            }
        } else {
            itemsIndexed(filtered,key={_,file->file.id}) { _,attachment ->Column {
                FileRow(
                    attachment = attachment,
                    relink = { replace=attachment; relink.launch(arrayOf("*/*")) },
                    onOpen = { onOpen(attachment) },
                    onDelete = { onDelete(attachment) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        }
        item{Spacer(Modifier.height(24.dp))}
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
                    fontWeight = FontWeight.SemiBold,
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
                    PressOutlinedButton(
                        onClick = {
                            val current = recorder ?: return@PressOutlinedButton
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
                    PressButton(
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
                PressTextButton(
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
                OutlinedTextField(shape=RoundedCornerShape(24.dp),
                    value = recordingName,
                    onValueChange = { recordingName = it },
                    modifier = Modifier.fillMaxWidth().touchFeedback(),
                    label = { Text("Recording name") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PressOutlinedButton(
                        enabled = !previewing,
                        onClick = {
                            val file = recordingFile ?: return@PressOutlinedButton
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
                    PressButton(
                        enabled = recordingName.isNotBlank(),
                        onClick = {
                            val file = recordingFile ?: return@PressButton
                            playback?.release()
                            playback = null
                            previewing = false
                            onSave(file, recordingName.trim())
                            recordingFile = null
                        },
                    ) {
                        Text("Save to Files")
                    }
                    PressTextButton(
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
    relink:()->Unit,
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
                .pressClick(onClick = onOpen)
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
                PressTextButton(onClick = { menuOpen = true }) {
                    Mark("More")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    PressDropdownMenuItem(
                        text = { Text("Open") },
                        onClick = {
                            menuOpen = false
                            onOpen()
                        },
                    )
                    PressDropdownMenuItem(text={Text("Relink file")},onClick={menuOpen=false;relink()})
                    PressDropdownMenuItem(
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
    val trackers by remember(repository){repository.observeTrackers()}.collectAsState(initial = emptyList())
    val source=(LocalContext.current as? Activity)?.intent?.getLongExtra("metric",0L)?:0L
    val state=androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(source,trackers.map{it.id}){
        val index=trackers.indexOfFirst{it.id==source}
        if(index>=0)state.scrollToItem(index+1)
    }
    var addTracker by remember { mutableStateOf(false) }

    androidx.compose.foundation.lazy.LazyColumn(modifier.fillMaxSize().padding(horizontal=20.dp),state=state,contentPadding=PaddingValues(bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+98.dp)) {
        item("insights"){Column {
        Text("Insights",Modifier.padding(top=18.dp,bottom=14.dp),fontSize=26.sp,fontWeight=FontWeight.SemiBold)
        if (option("showProductivity", "off").value == "on") Productivity(repository)
        SectionHeading(
            title = "Trackers",
            trailing = "${trackers.size} tracked",
        )
        Spacer(Modifier.height(10.dp))
        PressButton(
            onClick = { addTracker = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text("Create tracker")
        }
        Spacer(Modifier.height(12.dp))
        if (trackers.isEmpty()) {
            Text("Create a tracker to start recording progress.",Modifier.padding(12.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        }}
        itemsIndexed(trackers,key={_,tracker->tracker.id}) { _,tracker -> Column {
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
        item{Spacer(Modifier.height(24.dp))}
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
    val logs by remember(tracker.id){repository.observeTrackerLogs(tracker.id)}.collectAsState(initial = emptyList())
    var showLogDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val total = daily(tracker.kind, logs)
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
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${tracker.kind.replaceFirstChar { it.uppercase() }} · ${tracker.unit.ifBlank { "count" }}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                PressTextButton(onClick = { showDeleteDialog = true }) {
                    Text("Delete", color = Color(0xFFB3261E), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "Summary  ${"%.1f".format(Locale.getDefault(), total)} ${tracker.unit}",
                color = MaterialTheme.colorScheme.onSurface,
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
            Trends(tracker, logs, repository)
            PressOutlinedButton(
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
                PressTextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) {
                    Text("Delete", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                PressTextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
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
    val validGoal = goal.isBlank() || goal.toDoubleOrNull()?.let { it > 0 && it.isFinite() } == true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New tracker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(modifier=Modifier.touchFeedback(),shape=RoundedCornerShape(24.dp),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
                Box {
                    PressOutlinedButton(onClick = { kindMenu = true }) {
                        Text("Type: ${kind.replaceFirstChar { it.uppercase() }}")
                    }
                    DropdownMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
                        listOf("boolean", "counter", "duration", "number", "status", "rating", "percentage")
                            .forEach { option ->
                                PressDropdownMenuItem(
                                    text = { Text(option.replaceFirstChar { it.uppercase() }) },
                                    onClick = {
                                        kind = option
                                        kindMenu = false
                                    },
                                )
                            }
                    }
                }
                OutlinedTextField(modifier=Modifier.touchFeedback(),shape=RoundedCornerShape(24.dp),
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (minutes, episodes...)") },
                    singleLine = true,
                )
                OutlinedTextField(modifier=Modifier.touchFeedback(),shape=RoundedCornerShape(24.dp),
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
            PressTextButton(
                enabled = name.isNotBlank() && validGoal,
                onClick = { onCreate(name.trim(), kind, unit.trim(), goal.toDoubleOrNull() ?: 0.0) },
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            PressTextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun LogTrackerValueDialog(
    tracker: TrackerEntity,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    initial: String? = null,
) {
    var value by remember { mutableStateOf(initial ?: if (tracker.kind == "boolean") "1" else "") }
    val parsed = value.toDoubleOrNull()?.takeIf { it.isFinite() && kotlin.math.abs(it) < 1e20 && when (tracker.kind) {
        "percentage" -> it in 0.0..100.0
        "rating" -> it in 0.0..5.0
        "duration", "counter" -> it >= 0
        else -> true
    } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log ${tracker.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tracker.kind == "boolean") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PressFilterChip(
                            selected = value == "1",
                            onClick = { value = "1" },
                            label = { Text("Done") },
                        )
                        PressFilterChip(
                            selected = value == "0",
                            onClick = { value = "0" },
                            label = { Text("Not done") },
                        )
                    }
                } else if (tracker.kind == "status") {
                    val states = listOf("Planned", "Active", "Complete")
                    Choices(states, states.getOrNull(parsed?.toInt() ?: -1).orEmpty()) { value = states.indexOf(it).toString() }
                } else {
                    if (tracker.kind == "rating") Text("Rating from 0 to 5")
                    if (tracker.kind == "percentage") Text("Progress from 0 to 100")
                    OutlinedTextField(modifier=Modifier.touchFeedback(),shape=RoundedCornerShape(24.dp),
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
            PressTextButton(
                enabled = parsed != null,
                onClick = { parsed?.let(onSave) },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            PressTextButton(onClick = onDismiss) { Text("Cancel") }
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

// Preferences shared across the dashboard, settings and tracker cards.
@Composable
private fun option(name: String, fallback: String): androidx.compose.runtime.MutableState<String> {
    val prefs = LocalContext.current.getSharedPreferences("folio_preferences", 0)
    val state=remember(prefs,name,fallback){ mutableStateOf(prefs.getString(name,fallback)?:fallback) }
    DisposableEffect(prefs,name,fallback) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p,k ->
            if(k==name || k==null)state.value=p.getString(name,fallback)?:fallback
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // Settings observers do not need to launch a coroutine or write during navigation.
    return remember(prefs,name,fallback) {
        object : androidx.compose.runtime.MutableState<String> by state {
            override var value:String
                get()=state.value
                set(newValue){
                    if(newValue!=state.value){
                        state.value=newValue
                        prefs.edit().putString(name,newValue).apply()
                    }
                }
            override fun component2():(String)->Unit = {value=it}
        }
    }
}

@Composable
private fun Choices(values: List<String>, current: String, choose: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEach { v -> PressFilterChip(shape=CircleShape,selected = current == v, onClick = { choose(v) }, label = { Text(v) }) }
    }
}

@Composable
private fun DashboardControls(page:Int) {
    var font by option("face", "Rubik")
    var heat by option("heat", "#397C61")
    var picking by remember { mutableStateOf(false) }

    Spacer(Modifier.height(14.dp))
    if(page==1){
    var motion by option("motion","Smooth")
    Text("Motion",fontWeight=FontWeight.SemiBold)
    Choices(listOf("Smooth","Quick","Reduced"),motion) { motion=it }
    Text(when(motion) {
        "Quick" -> "Short transitions and lighter movement."
        "Reduced" -> "Skip page slides, chart reveals and press effects."
        else -> "Gentle movement between screens and lists."
    },fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(14.dp))
    Text("Typeface", fontWeight = FontWeight.SemiBold)
    Choices(listOf("Rubik", "DM Sans", "Apple Style", "System"), font) { font = it }
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment=Alignment.CenterVertically){
        Text("Turn off animations",Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
        androidx.compose.material3.Switch(modifier=Modifier.touchFeedback(),checked=motion=="Reduced",onCheckedChange={motion=if(it)"Reduced" else "Smooth"})
    }
    (LocalContext.current as? MainActivity)?.let{ TapCheckControl(it.tapCheck) }
    return
    }
    RolloverSetting()
    Text("Dashboard cards", fontWeight = FontWeight.SemiBold)
    var palette by option("palette","Balanced")
    LaunchedEffect(palette){if(palette=="Glass")palette="Balanced"}
    Choices(listOf("Solid","Balanced","Neutral","Tonal","Custom"),palette) { palette=it }
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        repeat(washes.size) { index -> Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(dashboardTone(index))) }
    }
    if(palette=="Custom") {
        listOf("Featured","Activity","Today","Recent notes","Heatmap","Recent canvases").forEachIndexed { i,name ->
            val default="#%06X".format(washes[i].toArgb() and 0xffffff)
            var shade by option("wash$i",default)
            var show by remember { mutableStateOf(false) }
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { ColorSettingRow(name,shade) { show=true } }
                PressTextButton(onClick={shade=default}) { Text("Reset") }
            }
            if(show) FolioColorPicker(shade,{show=false}) { shade=it;show=false }
        }
    }
    Text("Accent emphasises actions. Very light or dark colours adjust for readability.",fontSize=12.sp)
    Spacer(Modifier.height(16.dp))
    Text("Dashboard", fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
    var layout by option("homeLayout","Pairs")
    var order by option("homeOrder","")
    val cards=orderedCards(order)
    Choices(listOf("Pairs","Full width"), layout) { layout=it }
    Text("Use the arrows to change the order on Home. Productivity stays above the cards.",fontSize=13.sp)
    (cards+"Productivity").forEachIndexed { i,label -> androidx.compose.runtime.key(label) {
        var state by option("show"+label,cardDefault(label))
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),fontSize=15.sp)
            if(i<cards.size) listOf(-1,1).forEach { step ->
                val action=if(step<0)"up" else "down"
                PressTextButton(
                    onClick={ order=cards.toMutableList().apply { java.util.Collections.swap(this,i,i+step) }.joinToString("|") },
                    enabled=i+step in cards.indices,
                    modifier=Modifier.size(46.dp).semantics { contentDescription="Move $label $action" },
                    contentPadding=androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Text(if(step<0)"↑" else "↓",fontSize=20.sp) }
            }
            androidx.compose.material3.Switch(checked=state=="on",onCheckedChange={state=if(it)"on" else "off"},
                modifier=Modifier.touchFeedback().semantics { contentDescription="Show $label" })
        }
    } }
    PressTextButton(onClick={layout="Pairs";order=""}) { Text("Reset order and width") }
    var includeNotes by option("includeNotes","off")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Count new notes in activity",Modifier.weight(1f))
        androidx.compose.material3.Switch(modifier=Modifier.touchFeedback(),checked=includeNotes=="on",onCheckedChange={ includeNotes=if(it) "on" else "off" })
    }
    PressTextButton(onClick={heat="#397C61"}) { Text("Reset heatmap colour") }
    PressTextButton(onClick={ heat="#397C61";font="Rubik";palette="Balanced" }) { Text("Reset dashboard style") }
    ColorSettingRow("Heatmap colour", heat) { picking = true }
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("Less",fontSize=12.sp)
        (0..5).forEach { level ->
            Box(Modifier.padding(3.dp).size(18.dp).clip(RoundedCornerShape(4.dp)).background(
                heatColor(MaterialTheme.colorScheme.outlineVariant,safeColor(heat),level,5)))
        }
        Text("More",fontSize=12.sp)
    }
    if (picking) FolioColorPicker(heat, { picking = false }) { heat = it; picking = false }
    CoverControl(false)
}

internal fun dayOf(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

@Composable
private fun CalendarFilter(selected: java.time.LocalDate?, choose: (java.time.LocalDate?) -> Unit) {
    val context = LocalContext.current
    var week by remember { mutableStateOf(java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        PressTextButton(onClick = { week = week.minusWeeks(1) }) { Text("‹", fontSize = 22.sp) }
        PressTextButton(modifier = Modifier.weight(1f), onClick = {
            val d = selected ?: week
            DatePickerDialog(context, { _, y, m, day ->
                val date = java.time.LocalDate.of(y, m + 1, day)
                week = date.with(java.time.DayOfWeek.MONDAY)
                choose(date)
            }, d.year, d.monthValue - 1, d.dayOfMonth).show()
        }) { Text(week.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy"))) }
        PressTextButton(onClick = { week = week.plusWeeks(1) }) { Text("›", fontSize = 22.sp) }
        PressTextButton(onClick = { choose(null) }) { Text("All") }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(7) { offset ->
            val d = week.plusDays(offset.toLong())
            val selectedDay = selected == d
            Text(d.format(java.time.format.DateTimeFormatter.ofPattern("EEEEE\nd")),
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (selectedDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                    .pressClick { choose(if (selectedDay) null else d) }.padding(vertical = 9.dp),
                textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                color = if (selectedDay) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun StatusSettings(repo: FolioRepository, bundle: BundleEntity, tags: List<TagEntity>) {
    val scope = rememberCoroutineScope()
    var start by remember(bundle.id, bundle.workflowTagId) { mutableStateOf(bundle.workflowTagId) }
    var end by remember(bundle.id, bundle.completionTagId) { mutableStateOf(bundle.completionTagId) }
    Text("Task workflow", fontWeight = FontWeight.SemiBold)
    Text("Open status", fontSize = 12.sp)
    Choices(tags.map { it.name }, tags.find { it.id == start }?.name.orEmpty()) { n -> start = tags.first { it.name == n }.id }
    Text("Completed status", fontSize = 12.sp)
    Choices(tags.map { it.name }, tags.find { it.id == end }?.name.orEmpty()) { n -> end = tags.first { it.name == n }.id }
    Row {
        PressTextButton(enabled = start != end && tags.any { it.id == start } && tags.any { it.id == end },
            onClick = { scope.launch { repo.dao.configure(bundle.id, start, end) } }) { Text("Apply rule") }
        PressTextButton(onClick = { scope.launch { repo.dao.configure(bundle.id, null, null) }; start = null; end = null }) { Text("Disable") }
    }
}

internal fun boundedImage(context: Context, uri: String, edge: Int): android.graphics.Bitmap? = runCatching {
    val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true; inSampleSize=1 }
    fun decode() = context.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use {
        android.graphics.BitmapFactory.decodeStream(it, null, options)
    }
    decode()
    if (options.outWidth < 1 || options.outHeight < 1) return@runCatching null
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > edge) options.inSampleSize *= 2
    options.inJustDecodeBounds = false
    decode()
}.getOrNull()

@Composable
private fun Photo(uri: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { boundedImage(context, uri, 1024) }
    }
    bitmap?.let {
        androidx.compose.foundation.Image(it.asImageBitmap(), "Photo", modifier,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit)
    }
}

internal fun daily(kind: String, logs: List<TrackerLogEntity>): Double = when (kind) {
    "rating" -> if (logs.isEmpty()) 0.0 else logs.map { it.value }.average()
    "status", "boolean", "percentage" -> logs.maxByOrNull { it.loggedAt }?.value ?: 0.0
    else -> logs.sumOf { it.value }
}

@Composable
private fun Productivity(repository: FolioRepository) {
    val trackers by remember(repository) { repository.observeTrackers() }.collectAsState(emptyList())
    val logs by remember(repository) { repository.dao.allLogs() }.collectAsState(emptyList())
    val today = java.time.LocalDate.now()
    var sum = 0.0
    var total = 0
    val lines = mutableListOf<String>()
    trackers.filter { it.goal > 0 }.forEach { t ->
        val weight = option("weight" + t.id, "0").value.toIntOrNull()?.coerceIn(0, 5) ?: 0
        if (weight > 0) {
            val value = daily(t.kind, logs.filter { it.trackerId == t.id && dayOf(it.loggedAt) == today })
            total += weight
            sum += weight * (value / t.goal).coerceIn(0.0, 1.0)
            lines.add(t.name + "   " + "%.1f".format(value) + " / " + t.goal + "   ×" + weight)
        }
    }
    Surface(Modifier.fillMaxWidth().padding(vertical = 8.dp).touchFeedback(), shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(16.dp)) {
            Text("Productivity today", fontWeight = FontWeight.SemiBold)
            if (total == 0) Text("Choose a weight for a tracker with a daily goal in Insights.", fontSize = 13.sp)
            else {
                Text("%.0f%%".format(100 * sum / total), fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                androidx.compose.material3.LinearProgressIndicator(progress = { (sum / total).toFloat() }, modifier = Modifier.fillMaxWidth())
                lines.forEach { Text(it, fontSize = 13.sp) }
                Text("Weighted average of daily goals, each capped at 100%.", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Trends(tracker: TrackerEntity, logs: List<TrackerLogEntity>, repository: FolioRepository) {
    var range by option("range" + tracker.id, "7")
    var style by option("graph" + tracker.id, "Bars")
    var color by option("chart" + tracker.id, "")
    var pick by remember { mutableStateOf(false) }
    var selected by remember(range, tracker.id) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val n = range.toIntOrNull()?.coerceIn(1, 84) ?: 7
    val days = (n - 1 downTo 0).map { java.time.LocalDate.now().minusDays(it.toLong()) }
    val groups = remember(logs){logs.groupBy { dayOf(it.loggedAt) }}
    val raw = days.map { d -> groups[d]?.let { daily(tracker.kind, it).toFloat() } }
    val positive = raw.map { (it ?: 0f).coerceAtLeast(0f) }
    val sum = positive.sum()
    val split = positive.runningFold(0f) { acc, x -> acc + x }
    val additive = tracker.kind in listOf("number","counter","duration")
    val available = listOf("Bars", "Line", "Area", "Dots", "Heatmap", "Timeline", "Horizontal", "Ring") +
        (if (sum > 0 && raw.filterNotNull().none { it < 0 }) listOf("Pie","Donut","Treemap","Radar") else emptyList()) +
        (if (additive && days.all { d -> groups[d].orEmpty().none { it.value < 0 } }) listOf("Stacked") else emptyList()) +
        (if (tracker.goal > 0 && additive) listOf("Burndown") else emptyList())
    LaunchedEffect(available) { if (style !in available) style = "Bars" }
    val values = if (style == "Burndown") days.indices.map { i ->
        (tracker.goal*n - raw.take(i+1).filterNotNull().sum()).coerceAtLeast(0.0).toFloat()
    } else raw
    val high = maxOf(0f, values.filterNotNull().maxOrNull() ?: 0f)
    val low = minOf(0f, values.filterNotNull().minOrNull() ?: 0f)
    val span = (high - low).takeIf { it > 0 } ?: 1f
    val accent = if (style == "Heatmap") safeColor(option("heat","#397C61").value) else if (color.isBlank()) MaterialTheme.colorScheme.primary else safeColor(color)
    val chartPaper = MaterialTheme.colorScheme.surface
    val rule = MaterialTheme.colorScheme.outlineVariant
    Choices(listOf("7", "28", "84"), range) { range = it }
    Choices(available, style) { style = it }
    val index = selected ?: values.indexOfLast { it != null }.takeIf { it >= 0 } ?: n - 1
    val current = days[index]
    val height = if (style == "Horizontal") maxOf(140, n * 16) else 154
    Canvas(Modifier.fillMaxWidth().height(height.dp).touchFeedback().pointerInput(n, style, index, split) {
        detectTapGestures { p ->
            selected = when (style) {
                "Heatmap" -> (p.y * 7 / size.height).toInt() * (n / 7) + (p.x * (n / 7) / size.width).toInt()
                "Horizontal" -> (p.y * n / size.height).toInt()
                "Ring" -> (index + 1) % n
                "Pie","Donut","Radar","Treemap" -> {
                    val angle = kotlin.math.atan2(p.x-size.width/2f,size.height/2f-p.y)
                    val turn = (angle/(2*Math.PI)+1.0)%1.0
                    if (style == "Radar") ((turn*n+0.5).toInt()%n)
                    else {
                        val share = if (style == "Treemap") p.x/size.width.toDouble() else turn
                        (split.indexOfFirst { it > share * sum } - 1).coerceAtLeast(0)
                    }
                }
                else -> (p.x * n / size.width).toInt()
            }.coerceIn(0, n - 1)
        }
    }.padding(vertical = 6.dp)) {
        val w = size.width / n
        val h = size.height
        fun y(v: Float) = h * (1 - (v - low) / span)
        val baseline = y(0f)
        if (style in listOf("Pie","Donut","Treemap","Radar") && sum > 0f) {
            val radius = minOf(size.width, h)*0.42f
            positive.forEachIndexed { i, value ->
                val shade = accent.copy(alpha = if (i == index) 1f else 0.26f + 0.11f * ((i*3)%6))
                val part = value / sum
                when (style) {
                    "Treemap" -> drawRect(shade, Offset(size.width*split[i]/sum, 0f),
                        androidx.compose.ui.geometry.Size(size.width*part, h))
                    "Radar" -> {
                        fun point(j: Int, fraction: Float): Offset {
                            val angle = 2*Math.PI*j/n
                            return center + Offset(kotlin.math.sin(angle).toFloat(), -kotlin.math.cos(angle).toFloat()) * (radius*fraction)
                        }
                        drawLine(rule,center,point(i,1f),1f)
                        if (raw[i] != null) {
                            val p = point(i,value/high)
                            drawCircle(accent, if (i==index) 8f else 4f,p)
                            val prev = (i+n-1)%n
                            if (raw[prev] != null) drawLine(accent,p,point(prev,positive[prev]/high),3f)
                        }
                    }
                    else -> drawArc(shade, -90f + 360f*split[i]/sum,360f*part,true,
                        center - Offset(radius,radius), androidx.compose.ui.geometry.Size(radius*2,radius*2))
                }
            }
            if (style == "Donut") drawCircle(chartPaper,radius*0.53f)
        } else if (style == "Ring") {
            val radius = minOf(size.width, h) * 0.41f
            drawCircle(rule, radius, style = Stroke(14f))
            val fraction = ((values[index] ?: 0f) / (tracker.goal.takeIf { it > 0 }?.toFloat() ?: high.coerceAtLeast(1f))).coerceIn(0f,1f)
            drawArc(accent, -90f, 360f * fraction, false, center - Offset(radius,radius),
                androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(14f))
        } else {
            if (style !in listOf("Heatmap","Horizontal")) {
                drawLine(rule, Offset(0f,baseline), Offset(size.width,baseline),2f)
                drawRect(accent.copy(alpha=0.12f), Offset(index*w,0f), androidx.compose.ui.geometry.Size(w,h))
            }
            values.forEachIndexed { i, value ->
                val x = (i + 0.5f) * w
                if (style == "Heatmap") {
                    val cols = n / 7
                    val width = size.width / cols
                    val cell = h / 7
                    drawRect(if (value == null) rule else blendColors(accent,rule,if (high==low) 1f else 0.25f + 0.75f * (value-low)/span),
                        Offset((i % cols)*width, (i / cols)*cell), androidx.compose.ui.geometry.Size(width-3f,cell-3f))
                } else if (value != null) {
                    val point = Offset(x,y(value))
                    when (style) {
                        "Horizontal" -> {
                            val rowY = (i+0.5f)*h/n
                            drawLine(accent,Offset(-low/span*size.width,rowY), Offset((value-low)/span*size.width,rowY),h/n*0.6f)
                        }
                        "Timeline" -> groups[days[i]]?.forEach { log ->
                            val time = java.time.Instant.ofEpochMilli(log.loggedAt).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
                            drawCircle(accent, 5f, Offset(x,h*time.toSecondOfDay()/86400f))
                        }
                        "Stacked" -> {
                            var running = 0f
                            groups[days[i]].orEmpty().forEachIndexed { j, log ->
                                val next = running + log.value.toFloat()
                                drawLine(accent.copy(alpha = if (j%2==0) 1f else 0.42f),Offset(x,y(running)),Offset(x,y(next)),w*0.65f)
                                running = next
                            }
                        }
                        "Bars" -> drawLine(accent,Offset(x,baseline),point,w*0.62f)
                        else -> {
                            val previous = values.getOrNull(i-1)
                            if (previous != null && style != "Dots") {
                                if (style == "Area") drawPath(Path().apply {
                                    moveTo(x-w,baseline); lineTo(x-w,y(previous)); lineTo(x,point.y); lineTo(x,baseline); close()
                                },accent.copy(alpha=0.22f))
                                drawLine(accent,Offset(x-w,y(previous)),point,4f)
                            }
                            drawCircle(accent,5f,point)
                        }
                    }
                }
            }
        }
    }
    Text("Past $range days  ·  " + when (style) {
        "Ring" -> if (tracker.goal > 0) "Share of goal" else "Share of peak (min 1)"
        "Timeline" -> "Midnight to midnight"
        "Burndown" -> "Remaining against daily goal × $n"
        "Stacked" -> "Each band is one log"
        "Pie","Donut","Treemap" -> "Share of daily values"
        "Radar" -> "Oldest day at top, clockwise"
        else -> "Tap a day to inspect"
    }, fontSize = 11.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        PressTextButton(enabled = index > 0, onClick = { selected = index-1 }) { Text("‹") }
        Text(current.toString() + "  ·  " + (values[index]?.let { "%.2f".format(it) } ?: "No logs"),
            Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        PressTextButton(enabled = index < n-1, onClick = { selected = index+1 }) { Text("›") }
    }
    var editing by remember { mutableStateOf<TrackerLogEntity?>(null) }
    groups[current].orEmpty().forEach { log ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(log.loggedAt)) + "   " + log.value, Modifier.weight(1f))
            PressTextButton(onClick = { editing = log }) { Text("Correct") }
            PressTextButton(onClick = { scope.launch { repository.deleteTrackerLog(log) } }) { Text("Delete") }
        }
    }
    editing?.let { log ->
        LogTrackerValueDialog(tracker, { editing = null }, { value ->
            scope.launch { repository.dao.editLog(log.copy(value = value)) }
            editing = null
        }, log.value.toString())
    }
    if (style=="Heatmap") {
        var heat by option("heat","#397C61")
        ColorSettingRow("Heatmap colour",heat) { pick=true }
        if (pick) FolioColorPicker(heat,{ pick=false }) { heat=it; pick=false }
    } else ColorSettingRow("Graph colour", "#%06X".format(Locale.ROOT,accent.toArgb() and 0xFFFFFF)) { pick = true }
    if(style!="Heatmap" && color.isNotEmpty()) PressTextButton(onClick={color=""}) { Text("Use app accent") }
    if (pick && style!="Heatmap") FolioColorPicker("#%06X".format(Locale.ROOT,accent.toArgb() and 0xFFFFFF), { pick = false }) { color = it; pick = false }
    if (tracker.goal > 0) {
        var weight by option("weight" + tracker.id, "0")
        Text("Productivity weight  ·  0 excludes", fontSize = 12.sp)
        Choices((0..5).map { it.toString() }, weight) { weight = it }
    }
    var datedDialog by remember { mutableStateOf(false) }
    if (datedDialog) LogTrackerValueDialog(tracker, { datedDialog = false }, { value ->
        datedDialog = false
        scope.launch {
        val stamp = current.atTime(java.time.LocalTime.now()).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.logTrackerValue(tracker.id, value, stamp)
        }
    })
    PressTextButton(onClick = { datedDialog = true }) { Text("Log on $current") }
}
@Composable
private fun MediaView(file: AttachmentEntity, dismiss: () -> Unit) {
    val ctx = LocalContext.current
    val uri = Uri.parse(file.uri)
    var page by remember { mutableStateOf(0) }
    var pages by remember { mutableStateOf(1) }
    var speed by remember { mutableStateOf("1") }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var failed by remember { mutableStateOf(false) }
    val audio = file.mimeType.startsWith("audio/")
    androidx.compose.ui.window.Dialog(onDismissRequest = dismiss) {
        Surface(shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp)) {
                Text(file.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                if (!failed) when {
                    file.mimeType.startsWith("image/") || file.mimeType == "application/pdf" -> {
                        val frame by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, page) {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    if (file.mimeType != "application/pdf") boundedImage(ctx, file.uri, 1600) to 1
                                    else ctx.contentResolver.openFileDescriptor(uri, "r")!!.use { fd ->
                                        android.graphics.pdf.PdfRenderer(fd).use { doc ->
                                            doc.openPage(page).use { pdf ->
                                                val scale = 1500f / maxOf(pdf.width, pdf.height)
                                                val bmp = android.graphics.Bitmap.createBitmap((pdf.width*scale).toInt(), (pdf.height*scale).toInt(), android.graphics.Bitmap.Config.ARGB_8888)
                                                bmp.eraseColor(android.graphics.Color.WHITE)
                                                pdf.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                bmp to doc.pageCount
                                            }
                                        }
                                    }
                                }.getOrNull()
                            }
                            value = result?.first
                            pages = result?.second ?: 1
                            failed = value == null
                        }
                        frame?.let { androidx.compose.foundation.Image(it.asImageBitmap(), file.name, Modifier.fillMaxWidth().height(370.dp)) }
                        if (pages > 1) Row(verticalAlignment = Alignment.CenterVertically) {
                            PressTextButton(enabled = page > 0, onClick = { page-- }) { Text("Prev") }
                            Text("${page+1} / $pages")
                            PressTextButton(enabled = page+1 < pages, onClick = { page++ }) { Text("Next") }
                        }
                    }
                    audio || file.mimeType.startsWith("video/") -> {
                        androidx.compose.ui.viewinterop.AndroidView(
                            modifier = Modifier.fillMaxWidth().height(if (audio) 80.dp else 260.dp),
                            factory = { c -> android.widget.VideoView(c).apply {
                                setMediaController(android.widget.MediaController(c))
                                setOnErrorListener { _,_,_ -> failed = true; true }
                                setOnPreparedListener { player = it; start() }
                                setVideoURI(uri)
                            } }, onRelease = { it.stopPlayback() })
                        Choices(listOf("0.75","1","1.25","1.5","2"),speed) { s ->
                            runCatching { player?.let { it.playbackParams = it.playbackParams.setSpeed(s.toFloat()); speed = s } }
                        }
                        Text("Tap playback for controls · speed ×$speed", fontSize = 12.sp)
                    }
                    else -> Text("Open in another app to view this file.")
                }
                if (failed) Text("Preview unavailable. Try opening this file externally.")
                Row {
                    PressTextButton(onClick = { runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,file.mimeType).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    }.onFailure { android.widget.Toast.makeText(ctx,"Could not open file",0).show() } }) { Text("Open") }
                    PressTextButton(onClick = { runCatching {
                        val share = Intent(Intent.ACTION_SEND).setType(file.mimeType).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        ctx.startActivity(Intent.createChooser(share,"Share file"))
                    } }) { Text("Share") }
                    PressTextButton(onClick = dismiss) { Text("Close") }
                }
            }
        }
    }
}


internal data class PulseEvent(val time: Long, val title: String, val entry: Long? = null)

internal fun activityDays(
    end: java.time.LocalDate, entries: List<EntryEntity>, tasks: List<ChecklistItemEntity>,
    history: List<com.foliospace.data.StatusEvent>, trackers: List<TrackerEntity>,
    logs: List<TrackerLogEntity>, includeNotes: Boolean, days: Int = 77,
): List<Pair<java.time.LocalDate, List<PulseEvent>>> {
    val items = entries.associateBy { it.id }
    val metrics = trackers.associateBy { it.id }
    val events = buildList {
        tasks.forEach { task ->
            val item = items[task.entryId] ?: return@forEach
            if (task.isComplete) task.completedAt?.let { add(PulseEvent(it, task.text + " · " + item.title, item.id)) }
        }
        history.filter { it.completed }.forEach { event ->
            items[event.entryId]?.let { add(PulseEvent(event.changedAt, "Completed · " + it.title, it.id)) }
        }
        logs.forEach { log ->
            metrics[log.trackerId]?.let { t ->
                add(PulseEvent(log.loggedAt, t.name + " · " + log.value.toString().removeSuffix(".0") + " " + t.unit))
            }
        }
        if (includeNotes) entries.filter { it.type == EntryTypes.NOTE }.forEach {
            add(PulseEvent(it.createdAt, "New note · " + it.title, it.id))
        }
    }.groupBy { dayOf(it.time) }
    return (days-1 downTo 0).map { offset ->
        val date = end.minusDays(offset.toLong())
        date to events[date].orEmpty().sortedByDescending { it.time }
    }
}

@Composable
private fun activityFeed(repository: FolioRepository, entries: List<EntryEntity>, end: java.time.LocalDate, count: Int):
    List<Pair<java.time.LocalDate, List<PulseEvent>>> {
    val startAt=remember(end,count){dayWindow(end.minusDays(count-1L)).first}
    val endAt=remember(end){dayWindow(end).second}
    val tasks by remember(repository,startAt,endAt) { repository.dao.completedBetween(startAt,endAt) }.collectAsState(emptyList())
    val history by remember(repository,startAt,endAt) { repository.dao.eventsBetween(startAt,endAt) }.collectAsState(emptyList())
    val trackers by remember(repository) { repository.observeTrackers() }.collectAsState(emptyList())
    val logs by remember(repository,startAt,endAt) { repository.dao.logsBetween(startAt,endAt) }.collectAsState(emptyList())
    val bundles by remember(repository) { repository.searchBundles("") }.collectAsState(emptyList())
    val notes by option("includeNotes","off")
    val initial=remember(end,count){ (count-1 downTo 0).map { end.minusDays(it.toLong()) to emptyList<PulseEvent>() } }
    return key(end,count) {
      androidx.compose.runtime.produceState(initial, entries, tasks, history, trackers, logs, bundles, notes) {
        value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        val visible = bundles.map { it.id }.toSet()
        activityDays(end,entries,tasks,history,trackers.filter { it.bundleId == null || it.bundleId in visible },
            logs,notes == "on",count)
        }
      }.value
    }
}

internal fun heatColor(base: Color, heat: Color, value: Int, peak: Int): Color =
    if (value <= 0) base else blendColors(heat,base,0.25f + 0.75f * value / peak.coerceAtLeast(1))

@Composable
private fun HeatCells(values: List<Int>, heat: Color, modifier: Modifier, focus: Int = -1, select: ((Int) -> Unit)? = null) {
    val cols = values.size / 7
    val peak = values.maxOrNull() ?: 1
    val ink = MaterialTheme.colorScheme.onSurface
    val empty = blendColors(ink,MaterialTheme.colorScheme.background,0.095f)
    val reveal = revealProgress()
    val shades=remember(values,empty,heat){values.map {heatColor(empty,heat,it,peak)}}
    val outlines=remember(shades,empty){shades.map {kotlin.math.abs(it.luminance()-empty.luminance())<0.07f}}
    Canvas(modifier.touchFeedback(select!=null).then(if (select == null) Modifier else Modifier.pointerInput(cols) {
        detectTapGestures { p ->
            val col = (p.x * cols / size.width).toInt().coerceIn(0,cols-1)
            val row = (p.y * 7 / size.height).toInt().coerceIn(0,6)
            select(col*7 + row)
        }
    })) {
        val w = size.width/cols
        val h = size.height/7
        val edge = minOf(w,h)*0.83f
        values.forEachIndexed { i, v ->
            val t = (reveal.value*1.7f - (i/7)*0.7f/cols).coerceIn(0f,1f)
            val side = edge*(0.65f+0.35f*t)
            val pos = Offset((i/7+0.5f)*w-side/2,(i%7+0.5f)*h-side/2)
            val radius = androidx.compose.ui.geometry.CornerRadius(side*0.23f)
            val shade = shades[i]
            drawRoundRect(shade.copy(alpha = 0.2f+0.8f*t),pos,Size(side,side),radius)
            if (i == focus || (v>0 && outlines[i])) {
                drawRoundRect(ink.copy(alpha=if (i==focus) 1f else 0.5f),pos,Size(side,side),radius,
                    style = Stroke(if (i==focus) 2.dp.toPx() else 1.dp.toPx()))
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun HomeHeatmapWidget(repository: FolioRepository, entries: List<EntryEntity>,
    days: List<Pair<java.time.LocalDate, List<PulseEvent>>>, modifier: Modifier, onOpen: (Long) -> Unit) {
    val heat=readableAccent(safeColor(option("heat","#397C61").value),dashboardTone(4))
    var expanded by rememberSaveable { mutableStateOf(false) }
    val counts = remember(days){days.map { it.second.size }}
    Column(modifier.heightIn(min=144.dp).dashboardTile(4).pressClick{expanded=true}.padding(13.dp),horizontalAlignment=Alignment.CenterHorizontally){
        TileLabel("Heatmap","Dashboard")
        HeatCells(counts,heat,Modifier.widthIn(max=142.dp).fillMaxWidth().height(87.dp).padding(vertical=4.dp))
        val n=counts.count{it>0}
        Text(if(n==1)"1 active day" else "$n active days",fontSize=12.sp,lineHeight=16.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (expanded) {
        var page by remember { mutableStateOf(0) }
        var mode by remember { mutableStateOf("11 weeks") }
        val calendar=mode=="Month"
        val today=days.last().first
        val month=java.time.YearMonth.from(today).minusMonths(page.toLong())
        val end=if(calendar) month.atEndOfMonth() else today.minusDays(77L*page)
        val period=if(!calendar && page==0) days else activityFeed(repository,entries,end,if(calendar) month.lengthOfMonth() else 77)
        val last=if(calendar && page==0) today.dayOfMonth-1 else period.lastIndex
        var focus by remember(page,mode,last) { mutableStateOf(last) }
        val chosen = period[focus]
        DashboardPanel({ expanded=false }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=10.dp)) {
                Text("Activity", fontSize=26.sp,fontWeight=FontWeight.SemiBold)
                Text(if(option("includeNotes","off").value=="on") "Tasks, workflow completions, tracker logs and new notes" else "Completed tasks, workflow completions and tracker logs",fontSize=13.sp)
                Choices(listOf("11 weeks","Month"),mode) { mode=it;page=0 }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    PressTextButton(onClick={page++}) { Text("Earlier") }
                    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
                    Text(if(calendar) month.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")) else period.first().first.format(fmt)+" – "+end.format(fmt),Modifier.weight(1f),textAlign=TextAlign.Center)
                    PressTextButton(enabled=page>0,onClick={page--}) { Text("Later") }
                }
                if(calendar) MonthHeatmap(period,heat,focus,last) { focus=it }
                else HeatCells(period.map { it.second.size },heat,Modifier.fillMaxWidth().height(205.dp),focus) { focus=it }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    PressTextButton(enabled=focus>0,onClick={focus--}) { Text("‹") }
                    Text(chosen.first.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy")),
                        Modifier.weight(1f),fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center)
                    PressTextButton(enabled=focus<last,onClick={focus++}) { Text("›") }
                }
                if (chosen.second.isEmpty()) Text("No activity recorded for this day.",Modifier.padding(12.dp))
                chosen.second.forEach { e ->
                    Text(java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(e.time))+"   "+e.title,
                        Modifier.fillMaxWidth().pressClick(enabled=e.entry!=null) { e.entry?.let { expanded=false; onOpen(it) } }.padding(vertical=13.dp))
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun revealProgress():androidx.compose.animation.core.Animatable<Float,androidx.compose.animation.core.AnimationVector1D> {
    val duration=motionTime(MotionTokens.chart)
    val progress=remember { androidx.compose.animation.core.Animatable(if(duration==0) 1f else 0f) }
    LaunchedEffect(duration) { progress.animateTo(1f,tween(duration)) }
    return progress
}

@Composable
private fun Modifier.pageMotion(tab:Int,depth:Int,entry:Long?,studio:Boolean):Modifier {
    val duration=motionTime(MotionTokens.navigation)
    if(duration==0)return this
    val travel=if(LocalMotion.current=="Quick") 5.dp else 10.dp
    val level=depth+if(entry==null) 0 else 1
    val previous=remember { intArrayOf(tab,level) }
    val entryDuration=motionTime(MotionTokens.entrance)
    val entrance=remember { androidx.compose.animation.core.Animatable(if(studio)0f else 1f) }
    LaunchedEffect(Unit){
        withFrameNanos{}
        entrance.animateTo(0f,tween(entryDuration,easing=androidx.compose.animation.core.LinearOutSlowInEasing))
    }
    val offset=remember(tab,level,entry,studio) {
        val direction=if(tab!=previous[0]) tab.compareTo(previous[0]) else level.compareTo(previous[1])
        androidx.compose.animation.core.Animatable(if(studio) 0f else direction.toFloat())
    }
    LaunchedEffect(offset) {
        previous[0]=tab
        previous[1]=level
        if(offset.value!=0f) offset.animateTo(0f,MotionTokens.page(duration<200))
    }
    return graphicsLayer {
        translationX=offset.value*travel.toPx()
        translationY=entrance.value*13.dp.toPx()
        scaleX=1f-entrance.value*.022f
        scaleY=scaleX
        alpha=1f-entrance.value*.24f
        // Keep navigation translation on the compositor without a full-screen alpha buffer.
    }
}

@Composable
private fun ToneSlider(kind:String, hue:Float, sat:Float, brightness:Float, value:Float,
    onValueChange:(Float)->Unit, valueRange:ClosedFloatingPointRange<Float> = 0f..1f) {
    val callback by rememberUpdatedState(onValueChange)
    val maxValue = valueRange.endInclusive
    val shades = (0..12).map { i ->
        val t=i/12f
        Color(android.graphics.Color.HSVToColor(when(kind) {
            "hue" -> floatArrayOf(360*t,1f,1f)
            "saturation" -> floatArrayOf(hue,t,brightness)
            else -> floatArrayOf(hue,sat,t)
        }))
    }
    Canvas(Modifier.fillMaxWidth().height(44.dp).touchFeedback().semantics {
        progressBarRangeInfo=androidx.compose.ui.semantics.ProgressBarRangeInfo(value,valueRange)
        setProgress { callback(it.coerceIn(valueRange));true }
    }.pointerInput(kind) {
        detectTapGestures { p -> callback((p.x/size.width).coerceIn(0f,1f)*maxValue) }
    }.pointerInput(kind) {
        detectDragGestures { change,_ ->
            callback((change.position.x/size.width).coerceIn(0f,1f)*maxValue)
            change.consume()
        }
    }) {
        drawRoundRect(androidx.compose.ui.graphics.Brush.horizontalGradient(shades),
            Offset(0f,center.y-7.dp.toPx()),Size(size.width,14.dp.toPx()),androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()))
        val pt=Offset(size.width*value/maxValue,center.y)
        drawCircle(Color.Black,10.dp.toPx(),pt)
        drawCircle(Color.White,9.dp.toPx(),pt)
        drawCircle(shades[(value/maxValue*12).toInt().coerceIn(0,12)],6.dp.toPx(),pt)
    }
}


internal fun readableAccent(chosen: Color, background: Color): Color {
    val base = background.luminance()
    val edge = if (base > 0.18f) Color.Black else Color.White
    for (step in 0..20) {
        val color = blendColors(edge, chosen, step/20f)
        val lum = color.luminance()
        if ((maxOf(base,lum)+0.05f)/(minOf(base,lum)+0.05f) >= 4.5f) return color
    }
    return edge
}

internal fun paperTone(bg:Color):Color = when {
    bg == Color.Black -> Color.Black
    bg.luminance()<0.18f -> blendColors(Color(0xFF313A3B),bg,0.49f)
    else -> blendColors(Color(0xFF405550),bg,0.061f)
}

private val washes = listOf(Color(0xFF66C69E),Color(0xFFA190E8),Color(0xFFFFB560),Color(0xFF80B9F2),Color(0xFF59C4B7),Color(0xFFEA8E99))

@Composable
private fun dashboardTone(index:Int):Color {
    val mode by option("palette","Balanced")
    val scheme=MaterialTheme.colorScheme
    val strength = if(scheme.background.luminance()<0.18f) 0.15f else 0.23f
    val target=when(mode) {
        "Custom" -> blendColors(safeColor(option("wash$index","#%06X".format(washes[index].toArgb() and 0xffffff)).value),scheme.surface,0.32f)
        "Solid" -> if(scheme.background.luminance()<.18f)
            listOf(0xff213e37,0xff353246,0xff45382a,0xff25394b,0xff223e41,0xff453038)[index].let{Color(it)}
            else listOf(0xffdcefe2,0xffe9e5f5,0xfff7ebd3,0xffe0ecf8,0xffd9efed,0xfff6e1e6)[index].let{Color(it)}
        "Neutral" -> scheme.surface
        "Tonal" -> blendColors(scheme.onSurface,scheme.surface,0.05f+index*0.016f)
        else -> blendColors(washes[index],scheme.surface,if(index==0) strength*1.4f else strength)
    }
    return target
}

@Composable
private fun AppearancePreview(themeMode:String,backgroundColor:String,accentColor:String,onThemeModeChange:(String)->Unit,onBackgroundColorChange:(String)->Unit,onAccentColorChange:(String)->Unit) {
    val pageColor=when(themeMode){
        "custom"->safeColor(backgroundColor)
        "oled"->Color.Black
        "dark"->Color(0xFF15191D)
        "light"->Color(0xFFF6F7F5)
        "system"->if(androidx.compose.foundation.isSystemInDarkTheme())Color(0xFF15191D) else Color(0xFFF6F7F5)
        else->MaterialTheme.colorScheme.background
    }
    val previewTone=readableAccent(safeColor(accentColor),pageColor)
    val colors=MaterialTheme.colorScheme.copy(onBackground=onFill(pageColor),primary=previewTone,onPrimary=onFill(previewTone))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(pageColor).border(1.dp,MaterialTheme.colorScheme.outlineVariant,RoundedCornerShape(20.dp)).padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Today",fontWeight=FontWeight.SemiBold,fontSize=21.sp,color=colors.onBackground)
            Text("Preview",color=colors.onBackground,fontSize=13.sp)
        }
        Text("＋ Add",Modifier.clip(RoundedCornerShape(50)).background(colors.primary).padding(horizontal=16.dp,vertical=8.dp),color=colors.onPrimary)
    }
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        PressTextButton(onClick={onBackgroundColorChange("#FFFFFF");onThemeModeChange("system")}) { Text("Reset background") }
        PressTextButton(onClick={onAccentColorChange("#6656AE")}) { Text("Reset accent") }
    }
}

@Composable
private fun LauncherControls(repository:FolioRepository) {
    val ctx=LocalContext.current
    val manager=remember(ctx){android.appwidget.AppWidgetManager.getInstance(ctx)}
    var note by option("widgetNote","")
    var tracker by option("widgetTracker","")
    var chooser by remember { mutableStateOf("") }
    val entries by remember(repository){repository.searchEntries("")}.collectAsState(emptyList())
    val trackers by remember(repository){repository.observeTrackers()}.collectAsState(emptyList())
    val notes=entries.filter { it.type==EntryTypes.NOTE }
    Spacer(Modifier.height(18.dp))
    Text("Home screen widgets",fontWeight=FontWeight.SemiBold,fontSize=21.sp)
    RolloverSetting()
    Text("Choose a widget below to change its colours or content. Hold a widget on your home screen to resize it.",fontSize=13.sp)
    var revision by remember{mutableIntStateOf(0)}
    DisposableEffect(ctx){
        val lifecycle=(ctx as MainActivity).lifecycle
        val observer=androidx.lifecycle.LifecycleEventObserver{_,event->if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME)revision++}
        lifecycle.addObserver(observer)
        onDispose{lifecycle.removeObserver(observer)}
    }
    val widgets=remember(revision){providers.flatMapIndexed{i,provider->
        manager.getAppWidgetIds(android.content.ComponentName(ctx,provider)).map{it to i}
    }}
    var chosen by remember{mutableIntStateOf(-1)}
    val names=listOf("Today","Notes","Progress","Heatmap","Productivity")
    widgets.forEachIndexed{i,(id,type)->
        val prefs=ctx.widgetPrefs(id)
        ActionRow(i,widgets.size,if(type==3)"Insights" else "Theme",names[type]+"  ·  "+id,
            prefs.getString("title","").orEmpty().ifBlank{"Colours and display"}){chosen=id}
    }
    widgets.firstOrNull{it.first==chosen}?.let{(id,type)->
        val prefs=ctx.widgetPrefs(id)
        val theme=prefs.getInt("theme",defaultSwatch[type])
        val app=ctx.getSharedPreferences("folio_preferences",0)
        var opacity by remember(id){mutableFloatStateOf(prefs.getInt("opacity",100)/100f)}
        var field by remember(id){mutableStateOf("")}
        var redraw by remember(id){mutableIntStateOf(0)}
        fun refresh(){redraw++;widgetScope.launch{refreshWidgets(ctx.applicationContext)}}
        Sheet(names[type]+" widget",{chosen=-1}){
            val defaults=mapOf("paper" to (if(type==3) -1 else widgetPapers[theme]),"text" to -1,"accent" to swatches[theme].ink)
            val colours=remember(redraw){defaults.mapValues{(k,v)->prefs.getString(k,null)?:"#%06X".format(v and 0xffffff)}}
            val heat=remember(redraw){app.getString("heat","#8F4326")!!}
            val accent=if(type==3)heat else colours.getValue("accent")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(safeColor(colours.getValue("paper")).copy(alpha=opacity)).padding(18.dp)){
                if(type==3){
                    Text("Activity",color=onFill(safeColor(colours.getValue("paper"))),fontWeight=FontWeight.SemiBold)
                    val dots=prefs.getBoolean("round",false)
                    Canvas(Modifier.fillMaxWidth().height(116.dp)){
                        val pitch=minOf(size.width/17,size.height/7)
                        val edge=pitch*.78f
                        val tint=safeColor(heat)
                        repeat(119){i->
                            val color=if(i<80 || i%5==1)onFill(safeColor(colours.getValue("paper"))).copy(alpha=.12f) else tint.copy(alpha=.35f+.16f*(i%5))
                            val pos=androidx.compose.ui.geometry.Offset((size.width-pitch*17)/2+pitch*(i/7+.11f),pitch*(i%7+.11f))
                            drawRoundRect(color,pos,androidx.compose.ui.geometry.Size(edge,edge),androidx.compose.ui.geometry.CornerRadius(edge*if(dots).5f else .20f))
                        }
                    }
                }
                else{
                    Text(names[type],color=safeColor(accent),fontWeight=FontWeight.SemiBold)
                    Text("Your daily space",fontSize=20.sp,color=safeColor(colours.getValue("text")))
                }
            }
            Text("Background opacity · "+(opacity*100).roundToInt()+"%",Modifier.padding(top=14.dp))
            Slider(value=opacity,onValueChange={opacity=it},onValueChangeFinished={
                prefs.edit().putInt("opacity",(opacity*100).roundToInt()).apply();refresh()
            })
            ColorSettingRow("Background",colours.getValue("paper")){field="paper"}
            if(type!=3)ColorSettingRow("Text",colours.getValue("text")){field="text"}
            ColorSettingRow(if(type==3)"Heatmap colour" else "Accent",accent){field=if(type==3)"heat" else "accent"}
            if(field!="")FolioColorPicker(if(field=="heat")heat else colours.getValue(field),{field=""}){hex->
                (if(field=="heat")app else prefs).edit().putString(field,hex).apply()
                field="";refresh()
            }
            if(type==3){
                Text("Cell colour is shared with the app heatmap.",fontSize=14.sp)
                Choices(listOf("Squares","Dots"),if(prefs.getBoolean("round",false))"Dots" else "Squares"){
                    prefs.edit().putBoolean("round",it=="Dots").apply();refresh()
                }
            }
            if(type==0)RolloverSetting()
            PressButton(onClick={ctx.startActivity(widgetIntent(ctx,id,"edit",dialog=true));chosen=-1}){Text("Source and title")}
            PressTextButton(onClick={
                opacity=1f; prefs.edit().remove("opacity").remove("paper").remove("text").remove("accent").apply()
                if(type==3)app.edit().putString("heat","#397C61").apply()
                refresh()
            }){Text("Reset colours")}
        }
    }
    SectionLabel("Defaults")
    PressTextButton(onClick={chooser="Note"}) { Text("Note · "+(notes.find{it.id.toString()==note}?.title ?: "Most recent"),maxLines=2) }
    PressTextButton(onClick={chooser="Tracker"}) { Text("Progress · "+(trackers.find{it.id.toString()==tracker}?.name ?: "First tracker"),maxLines=2) }
    if(android.os.Build.VERSION.SDK_INT>=26 && manager.isRequestPinAppWidgetSupported) {
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("Today" to TodayWidget::class.java,"Notes" to QuickWidget::class.java,"Progress" to ProgressWidget::class.java,"Activity" to HeatWidget::class.java,"Score" to ScoreWidget::class.java).forEach { (label,type) ->
                PressOutlinedButton(onClick={
                    if(!runCatching { manager.requestPinAppWidget(android.content.ComponentName(ctx,type),null,null) }.getOrDefault(false))
                        android.widget.Toast.makeText(ctx,"Add Folio from your launcher’s Widgets menu",0).show()
                }) { Text("＋ $label") }
            }
        }
    } else Text("Long press your home screen, choose Widgets and find Folio.")
    Text("Refresh and battery",Modifier.padding(top=12.dp),fontWeight=FontWeight.SemiBold)
    Text("Folio refreshes on changes and after reboot. Android may delay the hourly check. If updates stop, allow background battery use and enable Auto-start in your phone’s app settings.",fontSize=13.sp)
    Row(Modifier.horizontalScroll(rememberScrollState())){
        PressTextButton(onClick={
            runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+ctx.packageName))) }
        }){Text("App settings")}
        PressTextButton(onClick={
            runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
              .onFailure { android.widget.Toast.makeText(ctx,"Use Battery in your phone’s settings",0).show() }
        }){Text("Battery settings")}
        PressTextButton(onClick={widgetScope.launch{scheduleWidgets(ctx);refreshWidgets(ctx)}}){Text("Refresh now")}
    }
    if(chooser!="") {
        val isNote=chooser=="Note"
        val options=if(isNote) notes.map { it.id.toString() to it.title } else trackers.map { it.id.toString() to it.name }
        AlertDialog(onDismissRequest={chooser=""},title={Text(chooser)},text={
            androidx.compose.foundation.lazy.LazyColumn {
                val choices=listOf("" to if(isNote) "Most recent" else "First tracker")+options
                items(choices.size) { i ->
                    val (key,label)=choices[i]
                    PressTextButton(onClick={if(isNote) note=key else tracker=key; chooser=""}) { Text(label.ifBlank{"Untitled"}) }
                }
            }
        },confirmButton={PressTextButton(onClick={chooser=""}) { Text("Close") }})
    }
    Spacer(Modifier.height(16.dp))
}

internal fun noteLinks(body:String)=Regex("""https?://[^\s<>"' ]+""",RegexOption.IGNORE_CASE).findAll(body)
    .map { it.value.trimEnd('.',',',';',':','!','?',']','*','\u0060').let { u ->
        if(u.endsWith(')') && u.count{it=='('}<u.count{it==')'}) u.dropLast(1) else u
    } }.filter { !Uri.parse(it).host.isNullOrBlank() }.distinct().toList()

@Composable
private fun EntryProgress(repository:FolioRepository,entry:EntryEntity,back:()->Unit){
    val trackers by remember(repository){repository.observeTrackers()}.collectAsState(emptyList())
    var selected by option("progressFor"+entry.id,"")
    val tracker=trackers.find{it.id.toString()==selected}
    var create by remember{mutableStateOf(false)}
    var log by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(17.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Tool("Back","Back to entry",disc=false,action=back)
            Text("Link tracker",fontSize=25.sp,fontWeight=FontWeight.SemiBold)
        }
        Text(entry.title,Modifier.padding(17.dp),fontSize=17.sp)
        if(tracker!=null){
            val logs by remember(tracker.id){repository.observeTrackerLogs(tracker.id)}.collectAsState(emptyList())
            val value=daily(tracker.kind,logs.filter{dayOf(it.loggedAt)==java.time.LocalDate.now()})
            ActionRow(0,2,"Insights",tracker.name,"Today · %.1f %s".format(value,tracker.unit)){log=true}
            ActionRow(1,2,"Close","Unlink tracker","Keep all logs in Insights"){selected=""}
            if(log)LogTrackerValueDialog(tracker,{log=false},{v->scope.launch{repository.logTrackerValue(tracker.id,v)};log=false})
        }
        val others=trackers.filterNot{it==tracker}
        if(others.isNotEmpty()){
            SectionLabel("Available trackers")
            others.forEachIndexed{i,t->ActionRow(i,others.size,"Link",t.name,t.unit){selected=t.id.toString()}}
        }
        Spacer(Modifier.height(18.dp))
        PressButton(onClick={create=true}){Text("New tracker")}
        if(create)CreateTrackerDialog({create=false}){name,kind,unit,goal->
            create=false;scope.launch{selected=repository.addTracker(name,kind,unit,goal,entry.bundleId).toString()}
        }
    }
}


@Composable
private fun MonthHeatmap(days:List<Pair<java.time.LocalDate,List<PulseEvent>>>,heat:Color,focus:Int,last:Int,select:(Int)->Unit) {
    val offset=days.first().first.dayOfWeek.value-1
    val peak=days.maxOf { it.second.size }
    val scheme=MaterialTheme.colorScheme
    val empty=blendColors(scheme.onSurface,scheme.surface,0.09f)
    Row(Modifier.fillMaxWidth()) {
        java.time.DayOfWeek.values().forEach {
            Text(it.getDisplayName(java.time.format.TextStyle.SHORT,Locale.getDefault()),Modifier.weight(1f),textAlign=TextAlign.Center,fontSize=11.sp)
        }
    }
    repeat((offset+days.size+6)/7) { week ->
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { col ->
                val i=week*7+col-offset
                val area=Modifier.weight(1f).height(43.dp).padding(2.dp)
                if(i !in days.indices) Spacer(area)
                else {
                    val (date,events)=days[i]
                    val shade=heatColor(empty,heat,events.size,peak)
                    val ink=if(shade.luminance()<0.18f) Color.White else Color.Black
                    val shape=RoundedCornerShape(10.dp)
                    Box(area.clip(shape).background(shade).then(if(i==focus) Modifier.border(2.dp,ink,shape) else Modifier)
                        .semantics { contentDescription=date.toString()+", "+events.size+" activities" }
                        .pressClick(enabled=i<=last){select(i)},contentAlignment=Alignment.Center) {
                        Text((i+1).toString(),color=if(i>last) ink.copy(alpha=0.35f) else ink,fontWeight=if(events.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,fontSize=13.sp)
                    }
                }
            }
        }
    }
}

internal fun groupShape(i:Int,n:Int)=RoundedCornerShape(if(i==0)28.dp else 6.dp,if(i==0)28.dp else 6.dp,if(i==n-1)28.dp else 6.dp,if(i==n-1)28.dp else 6.dp)

private val markPaths=mutableMapOf<String,android.graphics.Path>()

@Composable
internal fun Mark(name:String,tint:Color=MaterialTheme.colorScheme.onSurface) {
    val data=when(name){
        "Private"->"M6 10V7A6 6 0 0 1 18 7V10M4 10H20V22H4ZM12 15V17"
        "Sun"->"M12 6a6 6 0 1 0 .01 0 M11 1H13V4H11Z M11 20H13V23H11Z M1 11H4V13H1Z M20 11H23V13H20Z M4 3L7 6L6 7L3 4Z M17 18L18 17L21 20L20 21Z M3 20L6 17L7 18L4 21Z M17 6L20 3L21 4L18 7Z"
        "Font"->"M3 2H21Q22 2 22 3V21Q22 22 21 22H3Q2 22 2 21V3Q2 2 3 2ZM5 19H8L9 16H15L16 19H19L13 5H11ZM10 13H14L12 8Z"
        "Home"->"M1 11L12 1L23 11L21 13L20 12V21Q20 22 19 22H14V15H10V22H5Q4 22 4 21V12L3 13Z"
        "Files"->"M6 2H12L14 4H21Q23 4 23 6V16Q23 18 21 18H7Q5 18 5 16V4Q5 2 6 2ZM7 15H21L17 9L14 13L11 10ZM1 7H3V20H19V22H3Q1 22 1 20Z"
        "PC"->"M3 4H21V16H3ZM9 20H15M12 16V20"
        "Stack"->"M1 7L12 1L23 7L12 13ZM1 12L4 10.5L12 15L20 10.5L23 12L12 18ZM1 17L4 15.5L12 20L20 15.5L23 17L12 23Z"
        "Insights"->"M2 21V13H7V21ZM10 21V3H15V21ZM18 21V9H23V21Z"
        "Settings"->"M8 2a4.6 4.6 0 1 0 .01 0M1 20V17Q1 12 10 12L9 15L10 20ZM15 10H18L18.5 12L21 11.5L23 14L21.5 16L23 18.5L21 21L18.5 20L18 22H15L14 20L12 20.5L11 18L12 16L11 13.5L13 11.5L15 12ZM17 13.7a2.5 2.5 0 1 0 .01 0"
        "Archive"->"M2 5L4 2H20L22 5V21H2ZM4 5H20L19 4H5ZM10 8V12H6L12 18L18 12H14V8Z"
        "Pin"->"M5 2H19V5H17V12L20 15V16H13L12 23L11 16H4V15L7 12V5H5Z"
        "AddCircle"->"M12 1a11 11 0 1 0 .01 0M11 7V11H7V13H11V17H13V13H17V11H13V7Z"
        "Tag"->"M2 3H15L23 12L15 21H2V16H5V19H8V16H11V13H8V10H5V13H2Z"
        "Find"->"M10 3a7 7 0 1 0 .01 0M15 15L21 21"
        "Timer"->"M12 2a10 10 0 1 0 .01 0M12 6V12L16 15"
        "Menu"->"M3 5H21M3 12H21M3 19H21"
        "Sort"->"M7 19V4M4 7L7 4L10 7M17 5V20M14 17L17 20L20 17"
        "Down"->"M7 10L12 15L17 10"
        "Up"->"M7 14L12 9L17 14"
        "Filter"->"M3 5H21M6 11H18M10 17H14M3 2L21 22"
        "Book"->"M12 6Q8 3 2 4V19Q8 18 12 21Q16 18 22 19V4Q16 3 12 6V21M17 3V11"
        "Type"->"M2 7V5H14V7M8 5V20M14 11H22M18 11V20"
        "Link"->"M9 6H7a6 6 0 0 0 0 12H9M15 6H17a6 6 0 0 1 0 12H15M7 12H17"
        "Undo"->"M2 10L6 14L10 10M6 14V8C6 1 18 1 18 8V21"
        "Redo"->"M22 10L18 14L14 10M18 14V8C18 1 6 1 6 8V21"
        "NoteAdd"->"M11 4H4V21H20V12M8 10H11M8 14H16M8 17H16M18 2V10M14 6H22"
        "Clip"->"M15 10V6A6 6 0 0 0 3 6V16Q4 24 12 21M11 14V7Q9 4 7 7V14Q7 17 9 17M14 17H22M18 13V21"
        "Bullets"->"M3 5H4M3 12H4M3 19H4M9 5H21M9 12H21M9 19H21"
        "Numbers"->"M3 4L5 3V9M3 14C4 11 8 13 5 16L3 19H6M10 5H22M10 12H22M10 19H22"
        "Strike"->"M4 5H20M12 5V9M12 15V20M3 12H21"
        "Code"->"M8 7L3 12L8 17M16 7L21 12L16 17"
        "Check"->"M3 12L9 18L21 5"
        "Close"->"M5 5L19 19M19 5L5 19"
        "Crop"->"M6 2V18H22M2 6H18V22"
        "Board"->"M2 3H7V21H2ZM10 3H15V15H10ZM18 3H23V19H18Z"

        "Import"->"M21 10L11 20Q6 24 3 19Q1 16 5 12L14 3Q18 0 20 4Q21 6 18 9L10 17Q7 19 7 15L15 7"
        "Camera"->"M3 6H7L9 3H15L17 6H21Q22 6 22 8V19Q22 20 21 20H3Q2 20 2 19V7Q2 6 3 6ZM12 9a4 4 0 1 0 .01 0"
        "Photo"->"M3 4H21V20H3ZM4 17L10 11L14 15L17 12L21 16M15 8h1"
        "Video"->"M3 5H16V19H3ZM16 10L22 6V18L16 14"
        "Record"->"M9 5a3 3 0 0 1 6 0V11a3 3 0 0 1 -6 0ZM5 10a7 7 0 0 0 14 0M12 17V22"
        "Canvas","Edit"->"M4 16L17 3L21 7L8 20L3 21ZM14 6L18 10"
        "Theme"->"M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18M12 4V20M15 6V18M18 7V17"
        "Backup"->"M3 4H21V9H3ZM5 10V21H19V10M10 13H14"
        "Dashboard"->"M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z"
        "More"->"M4 12h.5M12 12h.5M20 12h.5"
        "Next"->"M9 5L16 12L9 19"
        "Back"->"M11 4L3 12L11 20M4 12H21"
        "Checklist"->"M3 6L5 8L9 3M12 6H21M3 16L5 18L9 13M12 16H21"
        "Create"->"M4 12H20M12 4V20"
        else->"M4 3H20V21H4ZM8 8H16M8 12H16M8 16H13"
    }
    val path=remember(data){ markPaths.getOrPut(data){androidx.core.graphics.PathParser.createPathFromPathData(data).apply{fillType=android.graphics.Path.FillType.EVEN_ODD}} }
    val paint=remember(name,tint){android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
        color=tint.toArgb()
        style=if(name in solidMarks)android.graphics.Paint.Style.FILL else android.graphics.Paint.Style.STROKE
        strokeWidth=if(name=="More")4.8f else 2.45f
        strokeCap=android.graphics.Paint.Cap.ROUND
        strokeJoin=android.graphics.Paint.Join.ROUND
    }}
    Canvas(Modifier.size(23.dp)){
        val c=drawContext.canvas.nativeCanvas
        c.save()
        c.scale(size.width/24f,size.height/24f)
        c.drawPath(path,paint)
        c.restore()
    }
}

internal fun clipImage(ctx:Context):Uri? {
    val clip=ctx.getSystemService(android.content.ClipboardManager::class.java).primaryClip ?: return null
    for(i in 0 until clip.itemCount){
        val item=clip.getItemAt(i)
        val u=item.uri ?: item.intent?.data ?: item.intent?.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) ?: item.text?.toString()?.let(Uri::parse)
        if(u?.scheme=="content")return u
    }
    return null
}

private suspend fun pasteFile(ctx:Context,repo:FolioRepository,id:Long?,parent:Long?):Long? {
    return runCatching {
        val uri=requireNotNull(clipImage(ctx))
        withContext(Dispatchers.IO){
            val bitmap=requireNotNull(boundedImage(ctx,uri.toString(),2400))
            val dir=File(ctx.filesDir,"attachments").apply{mkdirs()}
            val file=File.createTempFile("paste-", ".png",dir)
            try {
                file.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
                require(repo.observeAttachments().first().sumOf{it.sizeBytes}+file.length()<=1024L*1024*1024)
                val local=FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",file)
                repo.addAttachment(AttachmentEntity(entryId=id,sourceBundleId=parent,uri=local.toString(),name=file.name,mimeType="image/png",sizeBytes=file.length()))
            } catch(e:Exception){file.delete();throw e} finally {bitmap.recycle()}
        }
    }.onFailure { android.widget.Toast.makeText(ctx,"Copy an image first or use Import",0).show() }.getOrNull()
}


private val solidMarks=setOf("Camera","Sun","Font","Home","Files","Stack","Settings","Archive","Pin","Tag","AddCircle","Insights","Board")
private fun onFill(color:Color)=if(color.luminance()>.179f)Color.Black else Color.White

@Composable
internal fun Tool(name:String,description:String,tint:Color=MaterialTheme.colorScheme.onSurface,
    disc:Boolean=true,action:()->Unit) {
    val c=MaterialTheme.colorScheme
    Box(Modifier.size(42.dp).react(name).clip(CircleShape).background(if(disc)blendColors(c.surface,c.background,.67f) else Color.Transparent)
        .semantics{contentDescription=description}.pressClick(onClick=action),contentAlignment=Alignment.Center) {
        Mark(name,tint)
    }
}

@Composable
private fun SectionLabel(s:String) {
    Text(s,Modifier.padding(start=18.dp,top=21.dp,bottom=9.dp),fontWeight=FontWeight.Medium,fontSize=16.sp)
}

@Composable
internal fun Sheet(title:String,dismiss:()->Unit,content:@Composable ColumnScope.()->Unit) {
    ModalBottomSheet(onDismissRequest=dismiss,shape=RoundedCornerShape(topStart=33.dp,topEnd=33.dp),
        containerColor=MaterialTheme.colorScheme.background,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,bottom=22.dp)){
            Text(title,Modifier.padding(start=8.dp,bottom=16.dp),fontWeight=FontWeight.SemiBold,fontSize=27.sp,lineHeight=32.sp)
            content()
        }
    }
}

@Composable
internal fun ActionRow(i:Int,n:Int,icon:String,title:String,sub:String="",onClick:()->Unit) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom=3.dp).clip(groupShape(i,n)).background(c.surface)
        .pressClick(onClick=onClick).heightIn(min=57.dp).padding(horizontal=19.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
        Mark(icon)
        Column(Modifier.weight(1f).padding(horizontal=16.dp)){
            Text(title,fontWeight=FontWeight.Medium,fontSize=16.sp,lineHeight=21.sp)
            if(sub.isNotEmpty())Text(sub,color=c.onSurfaceVariant,fontSize=14.sp,lineHeight=17.sp)
        }
        Mark("Next",c.onSurfaceVariant)
    }
}

@Composable
private fun NewKinds(onCreate:(CreateKind)->Unit) {
    CreateKind.entries.forEachIndexed { i,k ->
        ActionRow(i,CreateKind.entries.size,if(k==CreateKind.NumberedList)"Numbers" else k.label,k.label){onCreate(k)}
    }
}

@Composable
internal fun SoftField(label:String,value:String,change:(String)->Unit,i:Int=0,n:Int=1,hint:String="",multi:Boolean=false) {
    val c=MaterialTheme.colorScheme
    val style=MaterialTheme.typography.bodyLarge.copy(fontSize=if(multi)17.sp else 21.sp,
        fontWeight=FontWeight.Medium,lineHeight=if(multi)23.sp else 26.sp,color=c.onSurface)
    Column(Modifier.fillMaxWidth().padding(bottom=3.dp).clip(groupShape(i,n)).background(c.surface).padding(horizontal=22.dp,vertical=13.dp)){
        Text(label,fontSize=15.sp,fontWeight=FontWeight.Medium)
        BasicTextField(value,change,Modifier.touchFeedback().fillMaxWidth().semantics{contentDescription=label}.padding(vertical=9.dp),
            textStyle=style,singleLine=!multi,maxLines=if(multi)5 else 1,cursorBrush=SolidColor(c.primary),
            decorationBox={input->
                Box{if(value.isEmpty())Text(hint.ifEmpty{label},style=style,color=c.onSurface.copy(alpha=.42f));input()}
            })
        HorizontalDivider(color=c.outlineVariant,thickness=1.5.dp)
    }
}

@Composable
internal fun TagPill(name:String,tone:Color,active:Boolean,all:Boolean=false,action:()->Unit) {
    val c=MaterialTheme.colorScheme
    val fill=if(all)c.onSurface else tone
    val ink=if(active)onFill(fill) else if(all)c.onSurface else tagInk(tone,c.background)
    Box(Modifier.clip(CircleShape).background(if(active)fill else c.background)
        .border(2.dp,fill,CircleShape).semantics{this[androidx.compose.ui.semantics.SemanticsProperties.Selected]=active}
        .pressClick(onClick=action).heightIn(min=40.dp).padding(horizontal=17.dp,vertical=7.dp),contentAlignment=Alignment.Center){
        Text(name,color=ink,fontWeight=FontWeight.SemiBold,fontSize=15.sp,lineHeight=21.sp,maxLines=1)
    }
}

private fun tagInk(tone:Color,bg:Color):Color {
    val dark=bg.luminance()<.18f
    var ink=tone
    repeat(12) {
        val ratio=(maxOf(ink.luminance(),bg.luminance())+.05f)/(minOf(ink.luminance(),bg.luminance())+.05f)
        if(ratio>=3.1f)return ink
        ink=blendColors(if(dark)Color.White else Color.Black,ink,.1f)
    }
    return ink
}

@Composable
private fun BundlePaper(id:Long?,accent:String?,tag:String?,editing:Boolean=false,content:@Composable ()->Unit){
    val c=MaterialTheme.colorScheme
    if(id==null && !editing){content();return}
    val mode by option("bundleTheme$id","app")
    val custom by option("bundleBg$id","#F1F1F1")
    val base=when(mode){
        "oled"->Color.Black
        "dark"->Color(0xFF15191D)
        "light"->Color(0xFFF6F7F5)
        "system"->if(androidx.compose.foundation.isSystemInDarkTheme())Color(0xFF15191D) else Color(0xFFF6F7F5)
        "custom"->safeColor(custom)
        else->c.background
    }
    val target=stackTint(base,tag?.let{safeColor(it)})
    val dark=target.luminance()<.18f
    val page=target
    val primary=readableAccent(if(tag!=null)safeColor(tag) else if(accent!=null&&!accent.equals("#164C39",true))safeColor(accent) else c.primary,target)
    val ink=if(dark)Color.White else if(target.luminance()<.35f)Color.Black else if(editing)Color(0xFF303735) else Color(0xFF303935)
    val surface=if(mode=="oled" || base==Color.Black)Color(0xFF19191A) else paperTone(page)
    val ctx=LocalContext.current
    val window=(ctx as? Activity)?.window
    val original=remember(window) { window?.let{it.statusBarColor to it.navigationBarColor} }
    DisposableEffect(window){
        onDispose{ if(window!=null && original!=null) applyBars(window,original.first,original.second,Color(original.first).luminance()>=.18f) }
    }
    LaunchedEffect(window,target,dark){if(window!=null)applyBars(window,target.toArgb(),target.toArgb(),!dark)}
    val muted=blendColors(ink,page,.73f)
    val soft=surface
    MaterialTheme(colorScheme=c.copy(background=page,onBackground=ink,primary=primary,onPrimary=onFill(primary),
        surface=surface,surfaceContainer=surface,surfaceContainerHigh=surface,surfaceContainerHighest=surface,surfaceVariant=surface,
        secondary=primary,onSurface=ink,onSurfaceVariant=muted,outline=muted,outlineVariant=ink.copy(alpha=.18f),
        primaryContainer=soft,onPrimaryContainer=ink,secondaryContainer=soft,onSecondaryContainer=ink,surfaceTint=surface),
        typography=MaterialTheme.typography){
        Surface(Modifier.fillMaxSize(),color=page,contentColor=ink){ Box(Modifier.fillMaxSize().paperLight(tag!=null,page)){content()} }
    }
}

private fun applyBars(window:android.view.Window,top:Int,bottom:Int,light:Boolean){
    if(window.statusBarColor!=top)window.statusBarColor=top
    if(window.navigationBarColor!=bottom)window.navigationBarColor=bottom
    androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).apply{
        if(isAppearanceLightStatusBars!=light)isAppearanceLightStatusBars=light
        if(isAppearanceLightNavigationBars!=light)isAppearanceLightNavigationBars=light
    }
}

internal fun editedAt(time:Long):String {
    val now=System.currentTimeMillis()
    return if(now-time<60000)"Edited just now" else "Edited "+android.text.format.DateUtils.getRelativeTimeSpanString(time,now,60000)
}

@Composable
private fun LayoutPicker(current:String,change:(String)->Unit) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
        listOf("List","Grid","Board").forEachIndexed{i,name->
            val active=name==current
            val tone=if(active)c.background else c.onSurface
            Column(Modifier.weight(1f).clip(groupShape(i,3)).background(if(active)c.onSurface else c.surface)
                .pressClick{change(name)}.padding(vertical=14.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Mark(listOf("Bullets","Dashboard","Board")[i],tone)
                Text(name,Modifier.padding(top=6.dp),fontWeight=FontWeight.Medium,color=tone)
            }
        }
    }
}


internal data class Framing(val zoom:Float=1f,val x:Float=.5f,val y:Float=.5f){
    fun encode()="$zoom,$x,$y"
    companion object {
        fun read(raw:String):Framing {
            val p=raw.split(',').mapNotNull{it.toFloatOrNull()?.takeIf(Float::isFinite)}
            return if(p.size!=3) Framing() else Framing(p[0].coerceIn(1f,5f),p[1].coerceIn(0f,1f),p[2].coerceIn(0f,1f))
        }
    }
    fun pan(w:Float,h:Float,iw:Int,ih:Int,dx:Float,dy:Float,factor:Float):Framing {
        val z=(zoom*factor).coerceIn(1f,5f)
        val scale=maxOf(w/iw,h/ih)
        fun shift(value:Float,extent:Float,view:Float,delta:Float):Float{
            val overflow=extent*scale*z-view
            if(overflow<.5f)return .5f
            return (((value*(extent*scale*zoom-view)+view/2)*z/zoom-view/2-delta)/overflow).coerceIn(0f,1f)
        }
        return Framing(z,shift(x,iw.toFloat(),w,dx),shift(y,ih.toFloat(),h,dy))
    }
}

// Keep only the last decoded cover for returns to Home and live reframing.
private val coverCache=android.util.LruCache<String,android.graphics.Bitmap>(1)

@Composable
private fun CoverImage(uri:String,frame:Framing,modifier:Modifier,update:((Framing)->Unit)?=null,loaded:((Boolean)->Unit)?=null) {
    val ctx=LocalContext.current
    val current by rememberUpdatedState(frame)
    val result by rememberUpdatedState(loaded)
    val bitmap by key(uri){produceState<android.graphics.Bitmap?>(coverCache.get(uri)) {
        if(value!=null){result?.invoke(true);return@produceState}
        val bmp=withContext(Dispatchers.IO){
            if(uri.isEmpty())android.graphics.BitmapFactory.decodeResource(ctx.resources,R.drawable.home_cover,
                android.graphics.BitmapFactory.Options().apply{inScaled=false})
            else if(android.os.Build.VERSION.SDK_INT>=28)runCatching{
                val src=android.graphics.ImageDecoder.createSource(ctx.contentResolver,Uri.parse(uri))
                android.graphics.ImageDecoder.decodeBitmap(src){decoder,info,_->
                    val edge=maxOf(info.size.width,info.size.height)
                    if(edge>1800)decoder.setTargetSize(maxOf(1,info.size.width*1800/edge),maxOf(1,info.size.height*1800/edge))
                    decoder.allocator=android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull() else boundedImage(ctx,uri,1800)
        }
        if(bmp!=null){bmp.prepareToDraw();coverCache.put(uri,bmp)}
        result?.invoke(bmp!=null)
        value=bmp
    }}
    val paint=remember{android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)}
    val bmp=bitmap
    if(bmp==null){
        Box(modifier.background(Color(0xFF283332)),contentAlignment=Alignment.Center){Mark("Photo",Color.White)}
        return
    }
    Canvas(modifier.semantics{contentDescription="Cover photo"}.clip(androidx.compose.ui.graphics.RectangleShape).then(if(update==null)Modifier else Modifier.pointerInput(bmp){
        detectTransformGestures{_,pan,scale,_->update(current.pan(size.width.toFloat(),size.height.toFloat(),bmp.width,bmp.height,pan.x,pan.y,scale))}
    })){
        val s=max(size.width/bmp.width,size.height/bmp.height)*frame.zoom
        val left=(size.width-bmp.width*s)*frame.x
        val top=(size.height-bmp.height*s)*frame.y
        drawContext.canvas.nativeCanvas.drawBitmap(bmp,null,android.graphics.RectF(left,top,left+bmp.width*s,top+bmp.height*s),paint)
    }
}

@Composable
private fun CoverControl(icon:Boolean) {
    val ctx=LocalContext.current
    val cover by option("cover","")
    val saved by option("coverFrame","")
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var raw by rememberSaveable { mutableStateOf("") }
    var ready by remember { mutableStateOf<Boolean?>(null) }
    fun crop(uri:String,frame:String){ready=null;draft=uri;raw=frame}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)runCatching{
            ctx.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            crop(uri.toString(),"")
        }.onFailure{android.widget.Toast.makeText(ctx,"Try a different image",0).show()}
    }
    if(icon)Box(Modifier.clip(CircleShape).background(Color.Black.copy(alpha=.57f))){
        Tool("Crop","Change cover",Color.White,false){crop(cover,saved)}
    } else ActionRow(0,1,"Crop","Home cover","Choose, crop or reset the photo"){crop(cover,saved)}
    draft?.let{uri->
        val frame=Framing.read(raw)
        val ratio=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceIn(260,480)-43)/314f
        Sheet("Crop cover",{draft=null}){
            Box(Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(30.dp))){
                CoverImage(uri,frame,Modifier.fillMaxSize(),{raw=it.encode()},{ready=it})
                if(ready==true)Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.85f)))))
                if(ready==false)Text("Choose another image",Modifier.align(Alignment.BottomCenter).padding(16.dp),color=Color.White)
            }
            Text("Drag to move · Pinch to zoom",Modifier.padding(top=14.dp),fontSize=14.sp)
            Slider(frame.zoom,{raw=frame.copy(zoom=it).encode()},modifier=Modifier.touchFeedback(),valueRange=1f..5f)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                PressTextButton(onClick={picker.launch(arrayOf("image/*"))}){Text("Choose image")}
                PressTextButton(onClick={raw=""}){Text("Recenter")}
                Spacer(Modifier.weight(1f))
                PressButton(enabled=ready==true,onClick={
                    ctx.getSharedPreferences("folio_preferences",0).edit().putString("cover",uri).putString("coverFrame",frame.encode()).apply()
                    draft=null
                }){Text("Save")}
            }
            if(uri.isNotEmpty())PressTextButton(onClick={crop("","")}){Text("Use original cover")}
        }
    }
}


@Composable
private fun BundleDetails(b:BundleEntity,dismiss:()->Unit,save:(BundleEntity)->Unit) {
    val prefs=LocalContext.current.getSharedPreferences("folio_preferences",0)
    val id=b.id
    var name by rememberSaveable(id){mutableStateOf(b.title)}
    var description by rememberSaveable(id){mutableStateOf(b.description)}
    var accent by rememberSaveable(id){mutableStateOf(b.color)}
    var bg by rememberSaveable(id){mutableStateOf(prefs.getString("bundleBg$id","#F1F1F1")!!)}
    var mode by rememberSaveable(id){mutableStateOf(prefs.getString("bundleTheme$id","app")!!)}
    var pick by remember { mutableStateOf("") }
    Sheet("Edit stack",dismiss){
        SoftField("Name",name,{name=it},0,2)
        SoftField("Description",description,{description=it},1,2,"Add a description",true)
        SectionLabel("Theme")
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            listOf("app","system","light","dark","oled","custom").forEach{m->
                TagPill(m.replaceFirstChar{it.uppercase()},MaterialTheme.colorScheme.onSurface,m==mode){mode=m}
            }
        }
        Spacer(Modifier.height(10.dp))
        ColorSettingRow("Accent colour",accent){pick="accent"}
        ColorSettingRow("Custom background",bg){pick="page"}
        if(pick!="")FolioColorPicker(if(pick=="accent")accent else bg,{pick=""}){
            if(pick=="accent")accent=it else {bg=it;mode="custom"}
            pick=""
        }
        AppearancePreview(mode,bg,accent,{mode=it},{bg=it},{accent=it})
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
            PressTextButton(onClick=dismiss){Text("Cancel")}
            PressButton(onClick={
                prefs.edit().putString("bundleTheme$id",mode).putString("bundleBg$id",bg)
                    .apply()
                save(b.copy(title=name.trim(),description=description.trim(),color=accent))
            },enabled=name.isNotBlank()){Text("Save")}
        }
    }
}

@Composable
private fun ManagePage(bundle:BundleEntity,layout:String,sort:String,calendar:Boolean,
    back:()->Unit,details:()->Unit,arrange:(String)->Unit,order:(String)->Unit,dates:()->Unit,
    tags:()->Unit,move:()->Unit,archive:()->Unit,delete:()->Unit,pin:()->Unit,duplicate:()->Unit) {
    var page by rememberSaveable{mutableStateOf("")}
    fun up(){if(page.isBlank())back() else page=""}
    BackHandler{up()}
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal=20.dp)){
        Row(Modifier.padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
            Tool("Back","Back",disc=false){up()}
            Text(page.ifEmpty{"Manage"},fontSize=25.sp,fontWeight=FontWeight.SemiBold)
        }
        if(page.isEmpty()){
            ActionRow(0,1,"Stack",bundle.title,bundle.description){details()}
            SectionLabel("Customize")
            ActionRow(0,5,"Edit","Details & colours","Name, description and theme",details)
            ActionRow(1,5,"Theme","Look & feel","How notes are displayed"){page="Look & feel"}
            ActionRow(2,5,"Sort","Sorting & grouping",sort){page="Sorting & grouping"}
            ActionRow(3,5,"Tag","Tag order & priority","Manage colours and workflow",tags)
            ActionRow(4,5,"Board","Kanban boards","Use tags as columns"){arrange("Board");back()}
            SectionLabel("Actions")
            ActionRow(0,5,"Stack","Move to group",onClick=move)
            ActionRow(1,5,"Pin",if(bundle.pinned)"Unpin" else "Pin",onClick=pin)
            ActionRow(2,5,"NoteAdd","Duplicate",onClick=duplicate)
            ActionRow(3,5,"Archive","Archive",onClick=archive)
            ActionRow(4,5,"Close","Delete stack",onClick=delete)
        } else if(page=="Look & feel"){
            LayoutPicker(layout,arrange)
            SectionLabel("Display")
            ActionRow(0,2,"Timer",if(calendar)"Hide calendar" else "Show calendar",onClick=dates)
            ActionRow(1,2,"Theme","Theme and colours",onClick=details)
        } else SortList(sort){order(it);page=""}
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
internal fun SortList(current:String,change:(String)->Unit){
    val choices=listOf("Newest","Created oldest","Edited recently","Title A–Z")
    choices.forEachIndexed{i,item-> ActionRow(i,choices.size,if(current==item)"Check" else "Sort",item){change(item)} }
}


@Composable
private fun rememberCamera(repository:FolioRepository,bundle:Long?,entry:Long?): (Boolean)->Unit {
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var pending by rememberSaveable{mutableStateOf("")}
    fun uri(f:File)=FileProvider.getUriForFile(ctx,"${ctx.packageName}.fileprovider",f)
    fun finish(ok:Boolean){
        val name=pending
        pending=""
        if(name.isBlank())return
        val file=File(ctx.filesDir,"attachments/$name")
        if(!ok || !file.exists() || file.length()==0L){file.delete();return}
        scope.launch{
            runCatching{
                val used=repository.observeAttachments().first().sumOf{it.sizeBytes.coerceAtLeast(0)}
                require(file.length()<=512L*1024*1024 && used+file.length()<=1024L*1024*1024)
                repository.addAttachment(AttachmentEntity(entryId=entry,sourceBundleId=bundle,uri=uri(file).toString(),
                    name=name,mimeType=if(name.endsWith(".mp4"))"video/mp4" else "image/jpeg",sizeBytes=file.length()))
            }.onFailure{
                if(it !is kotlinx.coroutines.CancellationException){
                    file.delete()
                    android.widget.Toast.makeText(ctx,"Couldn’t save this capture. Check the file size and storage.",1).show()
                }
            }
        }
    }
    val photo=rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()){finish(it)}
    val video=rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()){finish(it)}
    return {isVideo->
        runCatching{
            val dir=File(ctx.filesDir,"attachments").apply{mkdirs()}
            val file=File.createTempFile("capture-",if(isVideo)".mp4" else ".jpg",dir)
            pending=file.name
            if(isVideo)video.launch(uri(file)) else photo.launch(uri(file))
        }.onFailure{
            finish(false)
            android.widget.Toast.makeText(ctx,"No camera available. Choose from the photo library.",0).show()
        }
    }
}

@Composable
private fun CaptureOptions(dismiss:()->Unit,camera:(Boolean)->Unit){
    Sheet("Camera",dismiss){
        ActionRow(0,2,"Photo","Take photo"){dismiss();camera(false)}
        ActionRow(1,2,"Video","Record video"){dismiss();camera(true)}
    }
}


@Composable private fun RolloverSetting(){
    var value by option("rollover","Refresh Every Day")
    Text("To-do reset",Modifier.padding(top=12.dp),fontWeight=FontWeight.SemiBold)
    Choices(listOf("Keep Forever","Refresh Every Day"),value){value=it}
    Text("Applies to Today and its widgets. Saved checklists keep all tasks.",fontSize=13.sp)
}

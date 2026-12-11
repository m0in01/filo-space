package com.foliospace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliospace.data.BundleEntity
import com.foliospace.data.ChecklistItemEntity
import com.foliospace.data.EntryEntity
import com.foliospace.data.EntryTypes
import com.foliospace.data.FolioDatabase
import com.foliospace.data.FolioRepository
import com.foliospace.data.TagEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FolioGreen = Color(0xFF164C39)
private val FolioInk = Color(0xFF18231D)
private val FolioMuted = Color(0xFF748078)
private val FolioBackground = Color(0xFFF7F8F6)
private val FolioLine = Color(0xFFE7EBE7)
private val FolioPaleGreen = Color(0xFFEAF1EB)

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
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = FolioRepository(FolioDatabase.getInstance(this).folioDao())
        setContent {
            FolioTheme {
                FolioApp(repository)
            }
        }
    }
}

@Composable
private fun FolioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = FolioGreen,
            onPrimary = Color.White,
            background = FolioBackground,
            surface = Color.White,
            onSurface = FolioInk,
            onSurfaceVariant = FolioMuted,
            outlineVariant = FolioLine,
        ),
        content = content,
    )
}

@Composable
private fun FolioApp(repository: FolioRepository) {
    var selected by rememberSaveable { mutableStateOf(Destination.Home) }
    var bundlePath by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var activeEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var createKind by remember { mutableStateOf<CreateKind?>(null) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var bundleToDelete by remember { mutableStateOf<BundleEntity?>(null) }
    var bundleToEdit by remember { mutableStateOf<BundleEntity?>(null) }
    var editBundleTitle by rememberSaveable { mutableStateOf("") }
    var entryToDelete by remember { mutableStateOf<EntryEntity?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentBundleId = bundlePath.lastOrNull()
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
        containerColor = FolioBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                contentColor = FolioGreen,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars,
            ) {
                Destination.entries.forEach { destination ->
                    val isCreate = destination == Destination.Create
                    NavigationBarItem(
                        selected = selected == destination,
                        onClick = {
                            activeEntryId = null
                            selected = destination
                        },
                        icon = {
                            if (isCreate) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(FolioGreen),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = destination.glyph,
                                        color = Color.White,
                                        fontSize = 25.sp,
                                        lineHeight = 25.sp,
                                    )
                                }
                            } else {
                                Text(
                                    text = destination.glyph,
                                    fontSize = 23.sp,
                                    lineHeight = 24.sp,
                                )
                            }
                        },
                        label = {
                            Text(
                                text = destination.title,
                                fontSize = 10.sp,
                                fontWeight = if (selected == destination) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                },
                            )
                        },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FolioGreen,
                            selectedTextColor = FolioGreen,
                            unselectedIconColor = FolioMuted,
                            unselectedTextColor = FolioMuted,
                            indicatorColor = FolioPaleGreen,
                        ),
                    )
                }
            }
        },
    ) { contentPadding ->
        when {
            activeEntryId != null && activeEntry != null -> EntryEditorScreen(
                entry = activeEntry!!,
                checklistItems = checklistItems,
                availableTags = editorTags,
                assignedTags = activeEntryTags,
                modifier = Modifier.padding(contentPadding),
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
                onDeleteTask = { item ->
                    launchDatabaseAction { repository.deleteChecklistItem(item) }
                },
                onSetTags = { tags ->
                    val entryId = activeEntryId
                    if (entryId != null) {
                        launchDatabaseAction { repository.setEntryTags(entryId, tags) }
                    }
                },
                onDeleteEntry = { entryToDelete = activeEntry },
            )

            selected == Destination.Home -> DirectoryScreen(
                repository = repository,
                parentId = currentBundleId,
                parentTitle = currentBundle?.title,
                bundlePath = bundlePath,
                modifier = Modifier.padding(contentPadding),
                onCreate = { selected = Destination.Create },
                onOpenBundle = { bundle, fromSearch ->
                    bundlePath = if (fromSearch) listOf(bundle.id) else bundlePath + bundle.id
                },
                onOpenEntry = { activeEntryId = it.id },
                onBack = { bundlePath = bundlePath.dropLast(1) },
                onDeleteBundle = { bundleToDelete = it },
                onDeleteEntry = { entryToDelete = it },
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
            )

            selected == Destination.Create -> CreateScreen(
                modifier = Modifier.padding(contentPadding),
                parentTitle = currentBundle?.title,
                onCreate = { kind ->
                    createKind = kind
                    newTitle = ""
                },
            )

            selected == Destination.Files -> EmptySection(
                modifier = Modifier.padding(contentPadding),
                eyebrow = "YOUR LIBRARY",
                title = "Files",
                message = "Attachments, recordings, and saved links will appear here.",
                glyph = "▤",
            )

            selected == Destination.Insights -> EmptySection(
                modifier = Modifier.padding(contentPadding),
                eyebrow = "YOUR ACTIVITY",
                title = "Insights",
                message = "Your charts will appear when you start logging tracker activity.",
                glyph = "◔",
            )

            else -> SettingsScreen(Modifier.padding(contentPadding))
        }
    }

    createKind?.let { kind ->
        AlertDialog(
            onDismissRequest = { createKind = null },
            title = { Text("New ${kind.label.lowercase()}") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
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
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { createKind = null }) {
                    Text("Cancel")
                }
            },
        )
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
private fun DirectoryScreen(
    repository: FolioRepository,
    parentId: Long?,
    parentTitle: String?,
    bundlePath: List<Long>,
    modifier: Modifier = Modifier,
    onCreate: () -> Unit,
    onOpenBundle: (BundleEntity, Boolean) -> Unit,
    onOpenEntry: (EntryEntity) -> Unit,
    onBack: () -> Unit,
    onDeleteBundle: (BundleEntity) -> Unit,
    onDeleteEntry: (EntryEntity) -> Unit,
    onPinBundle: (BundleEntity, Boolean) -> Unit,
    onPinEntry: (EntryEntity, Boolean) -> Unit,
    onRenameBundle: (BundleEntity) -> Unit,
    onAddTag: (Long, String, String, Int) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
) {
    val bundles by repository.observeBundles(parentId).collectAsState(initial = emptyList())
    var selectedTagId by rememberSaveable(parentId) { mutableStateOf<Long?>(null) }
    val entries by repository.observeEntries(parentId, selectedTagId)
        .collectAsState(initial = emptyList())
    var query by rememberSaveable(parentId) { mutableStateOf("") }
    val searchBundles by repository.searchBundles(query).collectAsState(initial = emptyList())
    val searchEntries by repository.searchEntries(query).collectAsState(initial = emptyList())
    val tagsFlow = remember(parentId) { parentId?.let(repository::observeTags) }
    val tags by tagsFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    var manageTags by remember { mutableStateOf(false) }
    val isRoot = parentId == null
    val searching = query.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(28.dp))
        if (!isRoot) {
            TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text("‹  All bundles", color = FolioGreen, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Text(
                text = "YOUR SPACE",
                color = FolioMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = if (isRoot) "Your notes." else parentTitle ?: "Bundle",
            color = FolioInk,
            fontSize = 32.sp,
            lineHeight = 39.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.9).sp,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = if (isRoot) {
                "A little space for everything on your mind."
            } else {
                "Your bundles, notes, and lists."
            },
            color = FolioMuted,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(15.dp))
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                if (it.isNotBlank()) selectedTagId = null
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search bundles and notes") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
        )
        if (parentId != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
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
                                            .background(Color(android.graphics.Color.parseColor(tag.color))),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(tag.name)
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FolioPaleGreen,
                                selectedLabelColor = FolioGreen,
                            ),
                        )
                    }
                }
                TextButton(onClick = { manageTags = true }) {
                    Text("Tags", color = FolioGreen, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        SectionHeading(
            title = if (searching) "Search results" else if (isRoot) "Your library" else "Inside this bundle",
            trailing = if (searching) {
                "${searchBundles.size + searchEntries.size} found"
            } else {
                when {
                    bundles.isNotEmpty() -> "${bundles.size} bundles"
                    entries.isNotEmpty() -> "${entries.size} items"
                    else -> null
                }
            },
        )
        Spacer(Modifier.height(10.dp))

        if (searching) {
            if (searchBundles.isEmpty() && searchEntries.isEmpty()) {
                Text(
                    text = "No matches for “${query.trim()}”.",
                    modifier = Modifier.padding(vertical = 18.dp),
                    color = FolioMuted,
                    fontSize = 14.sp,
                )
            }
            searchBundles.forEach { bundle ->
                BundleRow(
                    bundle = bundle,
                    depth = 0,
                    onClick = { onOpenBundle(bundle, true) },
                    onDelete = { onDeleteBundle(bundle) },
                    onPin = { onPinBundle(bundle, !bundle.pinned) },
                    onRename = { onRenameBundle(bundle) },
                )
                Spacer(Modifier.height(8.dp))
            }
            searchEntries.forEach { entry ->
                EntryRow(
                    entry = entry,
                    onClick = { onOpenEntry(entry) },
                    onDelete = { onDeleteEntry(entry) },
                    onPin = { onPinEntry(entry, !entry.pinned) },
                )
                Spacer(Modifier.height(8.dp))
            }
        } else if (bundles.isEmpty() && entries.isEmpty()) {
            EmptyLibraryCard(isRoot)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FolioGreen),
            ) {
                Text(if (isRoot) "Create your first item" else "Add to this bundle")
            }
        } else {
            bundles.forEach { bundle ->
                BundleRow(
                    bundle = bundle,
                    depth = bundlePath.size,
                    onClick = { onOpenBundle(bundle, false) },
                    onDelete = { onDeleteBundle(bundle) },
                    onPin = { onPinBundle(bundle, !bundle.pinned) },
                    onRename = { onRenameBundle(bundle) },
                )
                Spacer(Modifier.height(8.dp))
            }
            entries.forEach { entry ->
                EntryRow(
                    entry = entry,
                    onClick = { onOpenEntry(entry) },
                    onDelete = { onDeleteEntry(entry) },
                    onPin = { onPinEntry(entry, !entry.pinned) },
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FolioGreen),
            ) {
                Text("Add to ${if (isRoot) "Home" else "bundle"}")
            }
        }
        Spacer(Modifier.height(24.dp))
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
}

@Composable
private fun BundleRow(
    bundle: BundleEntity,
    depth: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FolioLine),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 13.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FolioPaleGreen),
                contentAlignment = Alignment.Center,
            ) {
                Text("▱", color = FolioGreen, fontSize = 23.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bundle.title,
                    color = FolioInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (depth == 0) "Bundle" else "Nested bundle",
                    color = FolioMuted,
                    fontSize = 11.sp,
                )
            }
            Box {
                TextButton(onClick = { menuOpen = true }) {
                    Text("⋯", color = FolioMuted, fontSize = 20.sp)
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
) {
    var menuOpen by remember { mutableStateOf(false) }
    val typeLabel = when (entry.type) {
        EntryTypes.CHECKLIST -> "Checklist"
        EntryTypes.NUMBERED_LIST -> "Numbered list"
        else -> "Note"
    }
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FolioLine),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 13.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF2F1EA)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (entry.type == EntryTypes.CHECKLIST) "☑" else "▤",
                    color = FolioGreen,
                    fontSize = 20.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title.ifBlank { "Untitled" },
                    color = FolioInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(typeLabel, color = FolioMuted, fontSize = 11.sp)
            }
            Box {
                TextButton(onClick = { menuOpen = true }) {
                    Text("⋯", color = FolioMuted, fontSize = 20.sp)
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
    availableTags: List<TagEntity>,
    assignedTags: List<TagEntity>,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onSave: (EntryEntity) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (ChecklistItemEntity, Boolean) -> Unit,
    onDeleteTask: (ChecklistItemEntity) -> Unit,
    onSetTags: (List<TagEntity>) -> Unit,
    onDeleteEntry: () -> Unit,
) {
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var body by remember(entry.id) { mutableStateOf(entry.body) }
    var taskText by remember(entry.id) { mutableStateOf("") }
    var deleteTask by remember { mutableStateOf<ChecklistItemEntity?>(null) }

    LaunchedEffect(title, body) {
        delay(300)
        if (title != entry.title || body != entry.body) {
            onSave(entry.copy(title = title, body = body))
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
                Text("‹  Back", color = FolioGreen, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = when (entry.type) {
                    EntryTypes.CHECKLIST -> "CHECKLIST"
                    EntryTypes.NUMBERED_LIST -> "NUMBERED LIST"
                    else -> "NOTE"
                },
                color = FolioMuted,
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
                color = FolioInk,
                fontWeight = FontWeight.Bold,
            ),
            singleLine = false,
        )
        Spacer(Modifier.height(14.dp))

        if (availableTags.isNotEmpty()) {
            Text(
                text = "Tags",
                color = FolioMuted,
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
                            selectedContainerColor = FolioPaleGreen,
                            selectedLabelColor = FolioGreen,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (entry.type == EntryTypes.CHECKLIST) {
            Text(
                text = if (checklistItems.isEmpty()) {
                    "Add the first task to this checklist."
                } else {
                    "${checklistItems.count { it.isComplete }} of ${checklistItems.size} complete"
                },
                color = FolioMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(8.dp))
            checklistItems.forEach { item ->
                ChecklistRow(
                    item = item,
                    onToggle = { complete -> onToggleTask(item, complete) },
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
                    color = FolioInk,
                    lineHeight = 25.sp,
                ),
            )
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
private fun ChecklistRow(
    item: ChecklistItemEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = item.isComplete, onCheckedChange = onToggle)
        Text(
            text = item.text,
            modifier = Modifier
                .weight(1f)
                .clickable { onToggle(!item.isComplete) }
                .padding(vertical = 10.dp),
            color = if (item.isComplete) FolioMuted else FolioInk,
            textDecoration = if (item.isComplete) TextDecoration.LineThrough else null,
            fontSize = 15.sp,
        )
        Box {
            TextButton(onClick = { menuOpen = true }) {
                Text("⋯", color = FolioMuted, fontSize = 20.sp)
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
            color = FolioMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Create",
            color = FolioInk,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Everything you make is saved on this device.",
            color = FolioMuted,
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
                color = Color.White,
                border = BorderStroke(1.dp, FolioLine),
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
                        },
                    )
                    Spacer(Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = kind.label,
                            color = FolioInk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = when (kind) {
                                CreateKind.Bundle -> "Group related notes and lists"
                                CreateKind.Note -> "Capture an idea or write something down"
                                CreateKind.Checklist -> "Keep track of tasks and plans"
                                CreateKind.NumberedList -> "Organize items in order"
                            },
                            color = FolioMuted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    Text("+", color = FolioGreen, fontSize = 24.sp)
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
                        color = FolioMuted,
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
                                color = FolioInk,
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
        color = Color.White,
        border = BorderStroke(1.dp, FolioLine),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyGlyph(if (isRoot) "⌂" else "▱")
            Spacer(Modifier.height(13.dp))
            Text(
                text = if (isRoot) "Your Folio starts here" else "This bundle is empty",
                color = FolioInk,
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
                color = FolioMuted,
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
            color = FolioInk,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        trailing?.let {
            Text(text = it, color = FolioMuted, fontSize = 12.sp)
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
                .background(FolioGreen),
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
            color = FolioInk,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "A fresh page",
            color = FolioMuted,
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
            color = FolioMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = FolioInk,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(18.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.dp, FolioLine),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyGlyph(glyph)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Nothing here yet",
                    color = FolioInk,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = FolioMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier) {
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
            color = FolioMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Settings",
            color = FolioInk,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(18.dp))
        SettingsCard(
            title = "Appearance",
            message = "Folio uses a calm, light palette. Theme and colour controls are planned for a later stage.",
        )
        Spacer(Modifier.height(10.dp))
        SettingsCard(
            title = "Data and library",
            message = "Your bundles, notes, and checklist tasks are saved in an on-device Room database.",
        )
    }
}

@Composable
private fun SettingsCard(title: String, message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FolioLine),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                color = FolioGreen,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                color = FolioMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun EmptyGlyph(glyph: String) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(FolioPaleGreen),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = FolioGreen,
            fontSize = 25.sp,
            lineHeight = 27.sp,
        )
    }
}

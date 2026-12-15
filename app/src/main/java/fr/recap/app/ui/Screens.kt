@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package fr.recap.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.recap.app.data.AppData
import fr.recap.app.data.Store
import fr.recap.app.data.SyncFile
import fr.recap.app.data.Task
import fr.recap.app.data.formatDate
import fr.recap.app.data.matchesFilter
import fr.recap.app.data.monthHeader
import fr.recap.app.data.sortKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun createdDate(millis: Long): String =
    formatDate(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate())

// ---------------------------------------------------------------- Accueil

@Composable
private fun BigButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(72.dp),
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 20.sp)
    }
}

@Composable
fun HomeScreen(
    onHistory: () -> Unit,
    onNewList: () -> Unit,
    onChrono: () -> Unit,
    onSync: () -> Unit,
    onBackup: () -> Unit,
    onQuit: () -> Unit,
    onQuitAndSync: () -> Unit,
    syncInfo: String,
) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text("RECAP'", fontSize = 52.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("Mes listes de tâches", fontSize = 16.sp, color = Color.Gray)
        Spacer(Modifier.height(40.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BigButton("Historique des listes", Icons.Filled.History, onHistory)
            BigButton("Nouvelle liste", Icons.Filled.PlaylistAdd, onNewList)
            BigButton("Fil chrono", Icons.Filled.Timeline, onChrono)
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onSync, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Synchroniser (récupérer depuis Drive)")
        }
        Text(syncInfo, fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
        TextButton(onClick = onBackup) { Text("Sauvegarde et fichier de synchronisation") }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onQuit, modifier = Modifier.weight(1f).height(56.dp)) {
                Text("Quitter")
            }
            Button(onClick = onQuitAndSync, modifier = Modifier.weight(1f).height(56.dp)) {
                Text("Quitter et synchroniser", textAlign = TextAlign.Center)
            }
        }
    }
}

// ---------------------------------------------------------------- Historique des listes

@Composable
fun HistoryScreen(
    data: AppData,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onNewList: () -> Unit,
) {
    var renaming by remember { mutableStateOf<Long?>(null) }
    var deleting by remember { mutableStateOf<Long?>(null) }
    val lists = Store.sortedLists(data)
    RecapScaffold(
        title = "Historique des listes",
        onBack = onBack,
        bottomBar = {
            BottomButtons {
                Button(onClick = onNewList, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Nouvelle liste")
                }
            }
        },
    ) { padding ->
        if (lists.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Aucune liste pour l'instant.", color = Color.Gray)
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp)) {
            itemsIndexed(lists, key = { _, l -> l.id }) { index, list ->
                val tasks = data.tasks.filter { it.listId == list.id }
                Card(
                    onClick = { onOpen(list.id) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F4F7)),
                ) {
                    Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                            Text(
                                "Liste n° ${index + 1}  « ${list.name} »  créée le ${createdDate(list.createdAt)}",
                                fontSize = 17.sp,
                            )
                            Text(
                                "${tasks.size} tâche(s), dont ${tasks.count { it.done }} faite(s)",
                                fontSize = 13.sp, color = Color.Gray,
                            )
                        }
                        IconButton(onClick = { renaming = list.id }) { Icon(Icons.Filled.Edit, "Renommer") }
                        IconButton(onClick = { deleting = list.id }) { Icon(Icons.Filled.Delete, "Supprimer") }
                    }
                }
            }
        }
    }
    renaming?.let { id ->
        val list = data.lists.find { it.id == id }
        if (list != null) RenameListDialog(list.id, list.name) { renaming = null }
    }
    deleting?.let { id ->
        val index = lists.indexOfFirst { it.id == id }
        val list = lists.getOrNull(index)
        if (list != null) {
            ConfirmDialog(
                title = "Supprimer la liste n° ${index + 1} « ${list.name} » ?",
                text = "La liste et toutes ses tâches seront définitivement supprimées. Les listes suivantes seront renumérotées.",
                confirmLabel = "Supprimer",
                onConfirm = { Store.deleteList(id); deleting = null },
                onDismiss = { deleting = null },
            )
        }
    }
}

@Composable
fun RenameListDialog(id: Long, name: String, onDismiss: () -> Unit) {
    TextInputDialog(
        title = "Renommer la liste", label = "Nom de la liste", initial = name,
        confirmLabel = "Valider", voice = true,
        onConfirm = { Store.renameList(id, it); onDismiss() },
        onDismiss = onDismiss,
    )
}

@Composable
fun NewListDialog(onCreated: (Long) -> Unit, onDismiss: () -> Unit) {
    TextInputDialog(
        title = "Nouvelle liste", label = "Nom de la liste", initial = "",
        confirmLabel = "Créer la liste", voice = true,
        onConfirm = { onCreated(Store.addList(it)) },
        onDismiss = onDismiss,
    )
}

// ---------------------------------------------------------------- Une liste

@Composable
fun ListScreen(
    data: AppData,
    listId: Long,
    onBack: () -> Unit,
    onNewTask: () -> Unit,
    onEditTask: (Long) -> Unit,
) {
    val lists = Store.sortedLists(data)
    val index = lists.indexOfFirst { it.id == listId }
    val list = lists.getOrNull(index)
    if (list == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var renaming by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val tagNames = data.tags.associate { it.id to it.name }
    val tasks = data.tasks.filter { it.listId == listId }.sortedBy { it.createdAt }
    RecapScaffold(
        title = "Liste n° ${index + 1}",
        onBack = onBack,
        actions = { IconButton(onClick = { renaming = true }) { Icon(Icons.Filled.Edit, "Renommer") } },
        bottomBar = {
            BottomButtons {
                Button(onClick = onNewTask, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Nouvelle tâche", fontSize = 18.sp)
                }
            }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Column(Modifier.padding(16.dp)) {
                    Text("« ${list.name} »", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "créée le ${createdDate(list.createdAt)}  ·  ${tasks.count { it.done }}/${tasks.size} faite(s)",
                        color = Color.Gray,
                    )
                }
                HorizontalDivider()
            }
            if (tasks.isEmpty()) item {
                Text(
                    "Aucune tâche. Appuyez sur « Nouvelle tâche ».",
                    color = Color.Gray, modifier = Modifier.padding(16.dp),
                )
            }
            items(tasks, key = { it.id }) { task ->
                TaskRow(
                    task = task, tagNames = tagNames, today = today, subtitle = null,
                    onCheck = { Store.setDone(task.id, it) },
                    onClick = { onEditTask(task.id) },
                )
            }
        }
    }
    if (renaming) RenameListDialog(list.id, list.name) { renaming = false }
}

// ---------------------------------------------------------------- Fil chrono

private sealed interface ChronoRow {
    data class Header(val title: String) : ChronoRow
    data class Item(val task: Task) : ChronoRow
}

@Composable
fun ChronoScreen(
    data: AppData,
    filter: Set<Long>,
    onFilterChange: (Set<Long>) -> Unit,
    onBack: () -> Unit,
    onEditTask: (Task) -> Unit,
) {
    var showFilter by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val tagNames = data.tags.associate { it.id to it.name }
    val lists = Store.sortedLists(data)
    val listLabel = lists.mapIndexed { i, l -> l.id to "Liste n° ${i + 1} « ${l.name} »" }.toMap()
    val validFilter = filter.filter { id -> data.tags.any { it.id == id } }.toSet()
    val tasks = data.tasks
        .filter { matchesFilter(it, validFilter) }
        .sortedWith(compareBy({ sortKey(it.due) }, { it.createdAt }))
    val rows = buildList {
        var lastHeader: String? = null
        for (t in tasks) {
            val h = monthHeader(t.due.epochDay)
            if (h != lastHeader) { add(ChronoRow.Header(h)); lastHeader = h }
            add(ChronoRow.Item(t))
        }
    }
    val state = rememberLazyListState()
    LaunchedEffect(Unit) {
        // Se placer sur le mois en cours
        val startOfMonth = today.withDayOfMonth(1).toEpochDay()
        val idx = rows.indexOfFirst { it is ChronoRow.Item && it.task.due.epochDay >= startOfMonth }
        if (idx > 0) state.scrollToItem(idx - 1)
    }
    RecapScaffold(
        title = "Fil chrono",
        onBack = onBack,
        actions = {
            TextButton(onClick = { showFilter = true }) {
                Icon(Icons.Filled.FilterList, null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (validFilter.isEmpty()) "Filtrer" else "Filtrer (${validFilter.size})",
                    color = Color.White,
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (validFilter.isNotEmpty()) {
                Text(
                    "Tags : " + validFilter.mapNotNull { tagNames[it] }.joinToString(", ") +
                        "  (+ tâches sans tag)",
                    fontSize = 13.sp, color = Navy,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            if (rows.isEmpty()) {
                Text("Aucune tâche.", color = Color.Gray, modifier = Modifier.padding(16.dp))
            }
            LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
                items(rows.size) { i ->
                    when (val r = rows[i]) {
                        is ChronoRow.Header -> Text(
                            r.title,
                            fontWeight = FontWeight.Bold, color = Navy, fontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth()
                                .padding(start = 16.dp, top = 14.dp, bottom = 2.dp),
                        )
                        is ChronoRow.Item -> TaskRow(
                            task = r.task, tagNames = tagNames, today = today,
                            subtitle = listLabel[r.task.listId],
                            onCheck = { Store.setDone(r.task.id, it) },
                            onClick = { onEditTask(r.task) },
                        )
                    }
                }
            }
        }
    }
    if (showFilter) {
        var selection by remember { mutableStateOf(validFilter) }
        AlertDialog(
            onDismissRequest = { showFilter = false },
            title = { Text("Filtrer par tags") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Les tâches sans tag sont toujours affichées.", fontSize = 13.sp, color = Color.Gray)
                    data.tags.forEach { tag ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = tag.id in selection,
                                onCheckedChange = { c -> selection = if (c) selection + tag.id else selection - tag.id },
                            )
                            Text(tag.name, fontSize = 17.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onFilterChange(selection); showFilter = false }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { onFilterChange(emptySet()); showFilter = false }) { Text("Tout afficher") }
            },
        )
    }
}

// ---------------------------------------------------------------- Sauvegarde

@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var toImport by remember { mutableStateOf<Uri?>(null) }
    var syncUri by remember { mutableStateOf(SyncFile.get(context)) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            message = runCatching { SyncFile.write(context, uri) }
                .fold({ "Copie enregistrée." }, { "L'enregistrement a échoué : ${it.message}" })
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) toImport = uri
    }
    RecapScaffold(title = "Sauvegarde", onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Vos données sont enregistrées sur ce téléphone et incluses dans la sauvegarde automatique d'Android.",
                fontSize = 15.sp,
            )
            Button(onClick = { exportLauncher.launch("recap_copie_${LocalDate.now()}.json") }, Modifier.fillMaxWidth()) {
                Text("Exporter une copie des données…")
            }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                Text("Importer un fichier de données…")
            }
            HorizontalDivider()
            Text("Fichier de synchronisation", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(
                if (syncUri == null) "Aucun fichier choisi. Il vous sera demandé lors du premier « Quitter et synchroniser » ou « Synchroniser »."
                else "Fichier utilisé : " + SyncFile.displayName(context, syncUri!!) +
                    "\n\n« Quitter et synchroniser » envoie vos listes dans ce fichier. " +
                    "« Synchroniser » les récupère (par exemple sur un autre téléphone).",
                fontSize = 14.sp, color = Color.DarkGray,
            )
            if (syncUri != null) {
                OutlinedButton(onClick = { SyncFile.set(context, null); syncUri = null }, Modifier.fillMaxWidth()) {
                    Text("Choisir un autre fichier la prochaine fois")
                }
            }
            HorizontalDivider()
            Text(
                "Rappel : chaque jour à ${fr.recap.app.notify.Reminder.HOUR}h, une notification regroupe les tâches du lendemain.",
                fontSize = 14.sp, color = Color.DarkGray,
            )
        }
    }
    toImport?.let { uri ->
        ConfirmDialog(
            title = "Importer ce fichier ?",
            text = "Toutes les données de ce téléphone seront remplacées par celles du fichier.",
            confirmLabel = "Importer",
            onConfirm = {
                toImport = null
                message = runCatching { SyncFile.read(context, uri) }
                    .fold({ "Données importées." }, { "L'import a échoué : ${it.message}" })
            },
            onDismiss = { toImport = null },
        )
    }
    message?.let { InfoDialog(it) { message = null } }
}

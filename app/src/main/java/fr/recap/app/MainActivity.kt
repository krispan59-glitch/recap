package fr.recap.app

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import fr.recap.app.data.Store
import fr.recap.app.data.SyncFile
import fr.recap.app.ui.BackupScreen
import fr.recap.app.ui.ChronoScreen
import fr.recap.app.ui.ConfirmDialog
import fr.recap.app.ui.HistoryScreen
import fr.recap.app.ui.HomeScreen
import fr.recap.app.ui.InfoDialog
import fr.recap.app.ui.ListScreen
import fr.recap.app.ui.NewListDialog
import fr.recap.app.ui.RecapTheme
import fr.recap.app.ui.TaskEditorScreen

sealed interface Screen {
    data object Home : Screen
    data object History : Screen
    data class ListDetail(val listId: Long) : Screen
    data object Chrono : Screen
    data class Editor(val listId: Long, val taskId: Long?) : Screen
    data object Backup : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(this)
        setContent {
            RecapTheme {
                Surface(Modifier.fillMaxSize()) {
                    RecapRoot(onQuit = { finishAndRemoveTask() })
                }
            }
        }
    }
}

private enum class Pending { NONE, WELCOME, EXPLAIN_EXPORT, EXPLAIN_IMPORT }

/** Texte affiché sur l'accueil : fichier et date de la dernière synchronisation. */
fun syncStatus(context: android.content.Context): String {
    val uri = SyncFile.get(context) ?: return "Synchronisation pas encore utilisée sur ce téléphone."
    val name = SyncFile.displayName(context, uri)
    val last = SyncFile.last(context) ?: return "Fichier de synchronisation : $name"
    val t = java.time.Instant.ofEpochMilli(last.first).atZone(java.time.ZoneId.systemDefault())
    val date = "%02d/%02d/%04d à %dh%02d".format(t.dayOfMonth, t.monthValue, t.year, t.hour, t.minute)
    return "Dernière synchronisation ($name) : ${last.second} le $date"
}

@Composable
fun RecapRoot(onQuit: () -> Unit) {
    val context = LocalContext.current
    val data by Store.data.collectAsState()
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var chronoFilter by remember { mutableStateOf(setOf<Long>()) }
    var newList by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val prefs = remember { context.getSharedPreferences("recap_app", android.content.Context.MODE_PRIVATE) }
    // Au tout premier lancement, proposer de configurer la synchronisation (facultatif)
    var pending by remember {
        mutableStateOf(if (prefs.getBoolean("welcome_done", false)) Pending.NONE else Pending.WELCOME)
    }
    var quitAfterSave by remember { mutableStateOf(true) }
    var confirmImport by remember { mutableStateOf<Uri?>(null) }
    var syncInfo by remember { mutableStateOf(syncStatus(context)) }

    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

    // Demande l'autorisation des notifications (Android 13 et plus)
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // ---- Synchronisation ----
    fun exportAndQuit(uri: Uri) {
        runCatching { SyncFile.send(context, uri) }
            .onSuccess {
                Toast.makeText(context, "Synchronisation effectuée", Toast.LENGTH_SHORT).show()
                onQuit()
            }
            .onFailure {
                SyncFile.set(context, null)
                message = "La synchronisation a échoué (${it.message}).\n\nRéessayez « Quitter et synchroniser » : " +
                    "vous pourrez choisir à nouveau le fichier."
            }
    }

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            SyncFile.set(context, uri)
            if (quitAfterSave) exportAndQuit(uri)
            else {
                message = runCatching { SyncFile.send(context, uri) }.fold(
                    { "La synchronisation est prête : le fichier « ${SyncFile.displayName(context, uri)} » a été créé dans votre Drive.\n\n" +
                        "En partant, utilisez « Quitter et synchroniser » pour le mettre à jour." },
                    { SyncFile.set(context, null); "La création du fichier a échoué (${it.message}). Vous pourrez réessayer plus tard." },
                )
                syncInfo = syncStatus(context)
            }
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            SyncFile.set(context, uri)
            confirmImport = uri
        }
    }

    fun quitAndSync() {
        val uri = SyncFile.get(context)
        if (uri == null) { quitAfterSave = true; pending = Pending.EXPLAIN_EXPORT } else exportAndQuit(uri)
    }

    fun sync() {
        val uri = SyncFile.get(context)
        if (uri == null) pending = Pending.EXPLAIN_IMPORT else confirmImport = uri
    }

    BackHandler(enabled = stack.size > 1) { pop() }

    when (val s = stack.last()) {
        Screen.Home -> HomeScreen(
            onHistory = { push(Screen.History) },
            onNewList = { newList = true },
            onChrono = { push(Screen.Chrono) },
            onSync = { sync() },
            onBackup = { push(Screen.Backup) },
            onQuit = onQuit,
            onQuitAndSync = { quitAndSync() },
            syncInfo = syncInfo,
        )
        Screen.History -> HistoryScreen(
            data = data,
            onBack = { pop() },
            onOpen = { push(Screen.ListDetail(it)) },
            onNewList = { newList = true },
        )
        is Screen.ListDetail -> ListScreen(
            data = data,
            listId = s.listId,
            onBack = { pop() },
            onNewTask = { push(Screen.Editor(s.listId, null)) },
            onEditTask = { push(Screen.Editor(s.listId, it)) },
        )
        Screen.Chrono -> ChronoScreen(
            data = data,
            filter = chronoFilter,
            onFilterChange = { chronoFilter = it },
            onBack = { pop() },
            onEditTask = { push(Screen.Editor(it.listId, it.id)) },
        )
        is Screen.Editor -> TaskEditorScreen(
            data = data,
            listId = s.listId,
            taskId = s.taskId,
            onClose = { pop() },
        )
        Screen.Backup -> BackupScreen(onBack = { syncInfo = syncStatus(context); pop() })
    }

    if (newList) {
        NewListDialog(
            onCreated = { id ->
                newList = false
                push(Screen.ListDetail(id))
            },
            onDismiss = { newList = false },
        )
    }

    when (pending) {
        Pending.WELCOME -> androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            title = { androidx.compose.material3.Text("Bienvenue dans RECAP'") },
            text = {
                androidx.compose.material3.Text(
                    "Voulez-vous retrouver vos listes sur un autre téléphone, ou les mettre à l'abri, grâce à Google Drive ?\n\n" +
                        "Vos listes seront enregistrées dans un fichier « recap_synchro.json », rangé dans un dossier RECAP de votre Drive.\n\n" +
                        "C'est facultatif : vous pourrez le faire plus tard avec « Quitter et synchroniser »."
                )
            },
            confirmButton = {
                androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    androidx.compose.material3.TextButton(onClick = {
                        prefs.edit().putBoolean("welcome_done", true).apply()
                        quitAfterSave = false
                        pending = Pending.EXPLAIN_EXPORT
                    }) { androidx.compose.material3.Text("Oui, créer le dossier et le fichier") }
                    androidx.compose.material3.TextButton(onClick = {
                        prefs.edit().putBoolean("welcome_done", true).apply()
                        pending = Pending.EXPLAIN_IMPORT
                    }) { androidx.compose.material3.Text("J'ai déjà un fichier RECAP dans mon Drive") }
                    androidx.compose.material3.TextButton(onClick = {
                        prefs.edit().putBoolean("welcome_done", true).apply()
                        pending = Pending.NONE
                    }) { androidx.compose.material3.Text("Plus tard") }
                }
            },
        )
        Pending.EXPLAIN_EXPORT -> ConfirmDialog(
            title = "Première synchronisation",
            text = "Vos listes vont être enregistrées dans le fichier « recap_synchro.json », " +
                "dans le dossier RECAP de votre Google Drive.\n\n" +
                "Avant de continuer, créez une seule fois ce dossier : dans l'application Drive, " +
                "touchez « + Nouveau », puis « Dossier », et nommez-le RECAP.\n\n" +
                "Ensuite, dans la fenêtre qui va s'ouvrir :\n" +
                "1. Touchez ☰ (en haut à gauche), puis « Drive ».\n" +
                "2. Ouvrez le dossier RECAP.\n" +
                "3. Touchez « Enregistrer ».\n\n" +
                "Si le dossier RECAP n'existe pas encore, vous pouvez aussi le créer dans cette fenêtre : " +
                "touchez ⋮ (en haut à droite) puis « Nouveau dossier », si l'option est proposée.\n\n" +
                "Les fois suivantes, le fichier sera mis à jour tout seul.",
            confirmLabel = "Continuer",
            onConfirm = { pending = Pending.NONE; createLauncher.launch("recap_synchro.json") },
            onDismiss = { pending = Pending.NONE },
        )
        Pending.EXPLAIN_IMPORT -> ConfirmDialog(
            title = "Récupérer vos listes",
            text = "Synchroniser récupère les listes enregistrées par « Quitter et synchroniser » " +
                "(par exemple depuis un autre téléphone).\n\n" +
                "Dans la fenêtre qui va s'ouvrir :\n" +
                "1. Touchez ☰ (en haut à gauche), puis « Drive ».\n" +
                "2. Ouvrez le dossier RECAP.\n" +
                "3. Touchez le fichier « recap_synchro.json ».\n\n" +
                "Les fois suivantes, ce fichier sera repris tout seul.",
            confirmLabel = "Continuer",
            onConfirm = { pending = Pending.NONE; openLauncher.launch(arrayOf("*/*")) },
            onDismiss = { pending = Pending.NONE },
        )
        Pending.NONE -> {}
    }

    confirmImport?.let { uri ->
        ConfirmDialog(
            title = "Récupérer les listes du Drive ?",
            text = "Les listes de ce téléphone vont être remplacées par celles du fichier " +
                "« ${SyncFile.displayName(context, uri)} » de votre Drive.",
            confirmLabel = "Synchroniser",
            onConfirm = {
                confirmImport = null
                message = runCatching { SyncFile.receive(context, uri) }.fold(
                    { "Synchronisation effectuée : vos listes sont à jour." },
                    {
                        "La synchronisation a échoué (${it.message}).\n\nVous pourrez choisir à nouveau le fichier."
                            .also { SyncFile.set(context, null) }
                    },
                )
                syncInfo = syncStatus(context)
                stack.clear(); stack.add(Screen.Home)
            },
            onDismiss = { confirmImport = null },
        )
    }

    message?.let { InfoDialog(it) { message = null } }
}

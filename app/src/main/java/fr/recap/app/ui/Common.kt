package fr.recap.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.recap.app.data.Store
import fr.recap.app.data.Tag
import fr.recap.app.data.Task
import fr.recap.app.data.TaskColor
import fr.recap.app.data.colorOf
import fr.recap.app.data.dueLabel
import java.time.LocalDate

val Green = Color(0xFF2E7D32)
val Red = Color(0xFFC62828)
val Highlight = Color(0xFFFFEE58)
val Navy = Color(0xFF1B3A5C)

@Composable
fun RecapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Navy,
            onPrimary = Color.White,
            secondary = Color(0xFF3D6A99),
            secondaryContainer = Color(0xFFD6E4F2),
            onSecondaryContainer = Navy,
            background = Color.White,
            surface = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black,
        ),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapScaffold(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = bottomBar,
        content = content,
    )
}

/** Barre de boutons en bas d'écran (au-dessus de la barre de navigation Android). */
@Composable
fun BottomButtons(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF2F4F7))
            .navigationBarsPadding()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Ligne d'une tâche : case à cocher + texte coloré + (échéance) + tags. */
@Composable
fun TaskRow(
    task: Task,
    tagNames: Map<Long, String>,
    today: LocalDate,
    subtitle: String?,
    onCheck: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val color = colorOf(task, today)
    val textColor = when (color) {
        TaskColor.GREEN -> Green
        TaskColor.RED -> Red
        else -> Color.Black
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = task.done,
            onCheckedChange = onCheck,
            colors = CheckboxDefaults.colors(checkedColor = Green),
        )
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            val line = buildAnnotatedString {
                val style = SpanStyle(
                    color = textColor,
                    background = if (color == TaskColor.YELLOW) Highlight else Color.Unspecified,
                    fontWeight = if (color == TaskColor.RED) FontWeight.SemiBold else FontWeight.Normal,
                )
                withStyle(style) {
                    append(task.text)
                    append(" (")
                    append(dueLabel(task.due))
                    append(")")
                }
            }
            Text(line, fontSize = 17.sp)
            val tags = task.tagIds.mapNotNull { tagNames[it] }
            val info = listOfNotNull(
                subtitle,
                tags.takeIf { it.isNotEmpty() }?.joinToString("  ") { "#$it" },
            ).joinToString("   ·   ")
            if (info.isNotEmpty()) Text(info, fontSize = 13.sp, color = Color.Gray)
        }
    }
}

fun speechIntent(): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Parlez…")

/** Champ de texte avec un bouton « Clavier » et un bouton « Parler » (dictée). */
@Composable
fun VoiceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onValueChange(
                    if (value.isBlank()) spoken.replaceFirstChar { it.uppercase() }
                    else value.trimEnd() + " " + spoken
                )
            }
        }
    }
    Column(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = {
                focus.requestFocus()
                keyboard?.show()
            }) {
                Icon(Icons.Filled.Keyboard, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Clavier")
            }
            Button(onClick = {
                keyboard?.hide()
                try {
                    launcher.launch(speechIntent())
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "La saisie vocale n'est pas disponible sur ce téléphone.", Toast.LENGTH_LONG).show()
                }
            }) {
                Icon(Icons.Filled.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Parler")
            }
        }
    }
}

/** Roulette verticale (heures ou minutes). */
@Composable
fun WheelPicker(
    count: Int,
    initialIndex: Int,
    label: (Int) -> String,
    onSelected: (Int) -> Unit,
    enabled: Boolean = true,
) {
    val itemHeight = 52.dp
    val itemPx = with(LocalDensity.current) { itemHeight.toPx() }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val selected by remember {
        derivedStateOf {
            (state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0)
                .coerceIn(0, count - 1)
        }
    }
    LaunchedEffect(selected) { onSelected(selected) }
    Box(Modifier.width(90.dp).height(itemHeight * 3), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().height(itemHeight)
                .background(if (enabled) Color(0x221B3A5C) else Color(0x11000000), RoundedCornerShape(10.dp))
        )
        LazyColumn(
            state = state,
            flingBehavior = fling,
            userScrollEnabled = enabled,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            item { Spacer(Modifier.height(itemHeight)) }
            items(count) { i ->
                Box(Modifier.height(itemHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        label(i),
                        fontSize = if (i == selected) 28.sp else 20.sp,
                        fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            !enabled -> Color.LightGray
                            i == selected -> Color.Black
                            else -> Color.Gray
                        },
                    )
                }
            }
            item { Spacer(Modifier.height(itemHeight)) }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Retour") } },
    )
}

@Composable
fun InfoDialog(text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text, fontSize = 16.sp) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initial: String,
    confirmLabel: String,
    voice: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (voice) VoiceTextField(value, { value = it }, label)
            else OutlinedTextField(value, { value = it }, label = { Text(label) }, singleLine = true)
        },
        confirmButton = {
            TextButton(enabled = value.isNotBlank(), onClick = { onConfirm(value) }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Retour") } },
    )
}

/** « éditer tag » : créer, renommer ou supprimer des tags. */
@Composable
fun TagEditorDialog(tags: List<Tag>, onDismiss: () -> Unit) {
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Tag?>(null) }
    var deleting by remember { mutableStateOf<Tag?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Éditer les tags") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                tags.forEach { tag ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tag.name, Modifier.weight(1f), fontSize = 17.sp)
                        IconButton(onClick = { renaming = tag }) { Icon(Icons.Filled.Edit, "Modifier") }
                        IconButton(onClick = { deleting = tag }) { Icon(Icons.Filled.Delete, "Supprimer") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        newName, { newName = it },
                        label = { Text("Nouveau tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(enabled = newName.isNotBlank(), onClick = {
                        Store.addTag(newName)
                        newName = ""
                    }) { Icon(Icons.Filled.Add, "Ajouter") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
    renaming?.let { t ->
        TextInputDialog(
            title = "Modifier le tag", label = "Nom du tag", initial = t.name, confirmLabel = "Valider",
            voice = false,
            onConfirm = { Store.renameTag(t.id, it); renaming = null },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { t ->
        ConfirmDialog(
            title = "Supprimer le tag « ${t.name} » ?",
            text = "Il sera retiré de toutes les tâches.",
            confirmLabel = "Supprimer",
            onConfirm = { Store.deleteTag(t.id); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

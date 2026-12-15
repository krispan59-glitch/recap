@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package fr.recap.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.recap.app.data.AppData
import fr.recap.app.data.Due
import fr.recap.app.data.DueKind
import fr.recap.app.data.Store
import fr.recap.app.data.dueLabel
import fr.recap.app.data.formatDate
import fr.recap.app.data.monthDue
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

private enum class Step { TEXT, DUE, DAY, TIME, MONTH, TAG }

private val MONTHS = listOf(
    "janv.", "févr.", "mars", "avr.", "mai", "juin",
    "juil.", "août", "sept.", "oct.", "nov.", "déc.",
)

/**
 * Saisie d'une tâche, étape par étape : texte (clavier ou voix) → échéance (J ou M) → tag.
 * Un bouton « Retour » permet de revenir à l'étape précédente à tout moment.
 */
@Composable
fun TaskEditorScreen(
    data: AppData,
    listId: Long,
    taskId: Long?,
    onClose: () -> Unit,
) {
    val existing = remember(taskId) { taskId?.let { id -> data.tasks.find { it.id == id } } }
    var step by remember { mutableStateOf(Step.TEXT) }
    var text by remember { mutableStateOf(existing?.text ?: "") }
    var due by remember { mutableStateOf(existing?.due) }
    var tagIds by remember { mutableStateOf(existing?.tagIds?.toSet() ?: emptySet()) }
    var day by remember {
        mutableStateOf(existing?.due?.takeIf { it.kind != DueKind.MONTH }?.let { LocalDate.ofEpochDay(it.epochDay) })
    }
    var hour by remember { mutableIntStateOf(existing?.due?.minutes?.div(60) ?: 9) }
    var minuteIdx by remember { mutableIntStateOf((existing?.due?.minutes?.rem(60) ?: 0) / 5) }
    var allDay by remember { mutableStateOf(existing?.due?.kind == DueKind.DAY) }
    var month by remember {
        mutableStateOf(
            existing?.due?.takeIf { it.kind == DueKind.MONTH }
                ?.let { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) } ?: YearMonth.now()
        )
    }
    var showTags by remember { mutableStateOf(existing?.tagIds?.isNotEmpty() == true) }
    var tagEditor by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun back() {
        when (step) {
            Step.TEXT -> onClose()
            Step.DUE -> step = Step.TEXT
            Step.DAY, Step.MONTH -> step = Step.DUE
            Step.TIME -> step = Step.DAY
            Step.TAG -> step = when (due?.kind) {
                DueKind.DAY, DueKind.TIME -> Step.TIME
                DueKind.MONTH -> Step.MONTH
                null -> Step.DUE
            }
        }
    }

    fun save() {
        val valid = tagIds.filter { id -> Store.data.value.tags.any { it.id == id } }
        Store.saveTask(taskId, listId, text, due, valid)
        onClose()
    }

    BackHandler { back() }

    RecapScaffold(
        title = if (taskId == null) "Nouvelle tâche" else "Modifier la tâche",
        onBack = { back() },
        bottomBar = {
            BottomButtons {
                OutlinedButton(onClick = { back() }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Retour") }
                when (step) {
                    Step.TEXT -> Button(
                        onClick = { step = Step.DUE }, enabled = text.isNotBlank(),
                        modifier = Modifier.weight(1.6f).height(52.dp),
                    ) { Text("Enregistrer la tâche") }
                    Step.TIME -> Button(
                        onClick = {
                            val d = day ?: LocalDate.now()
                            due = if (allDay) Due(DueKind.DAY, d.toEpochDay())
                            else Due(DueKind.TIME, d.toEpochDay(), hour * 60 + minuteIdx * 5)
                            step = Step.TAG
                        },
                        modifier = Modifier.weight(1.6f).height(52.dp),
                    ) { Text("Valider") }
                    Step.MONTH -> Button(
                        onClick = { due = monthDue(month); step = Step.TAG },
                        modifier = Modifier.weight(1.6f).height(52.dp),
                    ) { Text("Valider") }
                    Step.TAG -> Button(
                        onClick = { save() },
                        modifier = Modifier.weight(1.6f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Green),
                    ) { Text("Terminer") }
                    else -> {}
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (step != Step.TEXT) Summary(text, due.takeIf { step == Step.TAG })
            when (step) {
                Step.TEXT -> {
                    StepTitle("1. La tâche")
                    VoiceTextField(text, { text = it }, "Intitulé de la tâche")
                    if (taskId != null) {
                        TextButton(onClick = { confirmDelete = true }) {
                            Text("Supprimer cette tâche", color = Red)
                        }
                    }
                }
                Step.DUE, Step.DAY -> {
                    StepTitle("2. L'échéance")
                    Text("Pour un jour précis, appuyez sur J. Pour un mois, appuyez sur M.", color = Color.DarkGray)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        BigLetter("J", "jour") { step = Step.DAY }
                        BigLetter("M", "mois") { step = Step.MONTH }
                    }
                    if (due != null) {
                        OutlinedButton(onClick = { step = Step.TAG }) { Text("Garder : ${dueLabel(due!!)}") }
                    }
                    TextButton(onClick = { due = null; step = Step.TAG }) {
                        Text("Sans échéance (rattachée au mois en cours)")
                    }
                }
                Step.TIME -> {
                    StepTitle("Heure — ${formatDate(day ?: LocalDate.now())}")
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WheelPicker(24, hour, { "%02d".format(it) }, { hour = it }, enabled = !allDay)
                        Text(" h ", fontSize = 26.sp, color = if (allDay) Color.LightGray else Color.Black)
                        WheelPicker(12, minuteIdx, { "%02d".format(it * 5) }, { minuteIdx = it }, enabled = !allDay)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allDay, onCheckedChange = { allDay = it })
                        Text("Cette tâche est prévue pour la journée", fontSize = 17.sp)
                    }
                }
                Step.MONTH -> {
                    StepTitle("2. Le mois")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { month = month.minusYears(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Année précédente")
                        }
                        Text("${month.year}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { month = month.plusYears(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Année suivante")
                        }
                    }
                    for (r in 0 until 4) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (c in 0 until 3) {
                                val m = r * 3 + c + 1
                                val selected = month.monthValue == m
                                if (selected) {
                                    Button(onClick = {}, modifier = Modifier.weight(1f)) { Text(MONTHS[m - 1]) }
                                } else {
                                    OutlinedButton(
                                        onClick = { month = month.withMonth(m) },
                                        modifier = Modifier.weight(1f),
                                    ) { Text(MONTHS[m - 1]) }
                                }
                            }
                        }
                    }
                }
                Step.TAG -> {
                    StepTitle("3. Tag (facultatif)")
                    Button(onClick = { showTags = !showTags }) {
                        Icon(Icons.Filled.Sell, null); Spacer(Modifier.width(8.dp)); Text("tag ?")
                    }
                    if (showTags) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            data.tags.forEach { tag ->
                                FilterChip(
                                    selected = tag.id in tagIds,
                                    onClick = { tagIds = if (tag.id in tagIds) tagIds - tag.id else tagIds + tag.id },
                                    label = { Text(tag.name, fontSize = 16.sp) },
                                )
                            }
                            AssistChip(
                                onClick = { tagEditor = true },
                                label = { Text("éditer tag") },
                                leadingIcon = { Icon(Icons.Filled.Edit, null, Modifier.size(18.dp)) },
                            )
                        }
                    }
                    Text(
                        "Appuyez sur « Terminer » pour enregistrer. Le tag pourra être ajouté ou modifié plus tard.",
                        color = Color.DarkGray, fontSize = 14.sp,
                    )
                }
            }
        }
    }

    if (step == Step.DAY) {
        val initial = (day ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { step = Step.DUE },
            confirmButton = {
                TextButton(
                    enabled = state.selectedDateMillis != null,
                    onClick = {
                        day = Instant.ofEpochMilli(state.selectedDateMillis!!).atZone(ZoneOffset.UTC).toLocalDate()
                        step = Step.TIME
                    },
                ) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { step = Step.DUE }) { Text("Retour") } },
        ) {
            DatePicker(state = state, showModeToggle = false)
        }
    }
    if (tagEditor) TagEditorDialog(data.tags) { tagEditor = false }
    if (confirmDelete && taskId != null) {
        ConfirmDialog(
            title = "Supprimer cette tâche ?",
            text = "« $text »",
            confirmLabel = "Supprimer",
            onConfirm = { Store.deleteTask(taskId); confirmDelete = false; onClose() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun StepTitle(t: String) {
    Text(t, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Navy)
}

@Composable
private fun Summary(text: String, due: Due?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F4F7)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text + (due?.let { " (${dueLabel(it)})" } ?: ""),
            fontSize = 17.sp,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun BigLetter(letter: String, label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.size(110.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(letter, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 14.sp)
        }
    }
}

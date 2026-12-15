package fr.recap.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

enum class TaskColor { GREEN, BLACK, YELLOW, RED }

private val FR = Locale.FRANCE

/**
 * Règles de couleur validées :
 * - tâche faite : vert
 * - tâche au jour (avec ou sans heure) : rouge la veille, le jour même et si dépassée ; sinon noir
 * - tâche au mois : surlignée en jaune dès la veille du 1er du mois, rouge à partir du 16 (et après) ; sinon noir
 */
fun colorOf(task: Task, today: LocalDate): TaskColor {
    if (task.done) return TaskColor.GREEN
    val due = LocalDate.ofEpochDay(task.due.epochDay)
    return when (task.due.kind) {
        DueKind.DAY, DueKind.TIME ->
            if (!today.isBefore(due.minusDays(1))) TaskColor.RED else TaskColor.BLACK
        DueKind.MONTH -> {
            val first = due.withDayOfMonth(1)
            when {
                !today.isBefore(first.withDayOfMonth(16)) -> TaskColor.RED
                !today.isBefore(first.minusDays(1)) -> TaskColor.YELLOW
                else -> TaskColor.BLACK
            }
        }
    }
}

/** Clé de tri chronologique : le mois avant les jours du mois, le jour entier avant les heures. */
fun sortKey(due: Due): Long {
    val sub = when (due.kind) {
        DueKind.MONTH -> 0
        DueKind.DAY -> 1
        DueKind.TIME -> 2 + (due.minutes ?: 0)
    }
    return due.epochDay * 2000 + sub
}

/** Tâches qui « débutent » le lendemain (pour la notification de la veille). */
fun tasksStartingOn(tasks: List<Task>, day: LocalDate): List<Task> =
    tasks.filter { !it.done && it.due.epochDay == day.toEpochDay() }
        .filter { it.due.kind != DueKind.MONTH || day.dayOfMonth == 1 }
        .sortedBy { sortKey(it.due) }

/** Filtre du Fil chrono : une tâche sans tag est toujours visible. */
fun matchesFilter(task: Task, selectedTags: Set<Long>): Boolean =
    selectedTags.isEmpty() || task.tagIds.isEmpty() || task.tagIds.any { it in selectedTags }

fun monthDue(ym: YearMonth) = Due(DueKind.MONTH, ym.atDay(1).toEpochDay())

fun monthName(month: Int): String =
    java.time.Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, FR)

fun formatDate(d: LocalDate): String =
    "%02d/%02d/%04d".format(d.dayOfMonth, d.monthValue, d.year)

fun formatMinutes(m: Int): String = "%dh%02d".format(m / 60, m % 60)

fun dueLabel(due: Due): String {
    val d = LocalDate.ofEpochDay(due.epochDay)
    return when (due.kind) {
        DueKind.DAY -> formatDate(d)
        DueKind.TIME -> formatDate(d) + " à " + formatMinutes(due.minutes ?: 0)
        DueKind.MONTH -> monthName(d.monthValue) + " " + d.year
    }
}

fun monthHeader(epochDay: Long): String {
    val d = LocalDate.ofEpochDay(epochDay)
    return monthName(d.monthValue).replaceFirstChar { it.uppercase() } + " " + d.year
}

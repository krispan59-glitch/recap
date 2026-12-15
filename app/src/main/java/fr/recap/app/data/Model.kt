package fr.recap.app.data

import kotlinx.serialization.Serializable

@Serializable
data class TaskList(
    val id: Long,
    val name: String,
    val createdAt: Long, // millisecondes
)

@Serializable
enum class DueKind { DAY, TIME, MONTH }

/**
 * Échéance d'une tâche.
 * - DAY : un jour, « prévue pour la journée »
 * - TIME : un jour avec une heure (minutes depuis minuit)
 * - MONTH : un mois entier (epochDay = 1er jour du mois)
 */
@Serializable
data class Due(
    val kind: DueKind,
    val epochDay: Long,
    val minutes: Int? = null,
)

@Serializable
data class Task(
    val id: Long,
    val listId: Long,
    val text: String,
    val done: Boolean = false,
    val due: Due,
    val tagIds: List<Long> = emptyList(),
    val createdAt: Long,
)

@Serializable
data class Tag(
    val id: Long,
    val name: String,
)

@Serializable
data class AppData(
    val format: String = "RECAP",
    val version: Int = 1,
    val lists: List<TaskList> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val tags: List<Tag> = DEFAULT_TAGS,
    val nextId: Long = 100,
) {
    companion object {
        val DEFAULT_TAGS = listOf(Tag(1, "Privé"), Tag(2, "Prof."), Tag(3, "Partenaires"))
    }
}

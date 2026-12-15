package fr.recap.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Stockage local de toutes les données dans un fichier JSON (sauvegardé par Android). */
object Store {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private lateinit var file: File
    private val _data = MutableStateFlow(AppData())
    val data: StateFlow<AppData> = _data

    @Synchronized
    fun init(context: Context) {
        if (::file.isInitialized) return
        file = File(context.filesDir, "recap.json")
        if (file.exists()) {
            runCatching { _data.value = json.decodeFromString(AppData.serializer(), file.readText()) }
        }
    }

    @Synchronized
    private fun update(block: (AppData) -> AppData) {
        val newData = block(_data.value)
        _data.value = newData
        val tmp = File(file.parentFile, "recap.json.tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), newData))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    // ---- Export / import ----
    fun exportText(): String = json.encodeToString(AppData.serializer(), _data.value)

    /** Lève une exception si le fichier n'est pas une sauvegarde RECAP'. */
    fun importText(text: String) {
        val imported = json.decodeFromString(AppData.serializer(), text)
        require(imported.format == "RECAP") { "Ce fichier n'est pas une sauvegarde RECAP'." }
        update { imported }
    }

    // ---- Listes ----
    /** Listes triées par création ; le numéro affiché est la position + 1. */
    fun sortedLists(d: AppData = _data.value) = d.lists.sortedWith(compareBy({ it.createdAt }, { it.id }))

    fun addList(name: String): Long {
        var id = 0L
        update { d ->
            id = d.nextId
            d.copy(lists = d.lists + TaskList(id, name.trim(), System.currentTimeMillis()), nextId = id + 1)
        }
        return id
    }

    fun renameList(id: Long, name: String) = update { d ->
        d.copy(lists = d.lists.map { if (it.id == id) it.copy(name = name.trim()) else it })
    }

    fun deleteList(id: Long) = update { d ->
        d.copy(lists = d.lists.filter { it.id != id }, tasks = d.tasks.filter { it.listId != id })
    }

    // ---- Tâches ----
    fun saveTask(id: Long?, listId: Long, text: String, due: Due?, tagIds: List<Long>) = update { d ->
        val finalDue = due ?: monthDue(YearMonth.from(LocalDate.now()))
        if (id == null) {
            val t = Task(d.nextId, listId, text.trim(), false, finalDue, tagIds, System.currentTimeMillis())
            d.copy(tasks = d.tasks + t, nextId = d.nextId + 1)
        } else {
            d.copy(tasks = d.tasks.map {
                if (it.id == id) it.copy(text = text.trim(), due = finalDue, tagIds = tagIds) else it
            })
        }
    }

    fun setDone(id: Long, done: Boolean) = update { d ->
        d.copy(tasks = d.tasks.map { if (it.id == id) it.copy(done = done) else it })
    }

    fun deleteTask(id: Long) = update { d -> d.copy(tasks = d.tasks.filter { it.id != id }) }

    // ---- Tags ----
    fun addTag(name: String): Long {
        var id = 0L
        update { d ->
            id = d.nextId
            d.copy(tags = d.tags + Tag(id, name.trim()), nextId = id + 1)
        }
        return id
    }

    fun renameTag(id: Long, name: String) = update { d ->
        d.copy(tags = d.tags.map { if (it.id == id) it.copy(name = name.trim()) else it })
    }

    fun deleteTag(id: Long) = update { d ->
        d.copy(
            tags = d.tags.filter { it.id != id },
            tasks = d.tasks.map { t -> if (id in t.tagIds) t.copy(tagIds = t.tagIds - id) else t },
        )
    }
}

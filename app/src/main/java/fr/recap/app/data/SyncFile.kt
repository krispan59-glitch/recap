package fr.recap.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns

/** Mémorise le fichier de synchronisation choisi (par ex. dans Google Drive). */
object SyncFile {
    private const val PREFS = "recap_sync"
    private const val KEY = "uri"

    fun get(context: Context): Uri? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)?.let(Uri::parse)

    fun set(context: Context, uri: Uri?) {
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }.onFailure {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, uri?.toString()).apply()
    }

    private const val KEY_LAST = "last_time"
    private const val KEY_LAST_KIND = "last_kind"

    /** Nom du fichier tel qu'affiché dans Drive (ex. « recap_synchro.json »). */
    fun displayName(context: Context, uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: "recap_synchro.json"

    /** Dernière synchronisation : (heure en millisecondes, "envoi" ou "réception"). */
    fun last(context: Context): Pair<Long, String>? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val t = p.getLong(KEY_LAST, 0L)
        return if (t == 0L) null else t to (p.getString(KEY_LAST_KIND, "") ?: "")
    }

    private fun markDone(context: Context, kind: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST, System.currentTimeMillis()).putString(KEY_LAST_KIND, kind).apply()
    }

    /** Envoi pour la synchronisation (met à jour la date de dernière synchro). */
    fun send(context: Context, uri: Uri) {
        write(context, uri)
        markDone(context, "envoi")
    }

    /** Réception pour la synchronisation. */
    fun receive(context: Context, uri: Uri) {
        read(context, uri)
        markDone(context, "réception")
    }

    fun write(context: Context, uri: Uri) {
        val bytes = Store.exportText().toByteArray(Charsets.UTF_8)
        val out = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri, "w")
            ?: error("Impossible d'écrire le fichier")
        out.use { it.write(bytes) }
    }

    fun read(context: Context, uri: Uri) {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Impossible de lire le fichier")
        Store.importText(text)
    }
}

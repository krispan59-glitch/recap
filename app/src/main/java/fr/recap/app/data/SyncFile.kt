package fr.recap.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri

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

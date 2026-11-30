package io.github.zeidibraheem.my_pdfs

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import java.io.File

/**
 * Reçoit les PDF envoyés par les autres applis : menu « Partager » et
 * « Ouvrir avec ».
 *
 * Cet écran n'a pas d'interface. Il copie chaque fichier reçu dans la boîte
 * d'arrivée de l'appli, puis ouvre My PDFs et se ferme. C'est la partie
 * Flutter qui importe ensuite ces fichiers dans la bibliothèque
 * (lib/data/shared_inbox.dart), au démarrage ou au retour dans l'appli.
 *
 * Les fichiers reçus viennent d'autres applis : ils ne sont jamais crus sur
 * parole. Le nom est nettoyé, la copie reste dans la boîte d'arrivée, et
 * l'appli vérifie que c'est bien un PDF avant de l'ajouter.
 */
class ReceiveActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            // Écran recréé pendant une copie : la première copie continue.
            finish()
            return
        }
        val uris = urisOf(intent)
        if (uris.isEmpty()) {
            Toast.makeText(applicationContext, "Aucun PDF reçu", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        Toast.makeText(applicationContext, "Ajout à My PDFs…", Toast.LENGTH_SHORT).show()

        // Copie en arrière-plan : un gros PDF peut prendre quelques secondes.
        Thread {
            val inbox = File(filesDir, INBOX_DIR)
            val copied = uris.withIndex().count { (index, uri) -> copy(uri, inbox, index) }
            runOnUiThread {
                val failed = uris.size - copied
                if (failed > 0) {
                    Toast.makeText(
                        applicationContext,
                        if (failed == 1) "1 fichier illisible" else "$failed fichiers illisibles",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                if (copied > 0) openApp()
                finish()
            }
        }.start()
    }

    /** Ouvre l'appli comme depuis son icône (même tâche, pas de doublon). */
    private fun openApp() {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        applicationContext.startActivity(launch)
    }

    private fun urisOf(intent: Intent?): List<Uri> {
        if (intent == null) return emptyList()
        val uris = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let { uris.add(it) }
            Intent.ACTION_SEND -> streamOf(intent)?.let { uris.add(it) }
            Intent.ACTION_SEND_MULTIPLE -> uris.addAll(streamsOf(intent))
        }
        // Certaines applis ne remplissent que la liste « clipData ».
        if (uris.isEmpty()) {
            intent.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i).uri?.let { uris.add(it) }
                }
            }
        }
        return uris.distinct().take(MAX_FILES)
    }

    @Suppress("DEPRECATION")
    private fun streamOf(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 34) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

    @Suppress("DEPRECATION")
    private fun streamsOf(intent: Intent): List<Uri> =
        if (Build.VERSION.SDK_INT >= 34) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        } ?: emptyList()

    /**
     * Copie un fichier dans son propre sous-dossier de la boîte d'arrivée,
     * sous son vrai nom (il devient le titre du livre). Le fichier porte
     * l'extension « .part » tant que la copie n'est pas finie.
     */
    private fun copy(uri: Uri, inbox: File, index: Int): Boolean {
        val batch = File(inbox, "${System.currentTimeMillis()}-$index")
        return try {
            if (!batch.mkdirs()) return false
            val name = fileNameOf(uri)
            val part = File(batch, "$name.part")
            val input = contentResolver.openInputStream(uri)
            if (input == null) {
                batch.deleteRecursively()
                return false
            }
            input.use { source -> part.outputStream().use { target -> source.copyTo(target) } }
            if (part.length() == 0L || !part.renameTo(File(batch, name))) {
                batch.deleteRecursively()
                false
            } else {
                true
            }
        } catch (e: Exception) {
            batch.deleteRecursively()
            false
        }
    }

    /** Nom affiché du fichier, nettoyé : pas de dossier, pas de caractère spécial. */
    private fun fileNameOf(uri: Uri): String {
        var name: String? = null
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            try {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (column >= 0 && cursor.moveToFirst()) name = cursor.getString(column)
                    }
            } catch (e: Exception) {
                // Nom inconnu : on prend la fin de l'adresse du fichier.
            }
        }
        var clean = (name ?: uri.lastPathSegment ?: "")
            .substringAfterLast('/')
            .replace(Regex("[\\\\:*?\"<>|\\p{Cntrl}]"), "_")
            .trim()
            .trimStart('.')
            .take(150)
        if (clean.isEmpty()) clean = "Document"
        if (!clean.lowercase().endsWith(".pdf")) clean += ".pdf"
        return clean
    }

    companion object {
        /** Même nom dans lib/data/shared_inbox.dart (SharedInbox.folderName). */
        const val INBOX_DIR = "partages"
        const val MAX_FILES = 50
    }
}

package io.github.naumanbutt2002.offlineassistant.chat

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import androidx.core.content.getSystemService
import io.github.naumanbutt2002.offlineassistant.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class ModelImportException(message: String) : Exception(message)

/**
 * Finds `.gguf` models in the app's two model folders and imports new ones.
 *
 * - `filesDir/models/`: models copied in through the system file picker.
 * - `getExternalFilesDir("models")`: the `adb push` target. It belongs to the app, so reading it needs
 *   no storage permission.
 */
class ModelStore(private val context: Context) {

    private val importDir = File(context.filesDir, "models")

    /** What to type after `adb push`. `/sdcard` is how adb users know the primary external storage. */
    @get:SuppressLint("SdCardPath")
    val adbPushPath: String get() = "/sdcard/Android/data/${context.packageName}/files/models/"

    /** All models, most recently modified first. Blocking; call on [Dispatchers.IO]. */
    fun scan(): List<ModelFile> {
        // getExternalFilesDir() also creates the folder, so `adb push` has somewhere to go.
        val folders = listOfNotNull(importDir to true, context.getExternalFilesDir("models")?.let { it to false })
        return folders
            .flatMap { (dir, imported) ->
                dir.listFiles { file -> file.isFile && file.name.endsWith(GGUF, ignoreCase = true) }
                    .orEmpty()
                    .map { it.toModelFile(imported) }
            }
            .sortedByDescending { it.lastModified }
    }

    /** Deletes a model file from either folder. Blocking. Returns false if the file is still there. */
    fun delete(model: ModelFile): Boolean {
        val file = File(model.path)
        val folders = listOfNotNull(importDir, context.getExternalFilesDir("models"))
        if (folders.none { file.parentFile?.canonicalPath == it.canonicalPath }) return false
        return file.delete() || !file.exists()
    }

    /** Removes leftovers of an import that was interrupted by process death. Blocking. */
    fun deletePartialImports() {
        importDir.listFiles { file -> file.name.endsWith(PARTIAL) }?.forEach(File::delete)
    }

    /**
     * Copies the document at [uri] into `filesDir/models/`. Cancellable: cancelling the calling
     * coroutine stops the copy and deletes the partial file.
     * Throws [ModelImportException] with a user-facing message, or [IOException].
     */
    suspend fun import(uri: Uri, onProgress: (ImportProgress) -> Unit): ModelFile = withContext(Dispatchers.IO) {
        val (displayName, totalBytes) = queryNameAndSize(uri)
        if (!displayName.endsWith(GGUF, ignoreCase = true)) {
            throw ModelImportException(context.getString(R.string.import_error_not_gguf, displayName))
        }
        val name = displayName.replace(UNSAFE_FILE_NAME_CHARS, "_")
        importDir.mkdirs()
        val target = File(importDir, name)
        if (totalBytes > 0 && target.length() == totalBytes) return@withContext target.toModelFile(imported = true)

        val freeBytes = freeBytes(importDir)
        if (totalBytes > 0 && freeBytes < totalBytes + FREE_SPACE_MARGIN_BYTES) {
            throw ModelImportException(
                context.getString(
                    R.string.import_error_no_space,
                    StatsFormatter.fileSize(totalBytes),
                    StatsFormatter.fileSize(freeBytes),
                ),
            )
        }

        val partial = File(importDir, name + PARTIAL)
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw ModelImportException(context.getString(R.string.import_error_open, displayName))
            input.use { source ->
                FileOutputStream(partial).use { sink ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    var copied = 0L
                    var reported = 0L
                    onProgress(ImportProgress(name, 0, totalBytes))
                    while (true) {
                        ensureActive()
                        val read = source.read(buffer)
                        if (read < 0) break
                        sink.write(buffer, 0, read)
                        copied += read
                        if (copied - reported >= PROGRESS_STEP_BYTES) {
                            reported = copied
                            onProgress(ImportProgress(name, copied, totalBytes))
                        }
                    }
                    sink.fd.sync()
                    onProgress(ImportProgress(name, copied, totalBytes))
                }
            }
            if (!partial.renameTo(target)) throw IOException("Could not move ${partial.name} into place")
            target.toModelFile(imported = true)
        } catch (e: Throwable) {
            partial.delete()
            throw e
        }
    }

    /** Free space including cache the system would clear for us. */
    private fun freeBytes(dir: File): Long {
        val storage = context.getSystemService<StorageManager>() ?: return dir.usableSpace
        return try {
            storage.getAllocatableBytes(storage.getUuidForPath(dir))
        } catch (e: IOException) {
            dir.usableSpace
        }
    }

    private fun queryNameAndSize(uri: Uri): Pair<String, Long> {
        val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        context.contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0)
                val size = if (cursor.isNull(1)) -1L else cursor.getLong(1)
                if (!name.isNullOrBlank()) return name to size
            }
        }
        return (uri.lastPathSegment?.substringAfterLast('/') ?: "model") to -1L
    }

    private fun File.toModelFile(imported: Boolean) = ModelFile(
        path = absolutePath,
        name = name,
        sizeBytes = length(),
        lastModified = lastModified(),
        imported = imported,
    )

    private companion object {
        const val GGUF = ".gguf"
        const val PARTIAL = ".part"
        const val BUFFER_BYTES = 1 shl 20
        const val PROGRESS_STEP_BYTES = 8L shl 20
        const val FREE_SPACE_MARGIN_BYTES = 64L shl 20
        val UNSAFE_FILE_NAME_CHARS = Regex("[^A-Za-z0-9._-]")
    }
}

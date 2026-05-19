package com.example.simpleemployeemanagementapp.media

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument
import com.example.simpleemployeemanagementapp.platform.AndroidMediaPickerHost
import com.example.simpleemployeemanagementapp.platform.PickedImage
import kotlinx.coroutines.CompletableDeferred
import java.io.File

class ActivityMediaPickerHost(
    private val activity: ComponentActivity,
) : AndroidMediaPickerHost {

    private var photoDeferred: CompletableDeferred<PickedImage?>? = null
    private var galleryDeferred: CompletableDeferred<PickedImage?>? = null
    private var resumeDeferred: CompletableDeferred<ResumeDocument?>? = null
    private var pendingCameraFile: File? = null

    private val cameraLauncher = activity.registerForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val deferred = photoDeferred
        val file = pendingCameraFile
        photoDeferred = null
        pendingCameraFile = null
        if (success && file != null && file.length() > 0L) {
            deferred?.complete(PickedImage(file.absolutePath))
        } else {
            file?.delete()
            deferred?.complete(null)
        }
    }

    private val galleryLauncher = activity.registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val deferred = galleryDeferred
        galleryDeferred = null
        if (uri == null) {
            deferred?.complete(null)
            return@registerForActivityResult
        }
        val copied = copyToPrivate(uri, "profile_images", ".jpg")
        deferred?.complete(copied?.let { PickedImage(it.absolutePath) })
    }

    private val resumeLauncher = activity.registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val deferred = resumeDeferred
        resumeDeferred = null
        if (uri == null) {
            deferred?.complete(null)
            return@registerForActivityResult
        }
        val meta = readMetadata(uri)
        val ext = pickExtension(meta.mime, meta.name)
        val copied = copyToPrivate(uri, "resumes", ext)
        deferred?.complete(
            copied?.let {
                ResumeDocument(
                    path = it.absolutePath,
                    name = meta.name ?: it.name,
                    sizeBytes = it.length(),
                    mimeType = meta.mime ?: "application/octet-stream",
                )
            },
        )
    }

    override suspend fun takePhoto(): PickedImage? {
        val file = createOutputFile("profile_images", ".jpg")
        val uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            file,
        )
        pendingCameraFile = file
        val deferred = CompletableDeferred<PickedImage?>()
        photoDeferred = deferred
        cameraLauncher.launch(uri)
        return deferred.await()
    }

    override suspend fun chooseImage(): PickedImage? {
        val deferred = CompletableDeferred<PickedImage?>()
        galleryDeferred = deferred
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
        return deferred.await()
    }

    override suspend fun chooseResume(): ResumeDocument? {
        val deferred = CompletableDeferred<ResumeDocument?>()
        resumeDeferred = deferred
        resumeLauncher.launch(RESUME_MIME_TYPES)
        return deferred.await()
    }

    private fun createOutputFile(subdir: String, extension: String): File {
        val dir = File(activity.filesDir, subdir).apply { mkdirs() }
        return File(dir, "${System.currentTimeMillis()}$extension")
    }

    private fun copyToPrivate(uri: Uri, subdir: String, extension: String): File? = runCatching {
        val target = createOutputFile(subdir, extension)
        activity.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.takeIf { it.length() > 0L }
    }.getOrNull()

    private data class Metadata(val name: String?, val mime: String?)

    private fun readMetadata(uri: Uri): Metadata {
        val mime = activity.contentResolver.getType(uri)
        var name: String? = null
        activity.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { c ->
            if (c.moveToFirst()) {
                val index = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = c.getString(index)
            }
        }
        return Metadata(name, mime)
    }

    private fun pickExtension(mime: String?, name: String?): String {
        val fromName = name?.substringAfterLast('.', missingDelimiterValue = "")
        if (!fromName.isNullOrBlank()) return ".$fromName"
        return when (mime) {
            "application/pdf" -> ".pdf"
            "application/msword" -> ".doc"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx"
            else -> ""
        }
    }

    private companion object {
        val RESUME_MIME_TYPES = arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        )
    }
}

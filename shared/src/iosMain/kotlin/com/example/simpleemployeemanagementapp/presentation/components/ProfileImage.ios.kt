package com.example.simpleemployeemanagementapp.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Composable
actual fun ProfileImage(
    path: String,
    modifier: Modifier,
    contentDescription: String?,
): Boolean {
    val bitmap: ImageBitmap? = remember(path) { decodeIosImage(path) }
    if (bitmap == null) return false
    Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
    return true
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun decodeIosImage(path: String): ImageBitmap? = runCatching {
    if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return@runCatching null
    val uiImage = UIImage(contentsOfFile = path) ?: return@runCatching null
    val data: NSData = UIImageJPEGRepresentation(uiImage, 0.92) ?: return@runCatching null
    val length = data.length.toInt()
    if (length <= 0) return@runCatching null
    val bytes = ByteArray(length)
    bytes.usePinned { pinned ->
        platform.posix.memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
}.getOrNull()

package com.example.simpleemployeemanagementapp.presentation.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File

@Composable
actual fun ProfileImage(
    path: String,
    modifier: Modifier,
    contentDescription: String?,
): Boolean {
    val bitmap = remember(path) {
        runCatching {
            val file = File(path)
            if (!file.exists() || file.length() == 0L) return@runCatching null
            BitmapFactory.decodeFile(path)?.asImageBitmap()
        }.getOrNull()
    } ?: return false

    Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
    return true
}

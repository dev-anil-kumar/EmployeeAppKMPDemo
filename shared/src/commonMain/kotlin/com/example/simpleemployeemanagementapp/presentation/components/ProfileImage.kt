package com.example.simpleemployeemanagementapp.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Renders the image at [path] on the active platform.
 * Returns `false` if the image could not be loaded (caller should show a fallback).
 */
@Composable
expect fun ProfileImage(
    path: String,
    modifier: Modifier,
    contentDescription: String? = null,
): Boolean

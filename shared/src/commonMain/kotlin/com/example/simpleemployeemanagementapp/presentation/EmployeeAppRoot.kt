package com.example.simpleemployeemanagementapp.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.simpleemployeemanagementapp.presentation.detail.EmployeeDetailRoot
import com.example.simpleemployeemanagementapp.presentation.form.EmployeeFormRoot
import com.example.simpleemployeemanagementapp.presentation.list.EmployeeListRoot
import com.example.simpleemployeemanagementapp.presentation.theme.EmployeeTheme

private sealed interface AppRoute {
    val depth: Int
    data object List : AppRoute { override val depth = 0 }
    data class Form(val employeeId: Long?) : AppRoute { override val depth = 2 }
    data class Detail(val employeeId: Long) : AppRoute { override val depth = 1 }
}

@Composable
fun EmployeeAppRoot() {
    var route by remember { mutableStateOf<AppRoute>(AppRoute.List) }
    val snackbarHostState = remember { SnackbarHostState() }

    EmployeeTheme {
        // imePadding lifts the entire Compose root above the soft keyboard on both platforms.
        // (iOS host already uses `.ignoresSafeArea(.keyboard)` so the inset flows through to Compose.)
        Surface(Modifier.fillMaxSize().imePadding(), color = MaterialTheme.colorScheme.background) {
            // Slide-in from the right when navigating deeper; slide-out to the right when going back.
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    val forward = targetState.depth > initialState.depth
                    val direction = if (forward) 1 else -1
                    (slideInHorizontally { full -> direction * full } + fadeIn()) togetherWith
                        (slideOutHorizontally { full -> -direction * full } + fadeOut())
                },
                label = "AppRoute",
            ) { current ->
                when (current) {
                    AppRoute.List -> EmployeeListRoot(
                        snackbarHostState = snackbarHostState,
                        onNavigateToAdd = { route = AppRoute.Form(null) },
                        onNavigateToEdit = { route = AppRoute.Form(it) },
                        onNavigateToDetail = { route = AppRoute.Detail(it) },
                    )
                    is AppRoute.Form -> EmployeeFormRoot(
                        employeeId = current.employeeId,
                        snackbarHostState = snackbarHostState,
                        onBack = { route = AppRoute.List },
                    )
                    is AppRoute.Detail -> EmployeeDetailRoot(
                        employeeId = current.employeeId,
                        onBack = { route = AppRoute.List },
                        onEdit = { route = AppRoute.Form(it) },
                    )
                }
            }
        }
    }
}

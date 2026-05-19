package com.example.simpleemployeemanagementapp

import androidx.compose.ui.window.ComposeUIViewController
import com.example.simpleemployeemanagementapp.di.employeeAppModule
import com.example.simpleemployeemanagementapp.di.employeePlatformModule
import com.example.simpleemployeemanagementapp.presentation.EmployeeAppRoot
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatformTools
import platform.UIKit.UIViewController

/** Called once from Swift before the first view is requested. */
fun doInitKoin() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin {
            modules(employeePlatformModule, employeeAppModule)
        }
    }
}

/** SwiftUI host obtains this controller via `UIViewControllerRepresentable`. */
fun EmployeeAppViewController(): UIViewController = ComposeUIViewController {
    EmployeeAppRoot()
}

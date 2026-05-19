package com.example.simpleemployeemanagementapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.simpleemployeemanagementapp.di.employeeAppModule
import com.example.simpleemployeemanagementapp.di.employeePlatformModule
import com.example.simpleemployeemanagementapp.media.ActivityMediaPickerHost
import com.example.simpleemployeemanagementapp.platform.AndroidMediaPickerRegistry
import com.example.simpleemployeemanagementapp.presentation.EmployeeAppRoot
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class MainActivity : ComponentActivity() {

    private lateinit var mediaHost: ActivityMediaPickerHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@MainActivity)
                modules(employeePlatformModule, employeeAppModule)
            }
        }
        mediaHost = ActivityMediaPickerHost(this)
        AndroidMediaPickerRegistry.host = mediaHost

        enableEdgeToEdge()
        setContent { EmployeeAppRoot() }
    }

    override fun onDestroy() {
        if (AndroidMediaPickerRegistry.host === mediaHost) {
            AndroidMediaPickerRegistry.host = null
        }
        super.onDestroy()
    }
}

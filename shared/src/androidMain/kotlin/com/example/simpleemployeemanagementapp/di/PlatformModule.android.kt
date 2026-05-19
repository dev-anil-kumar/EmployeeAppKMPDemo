package com.example.simpleemployeemanagementapp.di

import com.example.simpleemployeemanagementapp.data.local.DatabaseDriverFactory
import com.example.simpleemployeemanagementapp.platform.AndroidEmployeeMediaPicker
import com.example.simpleemployeemanagementapp.platform.EmployeeMediaPicker
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

actual val employeePlatformModule: Module = module {
    single { DatabaseDriverFactory(androidContext()) }
    singleOf(::AndroidEmployeeMediaPicker) bind EmployeeMediaPicker::class
}

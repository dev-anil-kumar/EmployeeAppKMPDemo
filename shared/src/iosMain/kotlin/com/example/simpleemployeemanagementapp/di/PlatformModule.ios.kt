package com.example.simpleemployeemanagementapp.di

import com.example.simpleemployeemanagementapp.data.local.DatabaseDriverFactory
import com.example.simpleemployeemanagementapp.platform.EmployeeMediaPicker
import com.example.simpleemployeemanagementapp.platform.IosEmployeeMediaPicker
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

actual val employeePlatformModule: Module = module {
    single { DatabaseDriverFactory() }
    singleOf(::IosEmployeeMediaPicker) bind EmployeeMediaPicker::class
}

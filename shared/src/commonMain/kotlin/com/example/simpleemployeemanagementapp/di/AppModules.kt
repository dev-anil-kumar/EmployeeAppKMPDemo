package com.example.simpleemployeemanagementapp.di

import com.example.simpleemployeemanagementapp.data.local.EmployeeLocalDataSource
import com.example.simpleemployeemanagementapp.data.repository.EmployeeRepositoryImpl
import com.example.simpleemployeemanagementapp.domain.algorithms.DuplicateEmployeeIndex
import com.example.simpleemployeemanagementapp.domain.algorithms.TopEarnersHeap
import com.example.simpleemployeemanagementapp.domain.repository.EmployeeRepository
import com.example.simpleemployeemanagementapp.domain.useCase.BuildEmployeeListUseCase
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormValidator
import com.example.simpleemployeemanagementapp.presentation.detail.EmployeeDetailViewModel
import com.example.simpleemployeemanagementapp.presentation.form.EmployeeFormViewModel
import com.example.simpleemployeemanagementapp.presentation.list.EmployeeListViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

expect val employeePlatformModule: Module

val employeeAppModule = module {
    singleOf(::EmployeeLocalDataSource)
    singleOf(::EmployeeRepositoryImpl) bind EmployeeRepository::class
    singleOf(::EmployeeFormValidator)
    singleOf(::DuplicateEmployeeIndex)
    singleOf(::TopEarnersHeap)
    singleOf(::BuildEmployeeListUseCase)
    viewModelOf(::EmployeeListViewModel)
    viewModelOf(::EmployeeFormViewModel)
    viewModelOf(::EmployeeDetailViewModel)
}

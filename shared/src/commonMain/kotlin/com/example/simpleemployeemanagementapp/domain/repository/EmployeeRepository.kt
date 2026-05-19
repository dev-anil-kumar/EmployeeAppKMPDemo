package com.example.simpleemployeemanagementapp.domain.repository

import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.util.AppResult
import kotlinx.coroutines.flow.Flow

interface EmployeeRepository {
    fun observeEmployees(): Flow<List<Employee>>
    suspend fun getEmployee(id: Long): Employee?
    suspend fun insertEmployee(employee: Employee): AppResult<Employee>
    suspend fun updateEmployee(employee: Employee): AppResult<Employee>
    suspend fun deleteEmployee(id: Long): AppResult<Employee>
    suspend fun restoreEmployee(employee: Employee): AppResult<Employee>
}


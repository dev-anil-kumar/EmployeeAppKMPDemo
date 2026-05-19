package com.example.simpleemployeemanagementapp.data.repository

import com.example.simpleemployeemanagementapp.data.local.EmployeeLocalDataSource
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.repository.EmployeeRepository
import com.example.simpleemployeemanagementapp.domain.util.AppResult
import com.example.simpleemployeemanagementapp.domain.util.appResult
import kotlinx.coroutines.flow.Flow

class EmployeeRepositoryImpl(
    private val local: EmployeeLocalDataSource,
) : EmployeeRepository {

    override fun observeEmployees(): Flow<List<Employee>> = local.observeEmployees()

    override suspend fun getEmployee(id: Long): Employee? = local.getEmployee(id)

    override suspend fun insertEmployee(employee: Employee): AppResult<Employee> =
        appResult("Could not save employee.") { local.insert(employee) }

    override suspend fun updateEmployee(employee: Employee): AppResult<Employee> =
        appResult("Employee not found.") { local.update(employee) }

    override suspend fun deleteEmployee(id: Long): AppResult<Employee> =
        appResult("Employee not found.") { local.delete(id) }

    override suspend fun restoreEmployee(employee: Employee): AppResult<Employee> =
        appResult("Could not restore employee.") { local.restore(employee) }
}

package com.example.simpleemployeemanagementapp.domain.useCase

import com.example.simpleemployeemanagementapp.domain.algorithms.TopEarnersHeap
import com.example.simpleemployeemanagementapp.domain.model.ActiveStatusFilter
import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.DepartmentSummary
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.EmployeeFilters
import com.example.simpleemployeemanagementapp.domain.model.EmployeeSortOption

data class EmployeeListInputs(
    val query: String,
    val filters: EmployeeFilters,
    val sort: EmployeeSortOption,
    val topEarnersCount: Int,
)

data class EmployeeListProjection(
    val filtered: List<Employee>,
    val topEarners: List<Employee>,
    val departmentSummary: List<DepartmentSummary>,
    val totalEmployees: Int,
)

/**
 * Projects the full employee list into the list-screen shape:
 * search → filter → sort, top-N earners, and per-department summary.
 */
class BuildEmployeeListUseCase(
    private val topEarnersHeap: TopEarnersHeap,
) {
    operator fun invoke(employees: List<Employee>, inputs: EmployeeListInputs): EmployeeListProjection {
        val filtered = employees
            .applySearch(inputs.query)
            .applyFilters(inputs.filters)
            .applySort(inputs.sort)
        return EmployeeListProjection(
            filtered = filtered,
            topEarners = topEarnersHeap.topNBySalary(employees, inputs.topEarnersCount),
            departmentSummary = employees.departmentSummary(),
            totalEmployees = employees.size,
        )
    }

    private fun List<Employee>.applySearch(rawQuery: String): List<Employee> {
        val q = rawQuery.trim()
        if (q.isBlank()) return this
        return filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.department.label.contains(q, ignoreCase = true)
        }
    }

    private fun List<Employee>.applyFilters(filters: EmployeeFilters): List<Employee> = filter { employee ->
        val deptOk = filters.departments.isEmpty() || employee.department in filters.departments
        val typeOk = filters.employmentTypes.isEmpty() || employee.employmentType in filters.employmentTypes
        val activeOk = when (filters.activeStatus) {
            ActiveStatusFilter.All -> true
            ActiveStatusFilter.Active -> employee.isActive
            ActiveStatusFilter.Inactive -> !employee.isActive
        }
        deptOk && typeOk && activeOk
    }

    private fun List<Employee>.applySort(option: EmployeeSortOption): List<Employee> = when (option) {
        EmployeeSortOption.NameAz -> sortedBy { it.fullName.lowercase() }
        EmployeeSortOption.NameZa -> sortedByDescending { it.fullName.lowercase() }
        EmployeeSortOption.JoiningNewest -> sortedByDescending { it.joiningDateEpochMillis }
        EmployeeSortOption.JoiningOldest -> sortedBy { it.joiningDateEpochMillis }
        EmployeeSortOption.SalaryHighLow -> sortedByDescending { it.salary }
        EmployeeSortOption.SalaryLowHigh -> sortedBy { it.salary }
    }

    private fun List<Employee>.departmentSummary(): List<DepartmentSummary> =
        Department.entries.mapNotNull { department ->
            val members = filter { it.department == department }
            if (members.isEmpty()) return@mapNotNull null
            DepartmentSummary(
                department = department,
                employeeCount = members.size,
                activeCount = members.count { it.isActive },
                averageSalary = members.map { it.salary }.average(),
            )
        }
}

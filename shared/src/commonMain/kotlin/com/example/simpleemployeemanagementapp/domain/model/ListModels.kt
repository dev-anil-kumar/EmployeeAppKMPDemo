package com.example.simpleemployeemanagementapp.domain.model

enum class EmployeeSortOption(val label: String) {
    NameAz("Name A-Z"),
    NameZa("Name Z-A"),
    JoiningNewest("Joining Date Newest"),
    JoiningOldest("Joining Date Oldest"),
    SalaryHighLow("Salary High-Low"),
    SalaryLowHigh("Salary Low-High"),
}

data class EmployeeFilters(
    val departments: Set<Department> = emptySet(),
    val activeStatus: ActiveStatusFilter = ActiveStatusFilter.All,
    val employmentTypes: Set<EmploymentType> = emptySet(),
) {
    val activeCount: Int
        get() = departments.size +
            employmentTypes.size +
            if (activeStatus == ActiveStatusFilter.All) 0 else 1
}

enum class ActiveStatusFilter(val label: String) {
    All("All"),
    Active("Active"),
    Inactive("Inactive"),
}

data class DepartmentSummary(
    val department: Department,
    val employeeCount: Int,
    val activeCount: Int,
    val averageSalary: Double,
)


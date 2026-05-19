package com.example.simpleemployeemanagementapp.presentation.list

import com.example.simpleemployeemanagementapp.domain.model.ActiveStatusFilter
import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.DepartmentSummary
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.EmployeeFilters
import com.example.simpleemployeemanagementapp.domain.model.EmployeeSortOption
import com.example.simpleemployeemanagementapp.domain.model.EmploymentType

data class EmployeeListState(
    val employees: List<Employee> = emptyList(),
    val pagedEmployees: List<Employee> = emptyList(),
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val topEarners: List<Employee> = emptyList(),
    val departmentSummary: List<DepartmentSummary> = emptyList(),
    val query: String = "",
    val filters: EmployeeFilters = EmployeeFilters(),
    val sortOption: EmployeeSortOption = EmployeeSortOption.NameAz,
    val topEarnersCount: Int = 5,
    val overlay: EmployeeListOverlay = EmployeeListOverlay.None,
    val isLoading: Boolean = true,
    val hasAnyEmployees: Boolean = false,
) {
    val hasActiveSearch: Boolean get() = query.isNotBlank()
    val hasActiveFilters: Boolean get() = filters.activeCount > 0

    val canGoPrevious: Boolean get() = currentPage > 1
    val canGoNext: Boolean get() = currentPage < totalPages

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}

sealed interface EmployeeListOverlay {
    data object None : EmployeeListOverlay
    data object Filters : EmployeeListOverlay
    data object SortOptions : EmployeeListOverlay
    data class ConfirmDelete(val employee: Employee) : EmployeeListOverlay
    data class ContextMenu(val employee: Employee) : EmployeeListOverlay
}

sealed interface EmployeeListAction {
    data class SearchChanged(val query: String) : EmployeeListAction
    data class SortSelected(val option: EmployeeSortOption) : EmployeeListAction
    data class DepartmentToggled(val department: Department) : EmployeeListAction
    data class EmploymentTypeToggled(val type: EmploymentType) : EmployeeListAction
    data class ActiveStatusSelected(val status: ActiveStatusFilter) : EmployeeListAction
    data class TopEarnersCountChanged(val count: Int) : EmployeeListAction
    data object OpenFilters : EmployeeListAction
    data object OpenSort : EmployeeListAction
    data object ClearFilters : EmployeeListAction
    data object DismissOverlay : EmployeeListAction
    data class LongPressEmployee(val employee: Employee) : EmployeeListAction
    data class RequestDelete(val employee: Employee) : EmployeeListAction
    data class ConfirmDelete(val employee: Employee) : EmployeeListAction
    data object UndoDelete : EmployeeListAction
    data object AddEmployee : EmployeeListAction
    data class EditEmployee(val employeeId: Long) : EmployeeListAction
    data class ViewEmployee(val employeeId: Long) : EmployeeListAction
    data object NextPage : EmployeeListAction
    data object PreviousPage : EmployeeListAction
}

sealed interface EmployeeListEvent {
    data object NavigateToAdd : EmployeeListEvent
    data class NavigateToEdit(val employeeId: Long) : EmployeeListEvent
    data class NavigateToDetail(val employeeId: Long) : EmployeeListEvent
    data class ShowSnackbar(val message: String, val undoable: Boolean = false) : EmployeeListEvent
}

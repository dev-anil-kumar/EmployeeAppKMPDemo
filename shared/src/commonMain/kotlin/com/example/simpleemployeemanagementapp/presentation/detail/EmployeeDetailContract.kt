package com.example.simpleemployeemanagementapp.presentation.detail

import com.example.simpleemployeemanagementapp.domain.model.Employee

data class EmployeeDetailState(
    val employee: Employee? = null,
    val isLoading: Boolean = true,
)

sealed interface EmployeeDetailAction {
    data class Load(val employeeId: Long) : EmployeeDetailAction
    data object Edit : EmployeeDetailAction
    data object Back : EmployeeDetailAction
}

sealed interface EmployeeDetailEvent {
    data class NavigateToEdit(val employeeId: Long) : EmployeeDetailEvent
    data object NavigateBack : EmployeeDetailEvent
}

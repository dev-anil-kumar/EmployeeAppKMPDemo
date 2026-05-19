package com.example.simpleemployeemanagementapp.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.simpleemployeemanagementapp.domain.repository.EmployeeRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EmployeeDetailViewModel(
    repository: EmployeeRepository,
) : ViewModel() {

    private val employeeId = MutableStateFlow<Long?>(null)

    private val events = Channel<EmployeeDetailEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    val state: StateFlow<EmployeeDetailState> = combine(
        employeeId.filterNotNull(),
        repository.observeEmployees(),
    ) { id, employees ->
        EmployeeDetailState(
            employee = employees.firstOrNull { it.id == id },
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), EmployeeDetailState())

    fun onAction(action: EmployeeDetailAction) {
        when (action) {
            is EmployeeDetailAction.Load -> employeeId.value = action.employeeId
            EmployeeDetailAction.Edit -> emit { id -> EmployeeDetailEvent.NavigateToEdit(id) }
            EmployeeDetailAction.Back -> viewModelScope.launch { events.send(EmployeeDetailEvent.NavigateBack) }
        }
    }

    private inline fun emit(crossinline build: (Long) -> EmployeeDetailEvent) {
        val id = employeeId.value ?: return
        viewModelScope.launch { events.send(build(id)) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

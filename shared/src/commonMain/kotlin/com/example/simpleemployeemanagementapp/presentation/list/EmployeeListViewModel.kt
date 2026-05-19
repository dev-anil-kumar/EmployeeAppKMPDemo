package com.example.simpleemployeemanagementapp.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.simpleemployeemanagementapp.domain.algorithms.TopEarnersHeap
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.EmployeeFilters
import com.example.simpleemployeemanagementapp.domain.model.EmployeeSortOption
import com.example.simpleemployeemanagementapp.domain.repository.EmployeeRepository
import com.example.simpleemployeemanagementapp.domain.useCase.BuildEmployeeListUseCase
import com.example.simpleemployeemanagementapp.domain.useCase.EmployeeListInputs
import com.example.simpleemployeemanagementapp.domain.useCase.EmployeeListProjection
import com.example.simpleemployeemanagementapp.domain.util.AppResult
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

@OptIn(FlowPreview::class)
class EmployeeListViewModel(
    private val repository: EmployeeRepository,
    private val buildList: BuildEmployeeListUseCase,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(EmployeeFilters())
    private val sortOption = MutableStateFlow(EmployeeSortOption.NameAz)
    private val topEarnersCount = MutableStateFlow(TopEarnersHeap.DEFAULT_TOP_COUNT)
    private val overlay = MutableStateFlow<EmployeeListOverlay>(EmployeeListOverlay.None)
    private val currentPage = MutableStateFlow(1)

    // Single-slot undo: a delete writes here; the snackbar Undo action consumes it.
    private var lastDeleted: Employee? = null

    private val events = Channel<EmployeeListEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    // Search → filter → sort + top-earners + department-summary. Recomputes only when employees or inputs change.
    private val projection: StateFlow<Pair<EmployeeListInputs, EmployeeListProjection>> = combine(
        repository.observeEmployees(),
        combine(query.debounce(SEARCH_DEBOUNCE_MS), filters, sortOption, topEarnersCount, ::EmployeeListInputs),
    ) { all, inputs -> inputs to buildList(all, inputs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), EMPTY_PROJECTION)

    // Final state — page slicing layered on top so pagination never re-runs the projection.
    val state: StateFlow<EmployeeListState> = combine(projection, overlay, currentPage) { (inputs, p), overlay, page ->
        val totalPages = max(1, (p.filtered.size + PAGE_SIZE - 1) / PAGE_SIZE)
        val clampedPage = page.coerceIn(1, totalPages)
        val fromIndex = (clampedPage - 1) * PAGE_SIZE
        val toIndex = min(fromIndex + PAGE_SIZE, p.filtered.size)
        val pageItems = if (p.filtered.isEmpty()) emptyList() else p.filtered.subList(fromIndex, toIndex)

        EmployeeListState(
            employees = p.filtered,
            pagedEmployees = pageItems,
            currentPage = clampedPage,
            totalPages = totalPages,
            topEarners = p.topEarners,
            departmentSummary = p.departmentSummary,
            query = inputs.query,
            filters = inputs.filters,
            sortOption = inputs.sort,
            topEarnersCount = inputs.topEarnersCount,
            overlay = overlay,
            isLoading = false,
            hasAnyEmployees = p.totalEmployees > 0,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), EmployeeListState())

    fun onAction(action: EmployeeListAction) {
        when (action) {
            is EmployeeListAction.SearchChanged -> {
                query.value = action.query
                currentPage.value = 1
            }
            is EmployeeListAction.SortSelected -> {
                sortOption.value = action.option
                currentPage.value = 1
                overlay.value = EmployeeListOverlay.None
            }
            is EmployeeListAction.DepartmentToggled -> {
                filters.update { it.copy(departments = it.departments.toggle(action.department)) }
                currentPage.value = 1
            }
            is EmployeeListAction.EmploymentTypeToggled -> {
                filters.update { it.copy(employmentTypes = it.employmentTypes.toggle(action.type)) }
                currentPage.value = 1
            }
            is EmployeeListAction.ActiveStatusSelected -> {
                filters.update { it.copy(activeStatus = action.status) }
                currentPage.value = 1
            }
            is EmployeeListAction.TopEarnersCountChanged ->
                topEarnersCount.value = action.count.coerceIn(1, TopEarnersHeap.MAX_TOP_COUNT)
            EmployeeListAction.OpenFilters -> overlay.value = EmployeeListOverlay.Filters
            EmployeeListAction.OpenSort -> overlay.value = EmployeeListOverlay.SortOptions
            EmployeeListAction.ClearFilters -> {
                filters.value = EmployeeFilters()
                currentPage.value = 1
            }
            EmployeeListAction.DismissOverlay -> overlay.value = EmployeeListOverlay.None
            is EmployeeListAction.LongPressEmployee -> overlay.value = EmployeeListOverlay.ContextMenu(action.employee)
            is EmployeeListAction.RequestDelete -> overlay.value = EmployeeListOverlay.ConfirmDelete(action.employee)
            is EmployeeListAction.ConfirmDelete -> deleteEmployee(action.employee)
            EmployeeListAction.UndoDelete -> undoDelete()
            EmployeeListAction.AddEmployee -> emit(EmployeeListEvent.NavigateToAdd)
            is EmployeeListAction.EditEmployee -> emit(EmployeeListEvent.NavigateToEdit(action.employeeId))
            is EmployeeListAction.ViewEmployee -> emit(EmployeeListEvent.NavigateToDetail(action.employeeId))
            EmployeeListAction.NextPage -> currentPage.update { it + 1 }
            EmployeeListAction.PreviousPage -> currentPage.update { max(1, it - 1) }
        }
    }

    private fun deleteEmployee(employee: Employee) {
        overlay.value = EmployeeListOverlay.None
        viewModelScope.launch {
            when (val result = repository.deleteEmployee(employee.id)) {
                is AppResult.Success -> {
                    lastDeleted = result.data
                    events.send(EmployeeListEvent.ShowSnackbar("Employee deleted.", undoable = true))
                }
                is AppResult.Error -> events.send(EmployeeListEvent.ShowSnackbar(result.message))
            }
        }
    }

    private fun undoDelete() {
        val employee = lastDeleted ?: run {
            emit(EmployeeListEvent.ShowSnackbar("Nothing to undo."))
            return
        }
        lastDeleted = null
        viewModelScope.launch {
            when (val result = repository.restoreEmployee(employee)) {
                is AppResult.Success -> events.send(EmployeeListEvent.ShowSnackbar("Employee restored."))
                is AppResult.Error -> events.send(EmployeeListEvent.ShowSnackbar(result.message))
            }
        }
    }

    private fun emit(event: EmployeeListEvent) {
        viewModelScope.launch { events.send(event) }
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
        const val STOP_TIMEOUT_MS = 5_000L
        const val PAGE_SIZE = EmployeeListState.DEFAULT_PAGE_SIZE

        val EMPTY_PROJECTION: Pair<EmployeeListInputs, EmployeeListProjection> =
            EmployeeListInputs(
                query = "",
                filters = EmployeeFilters(),
                sort = EmployeeSortOption.NameAz,
                topEarnersCount = TopEarnersHeap.DEFAULT_TOP_COUNT,
            ) to EmployeeListProjection(emptyList(), emptyList(), emptyList(), totalEmployees = 0)
    }
}

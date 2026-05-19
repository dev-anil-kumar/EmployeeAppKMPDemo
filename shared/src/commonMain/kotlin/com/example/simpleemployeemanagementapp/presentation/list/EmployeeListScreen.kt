package com.example.simpleemployeemanagementapp.presentation.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.simpleemployeemanagementapp.domain.model.DepartmentSummary
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.EmployeeSortOption
import com.example.simpleemployeemanagementapp.presentation.components.EmployeeFilterSheet
import com.example.simpleemployeemanagementapp.presentation.components.ProfileImage
import com.example.simpleemployeemanagementapp.presentation.util.ObserveAsEvents
import com.example.simpleemployeemanagementapp.presentation.util.formatCurrency
import com.example.simpleemployeemanagementapp.presentation.util.formatDate
import com.example.simpleemployeemanagementapp.presentation.util.initials
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeListRoot(
    snackbarHostState: SnackbarHostState,
    onNavigateToAdd: () -> Unit,
    onNavigateToEdit: (Long) -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    viewModel: EmployeeListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    ObserveAsEvents(viewModel.eventFlow) { event ->
        when (event) {
            EmployeeListEvent.NavigateToAdd -> onNavigateToAdd()
            is EmployeeListEvent.NavigateToEdit -> onNavigateToEdit(event.employeeId)
            is EmployeeListEvent.NavigateToDetail -> onNavigateToDetail(event.employeeId)
            is EmployeeListEvent.ShowSnackbar -> scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = if (event.undoable) "Undo" else null,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onAction(EmployeeListAction.UndoDelete)
                }
            }
        }
    }

    EmployeeListScreen(
        state = state,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeListScreen(
    state: EmployeeListState,
    snackbarHost: @Composable () -> Unit,
    onAction: (EmployeeListAction) -> Unit,
) {
    Scaffold(
        snackbarHost = snackbarHost,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Employees",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAction(EmployeeListAction.AddEmployee) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        if (!state.hasAnyEmployees && !state.isLoading) {
            FirstRunEmptyState(
                modifier = Modifier.fillMaxSize().padding(padding),
                onAddClick = { onAction(EmployeeListAction.AddEmployee) },
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    SearchAndActions(
                        query = state.query,
                        activeFilterCount = state.filters.activeCount,
                        onAction = onAction,
                    )
                }

                if (state.departmentSummary.isNotEmpty()) {
                    item { OverviewCard(state.departmentSummary, state.employees.size) }
                }

                if (state.topEarners.isNotEmpty()) {
                    item {
                        TopEarnersCard(
                            topEarners = state.topEarners,
                            count = state.topEarnersCount,
                            onAction = onAction,
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "All employees",
                        trailingText = "${state.employees.size} result${if (state.employees.size == 1) "" else "s"}",
                        sortLabel = state.sortOption.label,
                        onSortClick = { onAction(EmployeeListAction.OpenSort) },
                    )
                }

                if (state.pagedEmployees.isEmpty()) {
                    item {
                        NoResultsState(
                            hasActiveSearch = state.hasActiveSearch,
                            hasActiveFilters = state.hasActiveFilters,
                            onClearSearch = { onAction(EmployeeListAction.SearchChanged("")) },
                            onClearFilters = { onAction(EmployeeListAction.ClearFilters) },
                        )
                    }
                } else {
                    items(state.pagedEmployees, key = { it.id }) { employee ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically { it / 4 } + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            EmployeeCard(employee, onAction)
                        }
                    }
                    if (state.totalPages > 1) {
                        item {
                            PaginationBar(
                                currentPage = state.currentPage,
                                totalPages = state.totalPages,
                                canGoPrevious = state.canGoPrevious,
                                canGoNext = state.canGoNext,
                                onPrev = { onAction(EmployeeListAction.PreviousPage) },
                                onNext = { onAction(EmployeeListAction.NextPage) },
                            )
                        }
                    }
                }
            }
        }
    }

    Overlays(state.overlay, state, onAction)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchAndActions(
    query: String,
    activeFilterCount: Int,
    onAction: (EmployeeListAction) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { onAction(EmployeeListAction.SearchChanged(it)) },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Search name, email or department") },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onAction(EmployeeListAction.SearchChanged("")) }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.outline,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        )

        FilterIconButton(
            activeCount = activeFilterCount,
            onClick = { onAction(EmployeeListAction.OpenFilters) },
        )
    }
}

@Composable
private fun FilterIconButton(activeCount: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (activeCount > 0) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        modifier = Modifier.size(52.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            BadgedBox(
                badge = {
                    if (activeCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text(activeCount.toString())
                        }
                    }
                },
            ) {
                Icon(
                    Icons.Filled.FilterList,
                    contentDescription = null,
                    tint = if (activeCount > 0) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun OverviewCard(summaries: List<DepartmentSummary>, totalShown: Int) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "Overview",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "$totalShown employees in current view",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                summaries.forEach { summary ->
                    DepartmentPill(summary)
                }
            }
        }
    }
}

@Composable
private fun DepartmentPill(summary: DepartmentSummary) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                summary.department.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${summary.employeeCount}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${summary.activeCount} active · ${formatCurrency(summary.averageSalary)} avg",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TopEarnersCard(
    topEarners: List<Employee>,
    count: Int,
    onAction: (EmployeeListAction) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Top earners",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Stepper(
                    value = count,
                    onChange = { onAction(EmployeeListAction.TopEarnersCountChanged(it)) },
                )
            }
            Spacer(Modifier.height(8.dp))
            topEarners.forEachIndexed { index, employee ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        employee.fullName,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatCurrency(employee.salary),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun Stepper(value: Int, onChange: (Int) -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            IconButton(
                onClick = { onChange(value - 1) },
                modifier = Modifier.size(28.dp),
                enabled = value > 1,
            ) {
                Icon(
                    Icons.Filled.Remove,
                    contentDescription = "Decrease",
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                value.toString(),
                modifier = Modifier.width(24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(
                onClick = { onChange(value + 1) },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    trailingText: String,
    sortLabel: String,
    onSortClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                trailingText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            onClick = onSortClick,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "Sort",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "·",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    sortLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmployeeCard(employee: Employee, onAction: (EmployeeListAction) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onAction(EmployeeListAction.ViewEmployee(employee.id)) },
                onLongClick = { onAction(EmployeeListAction.LongPressEmployee(employee)) },
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name = employee.fullName, seed = employee.id, imagePath = employee.profileImagePath)

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        employee.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    StatusDot(isActive = employee.isActive)
                }
                Text(
                    employee.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InfoTag(employee.department.label)
                    InfoTag(employee.employmentType.label)
                    InfoTag(
                        text = formatCurrency(employee.salary),
                        emphasized = true,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Joined ${formatDate(employee.joiningDateEpochMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(onClick = { onAction(EmployeeListAction.LongPressEmployee(employee)) }) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = "More",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Avatar(name: String, seed: Long, imagePath: String? = null) {
    val palette = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
    )
    val (bg, fg) = palette[((seed % palette.size).toInt() + palette.size) % palette.size]
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        val rendered = imagePath?.let {
            ProfileImage(
                path = it,
                modifier = Modifier.size(52.dp).clip(CircleShape),
                contentDescription = null,
            )
        } ?: false
        if (!rendered) {
            Text(
                initials(name),
                fontWeight = FontWeight.Bold,
                color = fg,
            )
        }
    }
}

@Composable
private fun StatusDot(isActive: Boolean) {
    val color = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(8.dp).clip(CircleShape).background(color),
        )
        Text(
            if (isActive) "Active" else "Inactive",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun InfoTag(text: String, emphasized: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (emphasized) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = if (emphasized) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun FirstRunEmptyState(
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(112.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(56.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Build your team",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "You haven't added any employees yet. Tap the button below to add your first employee.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Surface(
            onClick = onAddClick,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                    "Add first employee",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun NoResultsState(
    hasActiveSearch: Boolean,
    hasActiveFilters: Boolean,
    onClearSearch: () -> Unit,
    onClearFilters: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "No matching employees",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                hasActiveSearch && hasActiveFilters ->
                    "Try a different search term or remove some filters."
                hasActiveSearch -> "Try a different search term."
                hasActiveFilters -> "Try removing some filters."
                else -> "There are no employees to show."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        if (hasActiveSearch || hasActiveFilters) {
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasActiveSearch) {
                    PillActionButton(
                        label = "Clear search",
                        onClick = onClearSearch,
                    )
                }
                if (hasActiveFilters) {
                    PillActionButton(
                        label = "Clear filters",
                        onClick = onClearFilters,
                    )
                }
            }
        }
    }
}

@Composable
private fun PillActionButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PageNavButton(
                label = "Previous",
                enabled = canGoPrevious,
                onClick = onPrev,
            )
            Text(
                text = "Page $currentPage of $totalPages",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            PageNavButton(
                label = "Next",
                enabled = canGoNext,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun PageNavButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun Overlays(
    overlay: EmployeeListOverlay,
    state: EmployeeListState,
    onAction: (EmployeeListAction) -> Unit,
) {
    when (overlay) {
        EmployeeListOverlay.None -> Unit
        EmployeeListOverlay.Filters -> EmployeeFilterSheet(
            filters = state.filters,
            onDepartmentToggle = { onAction(EmployeeListAction.DepartmentToggled(it)) },
            onStatusSelect = { onAction(EmployeeListAction.ActiveStatusSelected(it)) },
            onEmploymentTypeToggle = { onAction(EmployeeListAction.EmploymentTypeToggled(it)) },
            onClear = { onAction(EmployeeListAction.ClearFilters) },
            onDismiss = { onAction(EmployeeListAction.DismissOverlay) },
        )
        EmployeeListOverlay.SortOptions -> SortSheet(state.sortOption, onAction)
        is EmployeeListOverlay.ConfirmDelete -> DeleteConfirmation(overlay.employee, onAction)
        is EmployeeListOverlay.ContextMenu -> ContextMenuSheet(overlay.employee, onAction)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortSheet(current: EmployeeSortOption, onAction: (EmployeeListAction) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onAction(EmployeeListAction.DismissOverlay) },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text(
                "Sort by",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EmployeeSortOption.entries.forEach { option ->
                    FilterChip(
                        selected = current == option,
                        onClick = { onAction(EmployeeListAction.SortSelected(option)) },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteConfirmation(employee: Employee, onAction: (EmployeeListAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(EmployeeListAction.DismissOverlay) },
        icon = {
            Icon(
                Icons.Filled.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text("Delete ${employee.fullName}?") },
        text = {
            Text(
                "This will remove the employee from the list. You can undo this action from the snackbar.",
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onAction(EmployeeListAction.ConfirmDelete(employee)) },
            ) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(EmployeeListAction.DismissOverlay) }) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContextMenuSheet(employee: Employee, onAction: (EmployeeListAction) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onAction(EmployeeListAction.DismissOverlay) },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(name = employee.fullName, seed = employee.id)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        employee.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        employee.department.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ContextRow(
                icon = Icons.Filled.Info,
                label = "View details",
                onClick = { onAction(EmployeeListAction.ViewEmployee(employee.id)) },
            )
            ContextRow(
                icon = Icons.Filled.Edit,
                label = "Edit",
                onClick = { onAction(EmployeeListAction.EditEmployee(employee.id)) },
            )
            ContextRow(
                icon = Icons.Filled.Delete,
                label = "Delete",
                onClick = { onAction(EmployeeListAction.RequestDelete(employee)) },
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ContextRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(16.dp))
        Text(label, color = tint, style = MaterialTheme.typography.bodyLarge)
    }
}

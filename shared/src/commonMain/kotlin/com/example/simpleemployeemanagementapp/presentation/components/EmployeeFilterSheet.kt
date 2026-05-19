package com.example.simpleemployeemanagementapp.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simpleemployeemanagementapp.domain.model.ActiveStatusFilter
import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.EmployeeFilters
import com.example.simpleemployeemanagementapp.domain.model.EmploymentType

private enum class FilterCategory(val label: String) {
    Department("Department"),
    Status("Status"),
    EmploymentType("Employment type"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeFilterSheet(
    filters: EmployeeFilters,
    onDepartmentToggle: (Department) -> Unit,
    onStatusSelect: (ActiveStatusFilter) -> Unit,
    onEmploymentTypeToggle: (EmploymentType) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(FilterCategory.Department) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth()) {
            FilterHeader(onDismiss = onDismiss)

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 360.dp, max = 480.dp),
            ) {
                CategorySidebar(
                    selected = selectedCategory,
                    filters = filters,
                    onSelect = { selectedCategory = it },
                    modifier = Modifier
                        .width(150.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                )

                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    when (selectedCategory) {
                        FilterCategory.Department -> Department.entries.forEach { dep ->
                            SelectableRow(
                                label = dep.label,
                                isSelected = dep in filters.departments,
                                onClick = { onDepartmentToggle(dep) },
                            )
                        }

                        FilterCategory.Status -> ActiveStatusFilter.entries.forEach { status ->
                            SelectableRow(
                                label = status.label,
                                isSelected = filters.activeStatus == status,
                                onClick = { onStatusSelect(status) },
                                singleSelect = true,
                            )
                        }

                        FilterCategory.EmploymentType -> EmploymentType.entries.forEach { type ->
                            SelectableRow(
                                label = type.label,
                                isSelected = type in filters.employmentTypes,
                                onClick = { onEmploymentTypeToggle(type) },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            FooterActions(
                onClear = onClear,
                onApply = onDismiss,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun FilterHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Filters",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close filters")
        }
    }
}

@Composable
private fun CategorySidebar(
    selected: FilterCategory,
    filters: EmployeeFilters,
    onSelect: (FilterCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        FilterCategory.entries.forEach { category ->
            val isActive = category == selected
            val hasSelection = when (category) {
                FilterCategory.Department -> filters.departments.isNotEmpty()
                FilterCategory.Status -> filters.activeStatus != ActiveStatusFilter.All
                FilterCategory.EmploymentType -> filters.employmentTypes.isNotEmpty()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent,
                    )
                    .clickable { onSelect(category) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = category.label,
                    fontSize = 14.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f),
                )
                if (hasSelection) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    singleSelect: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (singleSelect) {
            RadioCircle(isSelected)
        } else {
            CheckBoxSquare(isSelected)
        }
    }
}

@Composable
private fun RadioCircle(isSelected: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (isSelected) accent else outline,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
    }
}

@Composable
private fun CheckBoxSquare(isSelected: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Surface(
        modifier = Modifier.size(20.dp),
        shape = RoundedCornerShape(4.dp),
        color = if (isSelected) accent else Color.Transparent,
        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(2.dp, outline),
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun FooterActions(
    onClear: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onClear,
            modifier = Modifier.weight(1f).height(48.dp),
        ) {
            Text("Reset")
        }
        Button(
            onClick = onApply,
            modifier = Modifier.weight(1f).height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Text("Apply")
        }
    }
    Spacer(Modifier.height(8.dp))
}

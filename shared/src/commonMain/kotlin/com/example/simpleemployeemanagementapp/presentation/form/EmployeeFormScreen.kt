package com.example.simpleemployeemanagementapp.presentation.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.EmploymentType
import com.example.simpleemployeemanagementapp.domain.model.Gender
import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument
import com.example.simpleemployeemanagementapp.domain.model.Skill
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormField
import com.example.simpleemployeemanagementapp.presentation.components.ChipChoiceGroup
import com.example.simpleemployeemanagementapp.presentation.components.FormSection
import com.example.simpleemployeemanagementapp.presentation.components.FormTextField
import com.example.simpleemployeemanagementapp.presentation.components.ProfileImage
import com.example.simpleemployeemanagementapp.presentation.components.SectionCard
import com.example.simpleemployeemanagementapp.presentation.util.ObserveAsEvents
import com.example.simpleemployeemanagementapp.presentation.util.formatDate
import com.example.simpleemployeemanagementapp.presentation.util.initials
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

@Composable
fun EmployeeFormRoot(
    employeeId: Long?,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    viewModel: EmployeeFormViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(employeeId) { viewModel.onAction(EmployeeFormAction.LoadEmployee(employeeId)) }
    ObserveAsEvents(viewModel.eventFlow) { event ->
        when (event) {
            EmployeeFormEvent.NavigateBack -> onBack()
            is EmployeeFormEvent.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    EmployeeFormScreen(
        state = state,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        onBack = onBack,
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeFormScreen(
    state: EmployeeFormState,
    snackbarHost: @Composable () -> Unit,
    onBack: () -> Unit,
    onAction: (EmployeeFormAction) -> Unit,
) {
    Scaffold(
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditMode) "Edit Employee" else "Add Employee",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            BottomSaveBar(
                isEditMode = state.isEditMode,
                enabled = state.submitEnabled,
                saving = state.isSaving,
                onSubmit = { onAction(EmployeeFormAction.Submit) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { AvatarHeader(state.draft.profileImagePath, state.draft.fullName, onAction) }

            item {
                SectionCard(title = "Personal information") {
                    FormTextField(
                        label = "Full name",
                        value = state.draft.fullName,
                        error = state.errorFor(EmployeeFormField.FullName),
                        onValueChange = { onAction(EmployeeFormAction.FullNameChanged(it)) },
                    )
                    FormTextField(
                        label = "Email",
                        value = state.draft.email,
                        error = state.errorFor(EmployeeFormField.Email),
                        onValueChange = { onAction(EmployeeFormAction.EmailChanged(it)) },
                    )
                    FormTextField(
                        label = "Phone number",
                        value = state.draft.phone,
                        error = state.errorFor(EmployeeFormField.Phone),
                        onValueChange = { onAction(EmployeeFormAction.PhoneChanged(it)) },
                    )
                    FormTextField(
                        label = "Address",
                        value = state.draft.address,
                        error = state.errorFor(EmployeeFormField.Address),
                        onValueChange = { onAction(EmployeeFormAction.AddressChanged(it)) },
                        minLines = 3,
                    )
                    FormSection("Gender", state.errorFor(EmployeeFormField.Gender)) {
                        ChipChoiceGroup(
                            options = Gender.entries,
                            isSelected = { state.draft.gender == it },
                            label = { it.label },
                            onSelect = { onAction(EmployeeFormAction.GenderChanged(it)) },
                        )
                    }
                }
            }

            item {
                SectionCard(title = "Work details") {
                    FormSection("Department", state.errorFor(EmployeeFormField.Department)) {
                        ChipChoiceGroup(
                            options = Department.entries,
                            isSelected = { state.draft.department == it },
                            label = { it.label },
                            onSelect = { onAction(EmployeeFormAction.DepartmentChanged(it)) },
                        )
                    }
                    FormSection("Skills", state.errorFor(EmployeeFormField.Skills)) {
                        ChipChoiceGroup(
                            options = Skill.entries,
                            isSelected = { it in state.draft.skills },
                            label = { it.label },
                            onSelect = { onAction(EmployeeFormAction.SkillToggled(it)) },
                        )
                    }
                    FormSection("Employment type", state.errorFor(EmployeeFormField.EmploymentType)) {
                        ChipChoiceGroup(
                            options = EmploymentType.entries,
                            isSelected = { state.draft.employmentType == it },
                            label = { it.label },
                            onSelect = { onAction(EmployeeFormAction.EmploymentTypeChanged(it)) },
                        )
                    }
                    ActiveSwitchRow(state.draft.isActive, onAction)
                    JoiningDateRow(
                        state.draft.joiningDateEpochMillis,
                        state.errorFor(EmployeeFormField.JoiningDate),
                        onAction,
                    )
                    FormTextField(
                        label = "Salary",
                        value = state.draft.salary,
                        error = state.errorFor(EmployeeFormField.Salary),
                        onValueChange = { onAction(EmployeeFormAction.SalaryChanged(it)) },
                        prefix = "₹ ",
                    )
                }
            }

            item {
                SectionCard(
                    title = "Documents",
                    subtitle = "Resume in PDF, DOC or DOCX up to 5 MB",
                ) {
                    ResumeRow(state.draft.resume, state.errorFor(EmployeeFormField.Resume), onAction)
                }
            }
        }
    }

    if (state.overlay == EmployeeFormOverlay.ImageSource) {
        ImageSourceSheet(onAction)
    }
}

@Composable
private fun AvatarHeader(
    imagePath: String?,
    name: String,
    onAction: (EmployeeFormAction) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val rendered = imagePath?.let {
                    ProfileImage(
                        path = it,
                        modifier = Modifier.size(80.dp).clip(CircleShape),
                        contentDescription = "Profile photo",
                    )
                } ?: false
                if (!rendered) {
                    Text(
                        text = initials(name).ifEmpty { "?" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Surface(
                onClick = { onAction(EmployeeFormAction.OpenImageSource) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Change profile image",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = name.ifBlank { "New employee" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Profile photo",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ActiveSwitchRow(isActive: Boolean, onAction: (EmployeeFormAction) -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    "Active employee",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    if (isActive) "Currently working" else "Marked as inactive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = isActive,
                onCheckedChange = { onAction(EmployeeFormAction.ActiveChanged(it)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoiningDateRow(
    epochMillis: Long?,
    error: String?,
    onAction: (EmployeeFormAction) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    FormSection("Joining date", error) {
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    epochMillis?.let(::formatDate) ?: "Tap to pick a date",
                    modifier = Modifier.weight(1f),
                    color = if (epochMillis == null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    if (epochMillis == null) "Pick" else "Change",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (showPicker) {
        // Disable future dates — joining date can't be in the future.
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val currentYear = remember(nowMillis) {
            Instant.fromEpochMilliseconds(nowMillis)
                .toLocalDateTime(TimeZone.currentSystemDefault()).year
        }
        val selectableDates = remember(nowMillis, currentYear) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= nowMillis
                override fun isSelectableYear(year: Int) = year <= currentYear
            }
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = epochMillis ?: nowMillis,
            selectableDates = selectableDates,
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            onAction(EmployeeFormAction.JoiningDateChanged(it))
                        }
                        showPicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ResumeRow(
    resume: ResumeDocument?,
    error: String?,
    onAction: (EmployeeFormAction) -> Unit,
) {
    if (resume == null) {
        OutlinedButton(
            onClick = { onAction(EmployeeFormAction.ChooseResume) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Upload resume")
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        resume.displayType,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        resume.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(
                        "${resume.formattedSize} · ${resume.mimeType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onAction(EmployeeFormAction.RemoveResume) }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remove resume",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    error?.let {
        Spacer(Modifier.height(4.dp))
        Text(
            it,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun BottomSaveBar(
    isEditMode: Boolean,
    enabled: Boolean,
    saving: Boolean,
    onSubmit: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Button(
                onClick = onSubmit,
                enabled = enabled && !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Saving…")
                } else {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isEditMode) "Save changes" else "Create employee",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageSourceSheet(onAction: (EmployeeFormAction) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onAction(EmployeeFormAction.DismissOverlay) },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text(
                "Profile photo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Choose a source for the profile image",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            ImageSourceRow(
                label = "Take a photo",
                helper = "Use the camera",
                onClick = { onAction(EmployeeFormAction.TakePhoto) },
            )
            Spacer(Modifier.height(8.dp))
            ImageSourceRow(
                label = "Choose from gallery",
                helper = "Pick an existing photo",
                onClick = { onAction(EmployeeFormAction.ChooseImage) },
            )
        }
    }
}

@Composable
private fun ImageSourceRow(label: String, helper: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

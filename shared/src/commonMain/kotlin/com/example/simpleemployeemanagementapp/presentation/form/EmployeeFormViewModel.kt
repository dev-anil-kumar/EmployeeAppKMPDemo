package com.example.simpleemployeemanagementapp.presentation.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.simpleemployeemanagementapp.domain.algorithms.DuplicateEmployeeIndex
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.EmployeeDraft
import com.example.simpleemployeemanagementapp.domain.repository.EmployeeRepository
import com.example.simpleemployeemanagementapp.domain.util.AppResult
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormField
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormValidator
import com.example.simpleemployeemanagementapp.platform.EmployeeMediaPicker
import com.example.simpleemployeemanagementapp.platform.PickedImage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class EmployeeFormViewModel(
    private val repository: EmployeeRepository,
    private val validator: EmployeeFormValidator,
    private val duplicateIndex: DuplicateEmployeeIndex,
    private val mediaPicker: EmployeeMediaPicker,
) : ViewModel() {

    private val _state = MutableStateFlow(EmployeeFormState())
    val state = _state.asStateFlow()

    private val events = Channel<EmployeeFormEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    init {
        // Keep duplicateIndex live so inline validation reflects DB state.
        viewModelScope.launch {
            repository.observeEmployees()
                .onEach { duplicateIndex.rebuild(it) }
                .collect { revalidate() }
        }
    }

    fun onAction(action: EmployeeFormAction) {
        when (action) {
            is EmployeeFormAction.LoadEmployee -> loadEmployee(action.employeeId)
            is EmployeeFormAction.FullNameChanged -> mutateDraft(EmployeeFormField.FullName) { copy(fullName = action.value) }
            is EmployeeFormAction.EmailChanged -> mutateDraft(EmployeeFormField.Email) { copy(email = action.value) }
            is EmployeeFormAction.PhoneChanged -> mutateDraft(EmployeeFormField.Phone) { copy(phone = action.value) }
            is EmployeeFormAction.AddressChanged -> mutateDraft(EmployeeFormField.Address) { copy(address = action.value) }
            is EmployeeFormAction.GenderChanged -> mutateDraft(EmployeeFormField.Gender) { copy(gender = action.value) }
            is EmployeeFormAction.DepartmentChanged -> mutateDraft(EmployeeFormField.Department) { copy(department = action.value) }
            is EmployeeFormAction.SkillToggled -> mutateDraft(EmployeeFormField.Skills) {
                copy(skills = if (action.value in skills) skills - action.value else skills + action.value)
            }
            is EmployeeFormAction.EmploymentTypeChanged -> mutateDraft(EmployeeFormField.EmploymentType) { copy(employmentType = action.value) }
            is EmployeeFormAction.ActiveChanged -> mutateDraft { copy(isActive = action.value) }
            is EmployeeFormAction.JoiningDateChanged -> mutateDraft(EmployeeFormField.JoiningDate) { copy(joiningDateEpochMillis = action.epochMillis) }
            is EmployeeFormAction.SalaryChanged -> mutateDraft(EmployeeFormField.Salary) {
                copy(salary = action.value.filter { it.isDigit() || it == '.' })
            }
            EmployeeFormAction.OpenImageSource -> _state.update { it.copy(overlay = EmployeeFormOverlay.ImageSource) }
            EmployeeFormAction.TakePhoto -> pickImage { takePhoto() }
            EmployeeFormAction.ChooseImage -> pickImage { chooseImage() }
            EmployeeFormAction.ChooseResume -> pickResume()
            EmployeeFormAction.RemoveResume -> mutateDraft(EmployeeFormField.Resume) { copy(resume = null) }
            EmployeeFormAction.DismissOverlay -> _state.update { it.copy(overlay = EmployeeFormOverlay.None) }
            EmployeeFormAction.Submit -> submit()
        }
    }

    private fun loadEmployee(employeeId: Long?) {
        if (employeeId == null) {
            _state.value = EmployeeFormState()
            revalidate()
            return
        }
        viewModelScope.launch {
            val employee = repository.getEmployee(employeeId) ?: return@launch
            _state.value = EmployeeFormState(draft = employee.toDraft(), isEditMode = true)
            revalidate()
        }
    }

    private inline fun mutateDraft(touch: EmployeeFormField? = null, block: EmployeeDraft.() -> EmployeeDraft) {
        _state.update { current ->
            current.copy(
                draft = current.draft.block(),
                touchedFields = if (touch != null) current.touchedFields + touch else current.touchedFields,
            )
        }
        revalidate()
    }

    private fun revalidate() {
        val s = _state.value
        val duplicate = duplicateIndex.findDuplicate(
            email = s.draft.email.trim().lowercase(),
            normalizedPhone = EmployeeFormValidator.normalizePhone(s.draft.phone),
            editingEmployeeId = s.draft.id,
        )
        _state.update { it.copy(allErrors = validator.validate(s.draft, duplicate).errors) }
    }

    private fun pickImage(pick: suspend EmployeeMediaPicker.() -> PickedImage?) {
        _state.update { it.copy(overlay = EmployeeFormOverlay.None) }
        viewModelScope.launch {
            try {
                println("[MediaPicker] pickImage: invoking platform picker…")
                val result = mediaPicker.pick()
                println("[MediaPicker] pickImage: result = $result")
                result?.let { image -> mutateDraft { copy(profileImagePath = image.path) } }
            } catch (t: Throwable) {
                println("[MediaPicker] pickImage failed: ${t::class.simpleName}: ${t.message}")
                events.send(EmployeeFormEvent.ShowSnackbar("Could not open picker: ${t.message}"))
            }
        }
    }

    private fun pickResume() {
        viewModelScope.launch {
            try {
                val resume = mediaPicker.chooseResume() ?: return@launch
                if (resume.sizeBytes > EmployeeFormValidator.MAX_RESUME_SIZE_BYTES) {
                    events.send(EmployeeFormEvent.ShowSnackbar("Resume must be 5 MB or smaller."))
                    return@launch
                }
                mutateDraft(EmployeeFormField.Resume) { copy(resume = resume) }
            } catch (t: Throwable) {
                println("[MediaPicker] pickResume failed: ${t::class.simpleName}: ${t.message}")
                events.send(EmployeeFormEvent.ShowSnackbar("Could not open picker: ${t.message}"))
            }
        }
    }

    private fun submit() {
        _state.update { it.copy(touchedFields = EmployeeFormField.entries.toSet()) }
        revalidate()
        if (!_state.value.submitEnabled) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val employee = _state.value.draft.toEmployee()
            val result = if (_state.value.isEditMode) {
                repository.updateEmployee(employee)
            } else {
                repository.insertEmployee(employee)
            }
            _state.update { it.copy(isSaving = false) }
            when (result) {
                is AppResult.Success -> events.send(EmployeeFormEvent.NavigateBack)
                is AppResult.Error -> events.send(EmployeeFormEvent.ShowSnackbar(result.message))
            }
        }
    }
}

private fun Employee.toDraft(): EmployeeDraft = EmployeeDraft(
    id = id,
    fullName = fullName,
    email = email,
    phone = phone,
    address = address,
    gender = gender,
    department = department,
    skills = skills.toSet(),
    employmentType = employmentType,
    isActive = isActive,
    joiningDateEpochMillis = joiningDateEpochMillis,
    salary = salary.toString(),
    profileImagePath = profileImagePath,
    resume = resume,
)

private fun EmployeeDraft.toEmployee(): Employee {
    val now = Clock.System.now().toEpochMilliseconds()
    return Employee(
        id = id ?: 0L,
        fullName = fullName.trim(),
        email = email.trim().lowercase(),
        phone = phone.trim(),
        normalizedPhone = EmployeeFormValidator.normalizePhone(phone),
        address = address.trim(),
        gender = requireNotNull(gender),
        department = requireNotNull(department),
        skills = skills.toList(),
        employmentType = requireNotNull(employmentType),
        isActive = isActive,
        joiningDateEpochMillis = requireNotNull(joiningDateEpochMillis),
        salary = requireNotNull(salary.toDoubleOrNull()),
        profileImagePath = profileImagePath,
        resume = resume,
        createdAt = now,
        updatedAt = now,
    )
}

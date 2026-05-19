package com.example.simpleemployeemanagementapp.presentation.form

import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.EmployeeDraft
import com.example.simpleemployeemanagementapp.domain.model.EmploymentType
import com.example.simpleemployeemanagementapp.domain.model.Gender
import com.example.simpleemployeemanagementapp.domain.model.Skill
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormField

data class EmployeeFormState(
    val draft: EmployeeDraft = EmployeeDraft(),
    val touchedFields: Set<EmployeeFormField> = emptySet(),
    val allErrors: Map<EmployeeFormField, String> = emptyMap(),
    val isEditMode: Boolean = false,
    val isSaving: Boolean = false,
    val overlay: EmployeeFormOverlay = EmployeeFormOverlay.None,
) {
    fun errorFor(field: EmployeeFormField): String? =
        if (field in touchedFields) allErrors[field] else null

    val submitEnabled: Boolean get() = allErrors.isEmpty() && !isSaving
}

sealed interface EmployeeFormOverlay {
    data object None : EmployeeFormOverlay
    data object ImageSource : EmployeeFormOverlay
}

sealed interface EmployeeFormAction {
    data class LoadEmployee(val employeeId: Long?) : EmployeeFormAction
    data class FullNameChanged(val value: String) : EmployeeFormAction
    data class EmailChanged(val value: String) : EmployeeFormAction
    data class PhoneChanged(val value: String) : EmployeeFormAction
    data class AddressChanged(val value: String) : EmployeeFormAction
    data class GenderChanged(val value: Gender) : EmployeeFormAction
    data class DepartmentChanged(val value: Department) : EmployeeFormAction
    data class SkillToggled(val value: Skill) : EmployeeFormAction
    data class EmploymentTypeChanged(val value: EmploymentType) : EmployeeFormAction
    data class ActiveChanged(val value: Boolean) : EmployeeFormAction
    data class JoiningDateChanged(val epochMillis: Long) : EmployeeFormAction
    data class SalaryChanged(val value: String) : EmployeeFormAction
    data object OpenImageSource : EmployeeFormAction
    data object TakePhoto : EmployeeFormAction
    data object ChooseImage : EmployeeFormAction
    data object ChooseResume : EmployeeFormAction
    data object RemoveResume : EmployeeFormAction
    data object DismissOverlay : EmployeeFormAction
    data object Submit : EmployeeFormAction
}

sealed interface EmployeeFormEvent {
    data object NavigateBack : EmployeeFormEvent
    data class ShowSnackbar(val message: String) : EmployeeFormEvent
}

package com.example.simpleemployeemanagementapp.domain.validation

import com.example.simpleemployeemanagementapp.domain.algorithms.DuplicateCheckResult
import com.example.simpleemployeemanagementapp.domain.model.EmployeeDraft
import kotlin.time.Clock

enum class EmployeeFormField {
    FullName, Email, Phone, Address, Gender, Department,
    Skills, EmploymentType, JoiningDate, Salary, Resume,
}

data class EmployeeValidationResult(
    val errors: Map<EmployeeFormField, String> = emptyMap(),
) {
    val isValid: Boolean get() = errors.isEmpty()
}

class EmployeeFormValidator {

    fun validate(
        draft: EmployeeDraft,
        duplicate: DuplicateCheckResult = DuplicateCheckResult.None,
    ): EmployeeValidationResult = EmployeeValidationResult(
        buildMap {
            checkName(draft)?.let { put(EmployeeFormField.FullName, it) }
            checkEmail(draft, duplicate)?.let { put(EmployeeFormField.Email, it) }
            checkPhone(draft, duplicate)?.let { put(EmployeeFormField.Phone, it) }
            checkAddress(draft)?.let { put(EmployeeFormField.Address, it) }
            if (draft.gender == null) put(EmployeeFormField.Gender, "Select a gender.")
            if (draft.department == null) put(EmployeeFormField.Department, "Select a department.")
            if (draft.skills.isEmpty()) put(EmployeeFormField.Skills, "Select at least one skill.")
            if (draft.employmentType == null) put(EmployeeFormField.EmploymentType, "Select employment type.")
            checkJoiningDate(draft)?.let { put(EmployeeFormField.JoiningDate, it) }
            checkSalary(draft)?.let { put(EmployeeFormField.Salary, it) }
            checkResume(draft)?.let { put(EmployeeFormField.Resume, it) }
        }
    )

    private fun checkName(draft: EmployeeDraft): String? =
        "Enter at least 3 characters.".takeIf { draft.fullName.trim().length < 3 }

    private fun checkEmail(draft: EmployeeDraft, duplicate: DuplicateCheckResult): String? {
        val email = draft.email.trim().lowercase()
        if (email.isBlank() || !email.matches(EMAIL_REGEX)) return "Enter a valid email address."
        if (duplicate == DuplicateCheckResult.Email || duplicate == DuplicateCheckResult.Both) {
            return "This email is already used."
        }
        return null
    }

    private fun checkPhone(draft: EmployeeDraft, duplicate: DuplicateCheckResult): String? {
        val normalized = normalizePhone(draft.phone)
        if (normalized.length != 10 || normalized.any { !it.isDigit() }) return "Enter a 10 digit phone number."
        if (duplicate == DuplicateCheckResult.Phone || duplicate == DuplicateCheckResult.Both) {
            return "This phone number is already used."
        }
        return null
    }

    private fun checkAddress(draft: EmployeeDraft): String? =
        "Enter at least 6 characters.".takeIf { draft.address.trim().length < 6 }

    private fun checkJoiningDate(draft: EmployeeDraft): String? = when {
        draft.joiningDateEpochMillis == null -> "Select joining date."
        draft.joiningDateEpochMillis > Clock.System.now().toEpochMilliseconds() -> "Joining date cannot be in the future."
        else -> null
    }

    private fun checkSalary(draft: EmployeeDraft): String? {
        val salary = draft.salary.toDoubleOrNull()
        return "Enter a positive salary.".takeIf { salary == null || salary <= 0.0 }
    }

    private fun checkResume(draft: EmployeeDraft): String? {
        val resume = draft.resume ?: return null
        if (resume.sizeBytes > MAX_RESUME_SIZE_BYTES) return "Resume must be 5 MB or smaller."
        val allowed = ALLOWED_RESUME_EXTENSIONS.any { resume.name.endsWith(it, ignoreCase = true) }
        return "Upload PDF, DOC, or DOCX only.".takeUnless { allowed }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$", RegexOption.IGNORE_CASE)
        private val ALLOWED_RESUME_EXTENSIONS = listOf(".pdf", ".doc", ".docx")
        const val MAX_RESUME_SIZE_BYTES: Long = 5L * 1024L * 1024L

        fun normalizePhone(raw: String): String =
            raw.replace(Regex("[\\s()\\-+]"), "")
                .removePrefix("91")
                .removePrefix("0")
    }
}

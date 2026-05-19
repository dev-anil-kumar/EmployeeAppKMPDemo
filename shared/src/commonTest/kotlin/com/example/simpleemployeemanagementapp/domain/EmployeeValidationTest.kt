package com.example.simpleemployeemanagementapp.domain

import com.example.simpleemployeemanagementapp.domain.algorithms.DuplicateCheckResult
import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.EmployeeDraft
import com.example.simpleemployeemanagementapp.domain.model.EmploymentType
import com.example.simpleemployeemanagementapp.domain.model.Gender
import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument
import com.example.simpleemployeemanagementapp.domain.model.Skill
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormField
import com.example.simpleemployeemanagementapp.domain.validation.EmployeeFormValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmployeeValidationTest {
    private val validator = EmployeeFormValidator()

    @Test
    fun normalizePhoneStripsSeparatorsCountryCodeAndLeadingZero() {
        assertEquals("9876543210", EmployeeFormValidator.normalizePhone("+91 (987) 654-3210"))
        assertEquals("9876543210", EmployeeFormValidator.normalizePhone("09876543210"))
    }

    @Test
    fun validDraftPassesValidation() {
        assertTrue(validator.validate(validDraft()).isValid)
    }

    @Test
    fun invalidEmailFailsValidation() {
        val result = validator.validate(validDraft().copy(email = "bad"))
        assertEquals("Enter a valid email address.", result.errors[EmployeeFormField.Email])
    }

    @Test
    fun duplicateEmailShowsInlineEmailError() {
        val result = validator.validate(validDraft(), duplicate = DuplicateCheckResult.Email)
        assertEquals("This email is already used.", result.errors[EmployeeFormField.Email])
    }

    @Test
    fun oversizedResumeFailsValidation() {
        val result = validator.validate(
            validDraft().copy(
                resume = ResumeDocument(
                    path = "/tmp/big.pdf",
                    name = "big.pdf",
                    sizeBytes = EmployeeFormValidator.MAX_RESUME_SIZE_BYTES + 1,
                    mimeType = "application/pdf",
                )
            )
        )
        assertFalse(result.isValid)
    }

    @Test
    fun resumeAtExactSizeLimitPassesValidation() {
        val result = validator.validate(
            validDraft().copy(
                resume = ResumeDocument(
                    path = "/tmp/edge.pdf",
                    name = "edge.pdf",
                    sizeBytes = EmployeeFormValidator.MAX_RESUME_SIZE_BYTES,
                    mimeType = "application/pdf",
                )
            )
        )
        assertTrue(result.isValid)
    }

    @Test
    fun unsupportedResumeExtensionFailsValidation() {
        val result = validator.validate(
            validDraft().copy(
                resume = ResumeDocument(
                    path = "/tmp/img.png",
                    name = "img.png",
                    sizeBytes = 1024,
                    mimeType = "image/png",
                )
            )
        )
        assertEquals("Upload PDF, DOC, or DOCX only.", result.errors[EmployeeFormField.Resume])
    }

    @Test
    fun shortNameFailsValidation() {
        val result = validator.validate(validDraft().copy(fullName = "Al"))
        assertEquals("Enter at least 3 characters.", result.errors[EmployeeFormField.FullName])
    }

    @Test
    fun shortAddressFailsValidation() {
        val result = validator.validate(validDraft().copy(address = "Hi"))
        assertEquals("Enter at least 6 characters.", result.errors[EmployeeFormField.Address])
    }

    @Test
    fun futureJoiningDateFailsValidation() {
        val oneDayFromNow = 1_900_000_000_000 // far enough in the future to outlast clock skew
        val result = validator.validate(validDraft().copy(joiningDateEpochMillis = oneDayFromNow))
        assertEquals(
            "Joining date cannot be in the future.",
            result.errors[EmployeeFormField.JoiningDate],
        )
    }

    @Test
    fun nonNumericOrZeroSalaryFailsValidation() {
        val nonNumeric = validator.validate(validDraft().copy(salary = "abc"))
        assertEquals("Enter a positive salary.", nonNumeric.errors[EmployeeFormField.Salary])

        val zero = validator.validate(validDraft().copy(salary = "0"))
        assertEquals("Enter a positive salary.", zero.errors[EmployeeFormField.Salary])

        val negative = validator.validate(validDraft().copy(salary = "-5"))
        assertEquals("Enter a positive salary.", negative.errors[EmployeeFormField.Salary])
    }

    @Test
    fun missingSelectionsFailValidation() {
        val draft = EmployeeDraft(
            fullName = "Test User",
            email = "test@example.com",
            phone = "9876543210",
            address = "Address line",
            salary = "1000",
            joiningDateEpochMillis = 1_700_000_000_000,
            // gender, department, employmentType all null; skills empty.
        )
        val errors = validator.validate(draft).errors
        assertTrue(errors.containsKey(EmployeeFormField.Gender))
        assertTrue(errors.containsKey(EmployeeFormField.Department))
        assertTrue(errors.containsKey(EmployeeFormField.EmploymentType))
        assertTrue(errors.containsKey(EmployeeFormField.Skills))
    }

    @Test
    fun normalizePhoneStripsLeadingZeroAndPlus91() {
        assertEquals("9876543210", EmployeeFormValidator.normalizePhone("+919876543210"))
        assertEquals("9876543210", EmployeeFormValidator.normalizePhone("0 9876-543210"))
        assertEquals("9876543210", EmployeeFormValidator.normalizePhone(" (987) 654 3210 "))
    }

    private fun validDraft(): EmployeeDraft = EmployeeDraft(
        fullName = "Test User",
        email = "test@example.com",
        phone = "9876543210",
        address = "Address line",
        gender = Gender.PreferNotToSay,
        department = Department.Engineering,
        skills = setOf(Skill.Kotlin),
        employmentType = EmploymentType.FullTime,
        isActive = true,
        joiningDateEpochMillis = 1_700_000_000_000,
        salary = "1000",
    )
}

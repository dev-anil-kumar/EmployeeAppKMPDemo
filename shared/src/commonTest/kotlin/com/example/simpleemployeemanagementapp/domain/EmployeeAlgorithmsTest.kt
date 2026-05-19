package com.example.simpleemployeemanagementapp.domain

import com.example.simpleemployeemanagementapp.domain.algorithms.DuplicateCheckResult
import com.example.simpleemployeemanagementapp.domain.algorithms.DuplicateEmployeeIndex
import com.example.simpleemployeemanagementapp.domain.algorithms.TopEarnersHeap
import com.example.simpleemployeemanagementapp.domain.model.Department
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.EmploymentType
import com.example.simpleemployeemanagementapp.domain.model.Gender
import com.example.simpleemployeemanagementapp.domain.model.Skill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmployeeAlgorithmsTest {

    // ── DuplicateEmployeeIndex ────────────────────────────────────────────────

    @Test
    fun duplicateIndexDetectsEmail() {
        val index = DuplicateEmployeeIndex()
        index.rebuild(listOf(employee(id = 1, email = "a@example.com", phone = "9999999999")))

        assertEquals(DuplicateCheckResult.Email, index.findDuplicate("A@example.com", "8888888888"))
    }

    @Test
    fun duplicateIndexDetectsPhone() {
        val index = DuplicateEmployeeIndex()
        index.rebuild(listOf(employee(id = 1, email = "a@example.com", phone = "9999999999")))

        assertEquals(DuplicateCheckResult.Phone, index.findDuplicate("b@example.com", "9999999999"))
    }

    @Test
    fun duplicateIndexDetectsBoth() {
        val index = DuplicateEmployeeIndex()
        index.rebuild(listOf(employee(id = 1, email = "a@example.com", phone = "9999999999")))

        assertEquals(DuplicateCheckResult.Both, index.findDuplicate("a@example.com", "9999999999"))
    }

    @Test
    fun duplicateIndexIgnoresCurrentEmployeeDuringEdit() {
        val index = DuplicateEmployeeIndex()
        index.rebuild(listOf(employee(id = 1, email = "a@example.com", phone = "9999999999")))

        assertEquals(
            DuplicateCheckResult.None,
            index.findDuplicate("a@example.com", "9999999999", editingEmployeeId = 1),
        )
    }

    @Test
    fun duplicateIndexRemoveClearsEntry() {
        val index = DuplicateEmployeeIndex()
        val e = employee(id = 1, email = "a@example.com", phone = "9999999999")
        index.rebuild(listOf(e))
        index.remove(e)
        assertEquals(DuplicateCheckResult.None, index.findDuplicate("a@example.com", "9999999999"))
    }

    // ── TopEarnersHeap ────────────────────────────────────────────────────────

    @Test
    fun topEarnersReturnsHighestSalariesOnly() {
        val result = TopEarnersHeap().topNBySalary(
            employees = listOf(
                employee(id = 1, salary = 10.0),
                employee(id = 2, salary = 30.0),
                employee(id = 3, salary = 20.0),
            ),
            count = 2,
        )

        assertEquals(listOf(2L, 3L), result.map { it.id })
    }

    @Test
    fun topEarnersHandlesEmptyList() {
        assertTrue(TopEarnersHeap().topNBySalary(emptyList(), count = 5).isEmpty())
    }

    @Test
    fun topEarnersClampsCountAboveListSize() {
        val result = TopEarnersHeap().topNBySalary(
            employees = listOf(employee(id = 1, salary = 10.0), employee(id = 2, salary = 20.0)),
            count = 10,
        )
        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    fun topEarnersHandlesTies() {
        val all = listOf(
            employee(id = 1, salary = 100.0),
            employee(id = 2, salary = 100.0),
            employee(id = 3, salary = 100.0),
        )
        val result = TopEarnersHeap().topNBySalary(all, count = 2)
        assertEquals(2, result.size)
        assertTrue(result.all { it.salary == 100.0 })
    }
}

internal fun employee(
    id: Long = 1,
    name: String = "Test User",
    email: String = "test$id@example.com",
    phone: String = "900000000$id",
    department: Department = Department.Engineering,
    salary: Double = 1000.0,
): Employee = Employee(
    id = id,
    fullName = name,
    email = email,
    phone = phone,
    normalizedPhone = phone,
    address = "Address line",
    gender = Gender.PreferNotToSay,
    department = department,
    skills = listOf(Skill.Kotlin),
    employmentType = EmploymentType.FullTime,
    isActive = true,
    joiningDateEpochMillis = 1_700_000_000_000,
    salary = salary,
    createdAt = 1_700_000_000_000,
    updatedAt = 1_700_000_000_000,
)

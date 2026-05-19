package com.example.simpleemployeemanagementapp.domain.algorithms

import com.example.simpleemployeemanagementapp.domain.model.Employee

enum class DuplicateCheckResult {
    None,
    Email,
    Phone,
    Both,
}

class DuplicateEmployeeIndex {
    private val emailIndex = mutableMapOf<String, Long>()
    private val phoneIndex = mutableMapOf<String, Long>()

    /**
     * Rebuilds email and phone hash indexes from the current employee list.
     * Time complexity: O(n), where n is the number of employees.
     * Space complexity: O(n), because two maps hold one entry per employee.
     */
    fun rebuild(employees: List<Employee>) {
        emailIndex.clear()
        phoneIndex.clear()
        employees.forEach(::add)
    }

    /**
     * Checks for duplicate email or normalized phone before persist.
     * Time complexity: O(1) average, because hash-map lookup is constant on average.
     * Space complexity: O(1), because this check allocates no data proportional to employees.
     */
    fun findDuplicate(email: String, normalizedPhone: String, editingEmployeeId: Long? = null): DuplicateCheckResult {
        val emailOwner = emailIndex[email.lowercase()]
        val phoneOwner = phoneIndex[normalizedPhone]
        val emailDuplicate = emailOwner != null && emailOwner != editingEmployeeId
        val phoneDuplicate = phoneOwner != null && phoneOwner != editingEmployeeId
        return when {
            emailDuplicate && phoneDuplicate -> DuplicateCheckResult.Both
            emailDuplicate -> DuplicateCheckResult.Email
            phoneDuplicate -> DuplicateCheckResult.Phone
            else -> DuplicateCheckResult.None
        }
    }

    fun add(employee: Employee) {
        emailIndex[employee.email.lowercase()] = employee.id
        phoneIndex[employee.normalizedPhone] = employee.id
    }

    fun remove(employee: Employee) {
        emailIndex.remove(employee.email.lowercase())
        phoneIndex.remove(employee.normalizedPhone)
    }
}


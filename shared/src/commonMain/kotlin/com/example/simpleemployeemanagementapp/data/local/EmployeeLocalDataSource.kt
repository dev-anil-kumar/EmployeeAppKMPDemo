package com.example.simpleemployeemanagementapp.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.simpleemployeemanagementapp.data.local.db.EmployeeDatabase
import com.example.simpleemployeemanagementapp.data.local.db.Employees
import com.example.simpleemployeemanagementapp.data.local.db.EmployeesQueries
import com.example.simpleemployeemanagementapp.domain.model.Employee
import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument
import com.example.simpleemployeemanagementapp.domain.model.Skill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class EmployeeLocalDataSource(driverFactory: DatabaseDriverFactory) {
    private val database = EmployeeDatabase(driverFactory.create())
    private val queries = database.employeesQueries

    fun observeEmployees(): Flow<List<Employee>> =
        queries.selectAll()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map(Employees::toDomain) }

    suspend fun getEmployee(id: Long): Employee? = withContext(Dispatchers.IO) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    // Insert + lastInsertRowId atomically — protects against connection-pool races on Native driver.
    suspend fun insert(employee: Employee): Employee = withContext(Dispatchers.IO) {
        val now = Clock.System.now().toEpochMilliseconds()
        val toInsert = employee.copy(createdAt = now, updatedAt = now)
        database.transactionWithResult {
            queries.bindInsert(toInsert)
            val newId = queries.lastInsertRowId().executeAsOne()
            toInsert.copy(id = newId)
        }
    }

    // Read-existing + update wrapped together so the timestamp echoed back matches the row written.
    suspend fun update(employee: Employee): Employee? = withContext(Dispatchers.IO) {
        val now = Clock.System.now().toEpochMilliseconds()
        database.transactionWithResult {
            val existing = queries.selectById(employee.id).executeAsOneOrNull()
                ?: return@transactionWithResult null
            queries.bindUpdate(employee, updatedAt = now)
            employee.copy(createdAt = existing.created_at, updatedAt = now)
        }
    }

    suspend fun delete(id: Long): Employee? = withContext(Dispatchers.IO) {
        database.transactionWithResult {
            val existing = queries.selectById(id).executeAsOneOrNull()?.toDomain()
                ?: return@transactionWithResult null
            queries.deleteById(id)
            existing
        }
    }

    suspend fun restore(employee: Employee): Employee = withContext(Dispatchers.IO) {
        database.transactionWithResult {
            queries.bindUpsert(employee)
            employee
        }
    }
}

private fun EmployeesQueries.bindInsert(employee: Employee) = with(employee) {
    insert(
        full_name = fullName,
        email = email,
        phone = phone,
        normalized_phone = normalizedPhone,
        address = address,
        gender = gender.name,
        department = department.name,
        skills = skills.joinToString(",") { it.name },
        employment_type = employmentType.name,
        is_active = isActive,
        joining_date_epoch_millis = joiningDateEpochMillis,
        salary = salary,
        profile_image_path = profileImagePath,
        resume_path = resume?.path,
        resume_name = resume?.name,
        resume_size_bytes = resume?.sizeBytes,
        resume_mime_type = resume?.mimeType,
        created_at = createdAt,
        updated_at = updatedAt,
    )
}

private fun EmployeesQueries.bindUpdate(employee: Employee, updatedAt: Long) = with(employee) {
    update(
        full_name = fullName,
        email = email,
        phone = phone,
        normalized_phone = normalizedPhone,
        address = address,
        gender = gender.name,
        department = department.name,
        skills = skills.joinToString(",") { it.name },
        employment_type = employmentType.name,
        is_active = isActive,
        joining_date_epoch_millis = joiningDateEpochMillis,
        salary = salary,
        profile_image_path = profileImagePath,
        resume_path = resume?.path,
        resume_name = resume?.name,
        resume_size_bytes = resume?.sizeBytes,
        resume_mime_type = resume?.mimeType,
        updated_at = updatedAt,
        id = id,
    )
}

private fun EmployeesQueries.bindUpsert(employee: Employee) = with(employee) {
    upsert(
        id = id,
        full_name = fullName,
        email = email,
        phone = phone,
        normalized_phone = normalizedPhone,
        address = address,
        gender = gender.name,
        department = department.name,
        skills = skills.joinToString(",") { it.name },
        employment_type = employmentType.name,
        is_active = isActive,
        joining_date_epoch_millis = joiningDateEpochMillis,
        salary = salary,
        profile_image_path = profileImagePath,
        resume_path = resume?.path,
        resume_name = resume?.name,
        resume_size_bytes = resume?.sizeBytes,
        resume_mime_type = resume?.mimeType,
        created_at = createdAt,
        updated_at = updatedAt,
    )
}

private fun Employees.toDomain(): Employee {
    val resume = if (resume_path != null && resume_name != null && resume_mime_type != null && resume_size_bytes != null) {
        ResumeDocument(resume_path, resume_name, resume_size_bytes, resume_mime_type)
    } else {
        null
    }
    return Employee(
        id = id,
        fullName = full_name,
        email = email,
        phone = phone,
        normalizedPhone = normalized_phone,
        address = address,
        gender = enumValueOf(gender),
        department = enumValueOf(department),
        skills = skills.split(",").filter { it.isNotBlank() }.map { enumValueOf<Skill>(it) },
        employmentType = enumValueOf(employment_type),
        isActive = is_active,
        joiningDateEpochMillis = joining_date_epoch_millis,
        salary = salary,
        profileImagePath = profile_image_path,
        resume = resume,
        createdAt = created_at,
        updatedAt = updated_at,
    )
}

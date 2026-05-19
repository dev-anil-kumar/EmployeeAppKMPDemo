package com.example.simpleemployeemanagementapp.domain.model

enum class Gender(val label: String) {
    Male("Male"),
    Female("Female"),
    PreferNotToSay("Prefer not to say"),
}

enum class Department(val label: String) {
    Engineering("Engineering"),
    Hr("HR"),
    Sales("Sales"),
    Finance("Finance"),
    Design("Design"),
    Ops("Ops"),
}

enum class Skill(val label: String) {
    Kotlin("Kotlin"),
    Compose("Compose"),
    Swift("Swift"),
    Sql("SQL"),
    Testing("Testing"),
    Product("Product"),
    Design("Design"),
    Communication("Communication"),
}

enum class EmploymentType(val label: String) {
    FullTime("Full-Time"),
    PartTime("Part-Time"),
    Contract("Contract"),
}

data class ResumeDocument(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
) {
    val formattedSize: String
        get() = when {
            sizeBytes >= 1024 * 1024 -> "${sizeBytes / (1024 * 1024)} MB"
            sizeBytes >= 1024 -> "${sizeBytes / 1024} KB"
            else -> "$sizeBytes B"
        }

    /** Short badge label derived from the actual file type (PDF / DOCX / DOC / FILE). */
    val displayType: String
        get() = when {
            name.endsWith(".pdf", ignoreCase = true) || mimeType == "application/pdf" -> "PDF"
            name.endsWith(".docx", ignoreCase = true) ||
                mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "DOCX"
            name.endsWith(".doc", ignoreCase = true) || mimeType == "application/msword" -> "DOC"
            else -> "FILE"
        }
}

data class Employee(
    val id: Long = 0,
    val fullName: String,
    val email: String,
    val phone: String,
    val normalizedPhone: String,
    val address: String,
    val gender: Gender,
    val department: Department,
    val skills: List<Skill>,
    val employmentType: EmploymentType,
    val isActive: Boolean,
    val joiningDateEpochMillis: Long,
    val salary: Double,
    val profileImagePath: String? = null,
    val resume: ResumeDocument? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

data class EmployeeDraft(
    val id: Long? = null,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val gender: Gender? = null,
    val department: Department? = null,
    val skills: Set<Skill> = emptySet(),
    val employmentType: EmploymentType? = null,
    val isActive: Boolean = true,
    val joiningDateEpochMillis: Long? = null,
    val salary: String = "",
    val profileImagePath: String? = null,
    val resume: ResumeDocument? = null,
)


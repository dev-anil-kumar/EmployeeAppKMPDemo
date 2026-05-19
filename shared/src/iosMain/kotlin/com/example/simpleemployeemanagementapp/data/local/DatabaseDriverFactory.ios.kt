package com.example.simpleemployeemanagementapp.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.example.simpleemployeemanagementapp.data.local.db.EmployeeDatabase

actual class DatabaseDriverFactory {
    actual fun create(): SqlDriver =
        NativeSqliteDriver(EmployeeDatabase.Schema, "employees_v2.db")
}

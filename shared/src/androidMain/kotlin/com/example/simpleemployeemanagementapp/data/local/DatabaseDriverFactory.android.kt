package com.example.simpleemployeemanagementapp.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.simpleemployeemanagementapp.data.local.db.EmployeeDatabase

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun create(): SqlDriver =
        AndroidSqliteDriver(EmployeeDatabase.Schema, context, DB_NAME)
}

private const val DB_NAME = "employees_v2.db"

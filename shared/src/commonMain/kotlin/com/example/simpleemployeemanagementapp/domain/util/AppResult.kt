package com.example.simpleemployeemanagementapp.domain.util

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String) : AppResult<Nothing>
}

inline fun <T> appResult(fallback: String = "Something went wrong.", block: () -> T?): AppResult<T> =
    try {
        block()?.let { AppResult.Success(it) } ?: AppResult.Error(fallback)
    } catch (t: Throwable) {
        AppResult.Error(t.message ?: fallback)
    }

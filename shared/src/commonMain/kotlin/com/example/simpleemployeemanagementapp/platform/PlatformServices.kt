package com.example.simpleemployeemanagementapp.platform

import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument

data class PickedImage(val path: String)

interface EmployeeMediaPicker {
    suspend fun takePhoto(): PickedImage?
    suspend fun chooseImage(): PickedImage?
    suspend fun chooseResume(): ResumeDocument?
}


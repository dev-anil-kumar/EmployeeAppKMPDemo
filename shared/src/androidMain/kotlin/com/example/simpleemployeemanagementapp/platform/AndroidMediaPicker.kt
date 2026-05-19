package com.example.simpleemployeemanagementapp.platform

import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument

/** Activity-backed host installed by [MainActivity] for the lifetime of the activity. */
interface AndroidMediaPickerHost {
    suspend fun takePhoto(): PickedImage?
    suspend fun chooseImage(): PickedImage?
    suspend fun chooseResume(): ResumeDocument?
}

/** Global handle to the currently attached [AndroidMediaPickerHost]. */
object AndroidMediaPickerRegistry {
    @Volatile
    var host: AndroidMediaPickerHost? = null
}

/** Delegates each call to the activity-bound host. Returns null if no activity is attached. */
class AndroidEmployeeMediaPicker : EmployeeMediaPicker {
    override suspend fun takePhoto(): PickedImage? =
        AndroidMediaPickerRegistry.host?.takePhoto()

    override suspend fun chooseImage(): PickedImage? =
        AndroidMediaPickerRegistry.host?.chooseImage()

    override suspend fun chooseResume(): ResumeDocument? =
        AndroidMediaPickerRegistry.host?.chooseResume()
}

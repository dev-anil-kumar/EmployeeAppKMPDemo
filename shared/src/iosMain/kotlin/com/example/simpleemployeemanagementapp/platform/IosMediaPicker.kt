package com.example.simpleemployeemanagementapp.platform

import com.example.simpleemployeemanagementapp.domain.model.ResumeDocument

/** Swift-side host. Suspend funcs return `null` when the user cancels. */
interface IosMediaPickerHost {
    suspend fun takePhoto(): PickedImage?
    suspend fun chooseImage(): PickedImage?
    suspend fun chooseResume(): ResumeDocument?
}

/** Global handle to the Swift-side host. Swift sets this on app launch. */
object IosMediaPickerRegistry {
    var host: IosMediaPickerHost? = null
}

class IosEmployeeMediaPicker : EmployeeMediaPicker {
    override suspend fun takePhoto(): PickedImage? = requireHost("takePhoto").takePhoto()
    override suspend fun chooseImage(): PickedImage? = requireHost("chooseImage").chooseImage()
    override suspend fun chooseResume(): ResumeDocument? = requireHost("chooseResume").chooseResume()

    private fun requireHost(op: String): IosMediaPickerHost {
        val host = IosMediaPickerRegistry.host
        if (host == null) {
            // Crash loudly so the misconfiguration shows in logs / the device debugger.
            error("IosMediaPickerRegistry.host is null when calling $op(). Did iOSApp.init() set it?")
        }
        return host
    }
}

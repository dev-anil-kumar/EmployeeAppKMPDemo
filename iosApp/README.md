# iOS App

Self-contained SwiftUI host for the Compose Multiplatform shared module.

## How it works

- `iOSApp.swift` is the SwiftUI entry point. On launch it:
    1. Calls `HelperKt.doInitKoin()` (Kotlin) to start Koin with the iOS platform module + the common app module.
    2. Installs `SwiftMediaPickerHost` into the `IosMediaPickerRegistry` — this is how the Kotlin layer reaches UIKit pickers for camera, photo library, and documents.
    3. Hosts `EmployeeAppViewController()` (a `ComposeUIViewController`) inside a `UIViewControllerRepresentable`, so the entire Compose UI renders inside SwiftUI.
- `SwiftMediaPickerHost.swift` implements the Kotlin `IosMediaPickerHost` interface using:
    - **Camera** → `UIImagePickerController` with `.camera` source
    - **Photo library** → `PHPickerViewController` (iOS 14+; no permission needed for read-only photos)
    - **Documents** → `UIDocumentPickerViewController` with PDF/DOC/DOCX `UTType`s
  Picked files are written to `Documents/profile_images/` and `Documents/resumes/`.

## Requirements

- Xcode 15 or later
- iOS 16.0 Simulator/device
- The repo root must contain a working `./gradlew` (it's used by the Xcode "Build Shared KMM Framework" build phase).

## Build & run

```bash
# From the repo root:
open SimpleEmployeeManagementApp/iosApp/iosApp.xcodeproj
```

Pick the **iosApp** scheme and a simulator, then **Run**. The first build is slower because it runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` to produce `shared.framework`; subsequent runs are cached.

If you ever need to wipe the SQLite database from a simulator install, delete the app from the simulator (the DB lives in the app's sandbox under `Documents/`).

## File layout

```
iosApp/
├── iosApp.xcodeproj/
│   └── project.pbxproj            # Single SwiftUI app target + KMM build phase
└── iosApp/
    ├── iOSApp.swift                # SwiftUI entry, Koin init, Compose bridge
    ├── SwiftMediaPickerHost.swift  # Camera / photos / documents implementation
    ├── Info.plist                  # Camera + Photo Library usage descriptions
    └── Assets.xcassets/            # App icon + accent color slots
```

## Functionality on iOS

All the Compose-Multiplatform features run unchanged on iOS:
- Dashboard list with search / filter / sort / pagination (20 / page)
- Add / edit / view employee
- Form validation on change (no blur trigger)
- Top earners + department summary
- Delete with undo snackbar
- Light + dark theme follows the system

iOS-specific:
- Real camera & photo library pickers
- Real document picker for PDF / DOC / DOCX
- SQLite persistence via SQLDelight's native driver (`employees_v2.db` under `Documents/`)
- Picked profile photos render inline via `UIImage(contentsOfFile:)` → `ImageBitmap`

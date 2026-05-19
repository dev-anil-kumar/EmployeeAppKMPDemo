import SwiftUI
import shared

@main
struct iOSApp: App {

    init() {
        NSLog("[MediaPicker] iOSApp.init() starting")
        EmployeeAppEntryPointKt.doInitKoin()
        let host = SwiftMediaPickerHost()
        IosMediaPickerRegistry.shared.host = host
        NSLog("[MediaPicker] host registered: \(String(describing: IosMediaPickerRegistry.shared.host))")
    }

    var body: some Scene {
        WindowGroup {
            ComposeRootView()
                .ignoresSafeArea(.keyboard)
        }
    }
}

/// Bridge between SwiftUI and the shared Compose Multiplatform UI.
struct ComposeRootView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        EmployeeAppEntryPointKt.EmployeeAppViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

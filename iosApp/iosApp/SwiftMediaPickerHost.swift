import Foundation
import PhotosUI
import UIKit
import UniformTypeIdentifiers
import shared

/// Implements Kotlin's `IosMediaPickerHost` using UIKit pickers.
///
/// All public funcs are bridged from Kotlin `suspend` interface methods.
/// Delegates are stored strongly on `self` so they survive async callbacks
/// from PHPicker's `loadObject` (which can fire after the picker is dismissed).
final class SwiftMediaPickerHost: NSObject, IosMediaPickerHost {

    private var imagePickerDelegate: ImagePickerDelegate?
    private var photoPickerDelegate: PhotoPickerDelegate?
    private var documentPickerDelegate: DocumentPickerDelegate?

    // MARK: - Kotlin-facing API

    func takePhoto() async throws -> PickedImage? {
        NSLog("[MediaPicker] takePhoto() entered")
        return await presentImagePicked { presenter, finish in
            self.presentCamera(on: presenter, finish: finish)
        }
    }

    func chooseImage() async throws -> PickedImage? {
        NSLog("[MediaPicker] chooseImage() entered")
        return await presentImagePicked { presenter, finish in
            self.presentPhotoLibrary(on: presenter, finish: finish)
        }
    }

    func chooseResume() async throws -> ResumeDocument? {
        NSLog("[MediaPicker] chooseResume() entered")
        return await presentResume()
    }

    // MARK: - Generic image-picker continuation wrapper

    private func presentImagePicked(
        _ body: @escaping @MainActor (_ presenter: UIViewController, _ finish: @escaping (PickedImage?) -> Void) -> Void
    ) async -> PickedImage? {
        await withCheckedContinuation { (cont: CheckedContinuation<PickedImage?, Never>) in
            Task { @MainActor in
                // Give the Compose bottom sheet a moment to finish its dismiss animation before
                // we try to present on top of it — UIKit silently drops `present(_:)` when the
                // presenter currently has another modal in the middle of being dismissed.
                try? await Task.sleep(nanoseconds: 350_000_000)

                guard let presenter = self.topPresenter() else {
                    NSLog("[MediaPicker] No view controller available to present picker.")
                    cont.resume(returning: nil)
                    return
                }
                NSLog("[MediaPicker] topPresenter = \(type(of: presenter))")

                var didResume = false
                body(presenter) { result in
                    guard !didResume else { return }
                    didResume = true
                    cont.resume(returning: result)
                }
            }
        }
    }

    // MARK: - Camera

    @MainActor
    private func presentCamera(on presenter: UIViewController, finish: @escaping (PickedImage?) -> Void) {
        guard UIImagePickerController.isSourceTypeAvailable(.camera) else {
            NSLog("[MediaPicker] Camera not available (simulator or no hardware).")
            finish(nil)
            return
        }
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.allowsEditing = false
        picker.modalPresentationStyle = .fullScreen

        let delegate = ImagePickerDelegate { [weak self] image in
            // The delegate has already dismissed the picker — process and finish.
            guard let self = self else { finish(nil); return }
            if let image = image, let url = self.writeImage(image, to: "profile_images") {
                finish(PickedImage(path: url.path))
            } else {
                finish(nil)
            }
            self.imagePickerDelegate = nil
        }
        self.imagePickerDelegate = delegate
        picker.delegate = delegate
        NSLog("[MediaPicker] presenting camera picker")
        presenter.present(picker, animated: true)
    }

    // MARK: - Photo library

    @MainActor
    private func presentPhotoLibrary(on presenter: UIViewController, finish: @escaping (PickedImage?) -> Void) {
        var config = PHPickerConfiguration(photoLibrary: .shared())
        config.filter = .images
        config.selectionLimit = 1
        let picker = PHPickerViewController(configuration: config)

        let delegate = PhotoPickerDelegate { [weak self] image in
            // The delegate has already dismissed the picker — process and finish.
            guard let self = self else { finish(nil); return }
            if let image = image, let url = self.writeImage(image, to: "profile_images") {
                finish(PickedImage(path: url.path))
            } else {
                finish(nil)
            }
            self.photoPickerDelegate = nil
        }
        self.photoPickerDelegate = delegate
        picker.delegate = delegate
        NSLog("[MediaPicker] presenting photo library picker")
        presenter.present(picker, animated: true)
    }

    // MARK: - Document picker

    private func presentResume() async -> ResumeDocument? {
        await withCheckedContinuation { (cont: CheckedContinuation<ResumeDocument?, Never>) in
            Task { @MainActor in
                try? await Task.sleep(nanoseconds: 350_000_000)

                guard let presenter = self.topPresenter() else {
                    NSLog("[MediaPicker] No view controller available for document picker.")
                    cont.resume(returning: nil)
                    return
                }
                NSLog("[MediaPicker] topPresenter (resume) = \(type(of: presenter))")

                let picker = UIDocumentPickerViewController(
                    forOpeningContentTypes: self.documentTypes(),
                    asCopy: true
                )
                picker.allowsMultipleSelection = false
                picker.shouldShowFileExtensions = true

                var didResume = false
                let delegate = DocumentPickerDelegate { [weak self] url in
                    // The delegate has already dismissed the picker — process and finish.
                    guard !didResume else { return }
                    didResume = true
                    guard let self = self, let pickedUrl = url else {
                        cont.resume(returning: nil)
                        return
                    }
                    cont.resume(returning: self.copyResume(from: pickedUrl))
                    self.documentPickerDelegate = nil
                }
                self.documentPickerDelegate = delegate
                picker.delegate = delegate
                NSLog("[MediaPicker] presenting document picker")
                presenter.present(picker, animated: true)
            }
        }
    }

    private func documentTypes() -> [UTType] {
        var types: [UTType] = [.pdf]
        if let doc = UTType("com.microsoft.word.doc") ?? UTType(filenameExtension: "doc") {
            types.append(doc)
        }
        if let docx = UTType("org.openxmlformats.wordprocessingml.document")
            ?? UTType(filenameExtension: "docx") {
            types.append(docx)
        }
        return types
    }

    // MARK: - View controller traversal

    @MainActor
    private func topPresenter() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let scene = scenes.first(where: { $0.activationState == .foregroundActive }) ?? scenes.first
        let window = scene?.windows.first(where: { $0.isKeyWindow }) ?? scene?.windows.first
        var top = window?.rootViewController
        while let presented = top?.presentedViewController, !presented.isBeingDismissed {
            top = presented
        }
        return top
    }

    // MARK: - File I/O

    private func appDirectory(_ subdir: String) -> URL {
        let base = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        let dir = base.appendingPathComponent(subdir, isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }

    private func newFile(in subdir: String, ext: String) -> URL {
        appDirectory(subdir).appendingPathComponent("\(Int(Date().timeIntervalSince1970 * 1000))\(ext)")
    }

    private func writeImage(_ image: UIImage, to subdir: String) -> URL? {
        guard let data = image.jpegData(compressionQuality: 0.9) else {
            NSLog("[MediaPicker] jpegData returned nil.")
            return nil
        }
        let url = newFile(in: subdir, ext: ".jpg")
        do {
            try data.write(to: url)
            return url
        } catch {
            NSLog("[MediaPicker] writeImage failed: \(error)")
            return nil
        }
    }

    private func copyResume(from source: URL) -> ResumeDocument? {
        let ext = source.pathExtension.isEmpty ? "" : ".\(source.pathExtension)"
        let dest = newFile(in: "resumes", ext: ext)
        let didStart = source.startAccessingSecurityScopedResource()
        defer { if didStart { source.stopAccessingSecurityScopedResource() } }
        do {
            try? FileManager.default.removeItem(at: dest)
            try FileManager.default.copyItem(at: source, to: dest)
        } catch {
            NSLog("[MediaPicker] copyResume failed: \(error)")
            return nil
        }
        guard let attrs = try? FileManager.default.attributesOfItem(atPath: dest.path),
              let size = (attrs[.size] as? NSNumber)?.int64Value
        else {
            NSLog("[MediaPicker] could not stat copied resume.")
            return nil
        }
        let mime = UTType(filenameExtension: dest.pathExtension)?.preferredMIMEType
            ?? "application/octet-stream"
        return ResumeDocument(
            path: dest.path,
            name: source.lastPathComponent,
            sizeBytes: size,
            mimeType: mime
        )
    }
}

// MARK: - UIKit delegates (strongly retained by `SwiftMediaPickerHost`)

private final class ImagePickerDelegate: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
    let onResult: (UIImage?) -> Void
    init(_ onResult: @escaping (UIImage?) -> Void) { self.onResult = onResult }

    func imagePickerController(
        _ picker: UIImagePickerController,
        didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]
    ) {
        // Dismiss FIRST so the camera UI goes away immediately; then surface the result.
        picker.dismiss(animated: true)
        onResult(info[.originalImage] as? UIImage)
    }

    func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
        picker.dismiss(animated: true)
        onResult(nil)
    }
}

private final class PhotoPickerDelegate: NSObject, PHPickerViewControllerDelegate {
    let onResult: (UIImage?) -> Void
    init(_ onResult: @escaping (UIImage?) -> Void) { self.onResult = onResult }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        // PHPicker does NOT auto-dismiss on selection — must dismiss explicitly here, BEFORE
        // the (async) image-bytes load, or the picker appears frozen for the user.
        picker.dismiss(animated: true)

        guard let provider = results.first?.itemProvider,
              provider.canLoadObject(ofClass: UIImage.self)
        else {
            onResult(nil)
            return
        }
        // Capture `onResult` directly so the closure survives even if `self` is freed
        // before `loadObject`'s background callback fires.
        let cb = onResult
        provider.loadObject(ofClass: UIImage.self) { object, error in
            if let error = error {
                NSLog("[MediaPicker] PHPicker loadObject error: \(error)")
            }
            DispatchQueue.main.async {
                cb(object as? UIImage)
            }
        }
    }
}

private final class DocumentPickerDelegate: NSObject, UIDocumentPickerDelegate {
    let onResult: (URL?) -> Void
    init(_ onResult: @escaping (URL?) -> Void) { self.onResult = onResult }

    func documentPicker(
        _ controller: UIDocumentPickerViewController,
        didPickDocumentsAt urls: [URL]
    ) {
        controller.dismiss(animated: true)
        onResult(urls.first)
    }

    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) {
        controller.dismiss(animated: true)
        onResult(nil)
    }
}

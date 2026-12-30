import Foundation
import IdentixiaFaceSDK

/// The native side of the hybrid workspace: points the SDK at the models in the app, writes the grant,
/// activates license keys, and runs ix.face/1 requests on one SDK context. Calls are serialized on one queue.
public final class IdentixiaBridge {
    public static let shared = IdentixiaBridge()
    public let queue = DispatchQueue(label: "com.identixia.hybrid")
    private var sdk = IdentixiaFaceSDK()
    private var contexts: [String: IdentixiaFaceSDK] = [:]

    public static func failure(_ message: String) -> NSError {
        NSError(domain: "Identixia", code: 1, userInfo: [NSLocalizedDescriptionKey: message])
    }

    /// The models the app bundles in identixia/models, or the ones inside an SDK framework that carries them.
    public static func modelRoot() throws -> String {
        if let bundled = Bundle.main.resourceURL?.appendingPathComponent("identixia/models"), hasCatalog(bundled) { return bundled.path }
        let framework = Bundle(identifier: "com.identixia.FaceSDK")?.bundleURL
            ?? Bundle.main.privateFrameworksURL!.appendingPathComponent("IdentixiaFaceSDK.framework")
        let embedded = framework.appendingPathComponent("identixia/models")
        guard hasCatalog(embedded) else {
            throw failure("The app has no Identixia models. Bundle catalog.ixm and the licensed model files as identixia/models in the app's resources.")
        }
        return embedded.path
    }

    private static func hasCatalog(_ folder: URL) -> Bool {
        FileManager.default.fileExists(atPath: folder.appendingPathComponent("catalog.ixm").path)
    }

    public func setup(grant: String) throws -> [String: Any] {
        let root = try FileManager.default.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true)
            .appendingPathComponent("identixia", isDirectory: true)
        try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        let grantFile = root.appendingPathComponent("grant.json")
        try Data(grant.utf8).write(to: grantFile, options: .atomic)
        return ["modelRoot": try Self.modelRoot(), "grantPath": grantFile.path, "platform": "ios"]
    }

    /// Activates a license key for this process; throws when the key is refused.
    public func activate(license: String) throws -> Int {
        let status = ix_face_activate(license)
        guard status == 0 else { throw Self.failure("The license was not accepted (status \(status)).") }
        return 0
    }

    /// Opens a pipeline and keeps every opened pipeline so later requests do not reload models.
    public func open(config: String) throws {
        guard let object = try JSONSerialization.jsonObject(with: Data(config.utf8)) as? [String: Any] else {
            throw Self.failure("The configuration must be a JSON object.")
        }
        let pipeline = object["pipeline"] as? String ?? "default"
        if let existing = contexts[pipeline] {
            sdk = existing
            return
        }
        let opened = IdentixiaFaceSDK()
        try opened.open(config: object)
        contexts[pipeline] = opened
        sdk = opened
    }

    /// Runs a request; parts are base64 images by name. Returns the response JSON.
    public func execute(request: String, parts: [String: String]) throws -> String {
        guard let object = try JSONSerialization.jsonObject(with: Data(request.utf8)) as? [String: Any] else {
            throw Self.failure("The request must be a JSON object.")
        }
        var data: [String: Data] = [:]
        for (name, value) in parts {
            guard let bytes = Data(base64Encoded: value, options: .ignoreUnknownCharacters) else { throw Self.failure("Part \(name) is not base64.") }
            data[name] = bytes
        }
        let response = try sdk.execute(request: object, parts: data)
        return String(decoding: try JSONSerialization.data(withJSONObject: response), as: UTF8.self)
    }

    /// Answers a bridge call by method name, on the bridge queue.
    public func call(_ method: String, _ args: [String: Any], done: @escaping (Result<Any, Error>) -> Void) {
        queue.async { [self] in
            do {
                switch method {
                case "setup": done(.success(try setup(grant: args["grant"] as? String ?? "")))
                case "activate": done(.success(try activate(license: args["license"] as? String ?? "")))
                case "open": try open(config: args["config"] as? String ?? "{}"); done(.success(NSNull()))
                case "execute": done(.success(try execute(request: args["request"] as? String ?? "{}", parts: args["parts"] as? [String: String] ?? [:])))
                default: throw Self.failure("Unknown method \(method).")
                }
            } catch {
                done(.failure(error))
            }
        }
    }
}

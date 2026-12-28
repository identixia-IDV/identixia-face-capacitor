import Capacitor
import Foundation

/// The Identixia Face SDK for Capacitor: each method runs on the bridge queue and resolves with { value }.
@objc(IdentixiaFaceSdkPlugin)
public class IdentixiaFaceSdkPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "IdentixiaFaceSdkPlugin"
    public let jsName = "IdentixiaFaceSDK"
    public let pluginMethods: [CAPPluginMethod] = ["setup", "activate", "open", "execute"].map {
        CAPPluginMethod(name: $0, returnType: CAPPluginReturnPromise)
    }

    @objc func setup(_ call: CAPPluginCall) { run("setup", call) }
    @objc func activate(_ call: CAPPluginCall) { run("activate", call) }
    @objc func open(_ call: CAPPluginCall) { run("open", call) }
    @objc func execute(_ call: CAPPluginCall) { run("execute", call) }

    private func run(_ method: String, _ call: CAPPluginCall) {
        IdentixiaBridge.shared.call(method, call.options as? [String: Any] ?? [:]) { result in
            switch result {
            case .success(let value): call.resolve(["value": value])
            case .failure(let error): call.reject(error.localizedDescription)
            }
        }
    }
}

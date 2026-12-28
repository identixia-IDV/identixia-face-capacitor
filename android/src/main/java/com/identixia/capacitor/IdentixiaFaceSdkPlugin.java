package com.identixia.capacitor;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.identixia.hybrid.IdentixiaBridge;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The Identixia Face SDK for Capacitor: each method runs on one worker thread and resolves with { value }. */
@CapacitorPlugin(name = "IdentixiaFaceSDK")
public class IdentixiaFaceSdkPlugin extends Plugin {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private IdentixiaBridge bridge;

    @Override
    public void load() {
        bridge = new IdentixiaBridge(getContext());
    }

    @PluginMethod
    public void setup(PluginCall call) {
        run("setup", call);
    }

    @PluginMethod
    public void activate(PluginCall call) {
        run("activate", call);
    }

    @PluginMethod
    public void open(PluginCall call) {
        run("open", call);
    }

    @PluginMethod
    public void execute(PluginCall call) {
        run("execute", call);
    }

    private void run(String method, PluginCall call) {
        worker.execute(() -> {
            try {
                JSObject result = new JSObject();
                result.put("value", bridge.call(method, call.getData()));
                call.resolve(result);
            } catch (Throwable error) {
                call.reject(error.getMessage() != null ? error.getMessage() : error.toString());
            }
        });
    }

    @Override
    protected void handleOnDestroy() {
        worker.execute(bridge::close);
        worker.shutdown();
    }
}

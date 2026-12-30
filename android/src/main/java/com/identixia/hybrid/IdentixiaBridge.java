package com.identixia.hybrid;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Base64;

import com.identixia.FaceSdk;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The native side of the hybrid workspace: installs the models packaged in the app's assets, writes the grant,
 * activates license keys, and runs ix.face/1 requests on one SDK context. Calls are serialized.
 */
public final class IdentixiaBridge {
    private final Context context;
    private long ctx;
    private final Map<String, Long> contexts = new HashMap<>();

    public IdentixiaBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Copies the models to app storage once per install or update and writes the grant next to them. */
    public synchronized Map<String, Object> setup(String grant) throws IOException {
        File root = new File(context.getFilesDir(), "identixia");
        File models = new File(root, "models");
        File stamp = new File(root, ".installed");
        String version;
        try {
            version = String.valueOf(context.getPackageManager().getPackageInfo(context.getPackageName(), 0).lastUpdateTime);
        } catch (PackageManager.NameNotFoundException error) {
            version = "0";
        }
        if (!stamp.isFile() || !version.equals(read(stamp))) {
            String[] bundled = context.getAssets().list("identixia/models");
            if (bundled == null || !java.util.Arrays.asList(bundled).contains("catalog.ixm")) {
                throw new IOException("The app has no Identixia models. Bundle catalog.ixm and the licensed model files as assets/identixia/models.");
            }
            delete(models);
            copyAssets("identixia/models", models);
            write(stamp, version);
        }
        File grantFile = new File(root, "grant.json");
        write(grantFile, grant == null ? "" : grant);
        Map<String, Object> info = new HashMap<>();
        info.put("modelRoot", models.getPath());
        info.put("grantPath", grantFile.getPath());
        info.put("platform", "android");
        return info;
    }

    /** Activates a license key for this process; throws when the key is refused. */
    public synchronized int activate(String license) {
        FaceSdk.activate(license);
        return 0;
    }

    /** Opens a pipeline and keeps every opened pipeline so later requests do not reload models. */
    public synchronized void open(String config) {
        String pipeline = "default";
        try {
            pipeline = new org.json.JSONObject(config).optString("pipeline", "default");
        } catch (org.json.JSONException ignored) {
        }
        Long existing = contexts.get(pipeline);
        if (existing != null) {
            ctx = existing;
            return;
        }
        long opened = FaceSdk.open(config);
        contexts.put(pipeline, opened);
        ctx = opened;
    }

    /** Runs a request; parts are base64 images by name. Returns the response JSON. */
    public synchronized String execute(String request, Map<String, String> parts) {
        if (ctx == 0) throw new IllegalStateException("The SDK is not open.");
        List<String> names = new ArrayList<>();
        List<byte[]> bytes = new ArrayList<>();
        if (parts != null) {
            for (Map.Entry<String, String> part : parts.entrySet()) {
                names.add(part.getKey());
                bytes.add(Base64.decode(part.getValue(), Base64.DEFAULT));
            }
        }
        return FaceSdk.execute(ctx, request, names.toArray(new String[0]), bytes.toArray(new byte[0][]));
    }

    /** Answers a bridge call by method name; setup returns a JSON object, execute the response JSON text. */
    public Object call(String method, org.json.JSONObject args) throws Exception {
        switch (method) {
            case "setup":
                return new org.json.JSONObject(setup(args.optString("grant", "")));
            case "activate":
                return activate(args.optString("license", ""));
            case "open":
                open(args.optString("config", "{}"));
                return org.json.JSONObject.NULL;
            case "execute": {
                Map<String, String> parts = new HashMap<>();
                org.json.JSONObject given = args.optJSONObject("parts");
                if (given != null) {
                    for (java.util.Iterator<String> keys = given.keys(); keys.hasNext(); ) {
                        String name = keys.next();
                        parts.put(name, given.getString(name));
                    }
                }
                return execute(args.optString("request", "{}"), parts);
            }
            default:
                throw new IllegalArgumentException("Unknown method " + method);
        }
    }

    public synchronized void close() {
        for (long handle : contexts.values()) FaceSdk.close(handle);
        contexts.clear();
        ctx = 0;
    }

    private void copyAssets(String source, File destination) throws IOException {
        String[] children = context.getAssets().list(source);
        if (children != null && children.length > 0) {
            if (!destination.isDirectory() && !destination.mkdirs()) throw new IOException("Cannot create " + destination);
            for (String child : children) copyAssets(source + "/" + child, new File(destination, child));
            return;
        }
        try (InputStream input = context.getAssets().open(source); OutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[65536];
            for (int n; (n = input.read(buffer)) > 0; ) output.write(buffer, 0, n);
        }
    }

    private static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) delete(child);
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static String read(File file) throws IOException {
        try (InputStream input = new java.io.FileInputStream(file)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int n; (n = input.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        }
    }

    private static void write(File file, String text) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create " + parent);
        try (OutputStream output = new FileOutputStream(file)) {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }
}

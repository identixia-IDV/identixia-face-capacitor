# Identixia FaceSDK for Capacitor and Ionic

Capacitor plugin for face recognition and liveness detection in Ionic and hybrid Android and iOS apps.

<!-- identixia-sample-links -->
See the [Identixia Face SDK sample apps](https://github.com/identixia-IDV/identixia-face-samples) for platform examples and [release downloads](https://github.com/identixia-IDV/identixia-face-samples/releases).

On-device face recognition, face detection, and liveness detection. Ionic uses this same plugin.

## Install

```bash
npm install @identixia/capacitor-face-sdk
npx cap sync
```

```js
import { IdentixiaFaceSdk } from "@identixia/capacitor-face-sdk";
```

## Add the models to your app

The package holds no models. Put `catalog.ixm` and the licensed `.ixm` files in the app so that they end up here:

| Platform | Location in the app |
|---|---|
| Android | `assets/identixia/models/` (for example `android/app/src/main/assets/identixia/models/catalog.ixm`) |
| iOS | `identixia/models/` in the app's resources (add the folder as a folder reference) |

`setup` returns the model folder and fails with a clear message when the models are missing.

## Models, license, and grant

This package does not contain models. Download the edition you licensed:

```
https://downloads.identixia.com/facesdk/2.0.4/models/
```

Ship `catalog.ixm`, the model files, `license.txt`, and `grant.json` with the app or server.
A license key is required to open the models.

export interface IdentixiaFaceSdkPlugin {
  /** Installs the models, writes the grant, and returns where they are. */
  setup(options: { grant: string }): Promise<{ value: { modelRoot: string; grantPath: string; platform: "android" | "ios" } }>;
  /** Activates a license key; rejects when the key is refused. */
  activate(options: { license: string }): Promise<{ value: number }>;
  /** Opens the SDK on a pipeline: `{ pipeline, modelRoot, licenseRef }` as JSON. */
  open(options: { config: string }): Promise<{ value: null }>;
  /** Runs an ix.face/1 request; images are named parts in base64. Resolves with the response JSON. */
  execute(options: { request: string; parts: Record<string, string> }): Promise<{ value: string }>;
}

export declare const IdentixiaFaceSdk: IdentixiaFaceSdkPlugin;

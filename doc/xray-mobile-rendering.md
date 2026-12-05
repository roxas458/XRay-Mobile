# Rendering Engine 0.3.0

Native GLES remains the default. ANGLE is optional and experimental: the APK must contain both readable, nonempty arm64 libraries. The inherited build_angle.sh can be used to prepare them separately; the regular CI does not build ANGLE. System-private ANGLE files are not treated as an app-accessible pair. Vulkan is a translation backend, not a native Vulkan renderer. A preload fallback does not guarantee recovery if a driver fails later during EGL initialization.

Launcher displays advertised GLES and Vulkan feature; native engine logs actual GL renderer, vendor, GLSL, context version and texture/draw-buffer/attachment limits. Adreno and Mali support requires device validation; no performance gain is asserted. There is no new shader algorithm or texture memory allocator in this version.

Graphics settings: None preserves existing managed graphics keys except explicitly selected resolution. AtomicFile is used for user.ltx writes, and the launcher only records successful application. The 480p screen-aspect mode reduces requested pixel count; measure actual framebuffer size and FPS before drawing conclusions.

Validation: run bash scripts/test_mobile_rendering.sh and prior tests. On Adreno and Mali test native launch for each mode, 480p/native resolution, saving settings in game and relaunching, missing ANGLE pair, optional ANGLE Vulkan/GLES with suitable libraries, suspend/resume, shader compilation, visual correctness and memory. Record actual GL logs and compare frame times on the same scene. Device validation pending.

CI correction: 0.2.0 passed all 11 host tests but setup-android@v3 failed at its obsolete `sdkmanager tools` command. The Ubuntu workflow now invokes the preinstalled SDK manager directly and installs only the required packages. Native compilation remains pending.

Build hotfix: all 25 host tests and SDK setup passed; native compilation stopped in GameSpy at pthread_cancel, unavailable in Bionic. Android now uses GameSpy's existing GSI_NO_THREADS configuration with synchronous DNS. This deliberately does not emulate cancellation or change the submodule revision. Legacy GameSpy multiplayer and concurrency are not validated; the target is single-player. The full native build must still pass.

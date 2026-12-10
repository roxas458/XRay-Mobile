package org.openxray;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import org.libsdl.app.SDLActivity;

import java.io.File;
import java.util.Arrays;

public class OpenXRayActivity extends SDLActivity {

    private TouchOverlayView mTouchOverlay;
    private Integer mNativeTouchContext;

    // Called from the SDL game thread. All view changes stay on the Android UI thread.
    public void onNativeMenuModeChanged(boolean menu) {
        onNativeTouchContextChanged(menu ? TouchMath.CONTEXT_DIALOG : TouchMath.CONTEXT_GAME);
    }

    public void onNativeTouchContextChanged(int context) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            mNativeTouchContext = TouchMath.context(context);
            if (mTouchOverlay != null) mTouchOverlay.setNativeContext(mNativeTouchContext);
        });
    }
    private final android.os.Handler mPerformanceHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean mPerformanceSampling;
    private final Runnable mPerformanceTick = new Runnable() {
        @Override public void run() {
            if (!mPerformanceSampling) return;
            logPerformance("periodic");
            mPerformanceHandler.postDelayed(this, 30000L);
        }
    };

    private final Object mInitLock = new Object();
    private boolean mGameDataReady = false;
    private final LifecyclePolicy mLifecycle = new LifecyclePolicy();
    private boolean mInitStarted = false;
    private volatile boolean mPreparationCancelled = false;
    private static final Object GAME_DATA_IO_LOCK = new Object();
    private View mLoadingOverlay;
    private String mEffectiveRenderBackend = RenderPolicy.NATIVE;

    @Override
    protected String[] getLibraries() {
        return new String[] {
            "c++_shared",
            "SDL2",
            "openal",
            "xrCore",
            "xrAPI",
            "xrEngine",
            "xrRender_GL",
            "xrGame",
            "main"
        };
    }

    @Override
    public void loadLibraries() {
        if (RenderPolicy.isAngle(mEffectiveRenderBackend)) {
            try {
                org.libsdl.app.SDL.loadLibrary("c++_shared", this);
                org.libsdl.app.SDL.loadLibrary("EGL_angle", this);
                org.libsdl.app.SDL.loadLibrary("GLESv2_angle", this);
                AppLog.i("RenderBackend", "ANGLE preload succeeded");
            } catch (LinkageError | RuntimeException error) {
                AppLog.e("RenderBackend", "ANGLE preload failed; native driver requested", error);
                clearRenderEnvironment();
                mEffectiveRenderBackend = RenderPolicy.NATIVE;
                Toast.makeText(this, "ANGLE preload failed. Trying native OpenGL ES.", Toast.LENGTH_LONG).show();
            }
        }

        String[] libs = getLibraries();
        AppLog.i("Libraries", "Starting native library loading (" + libs.length + " libraries)...");

        for (int i = 0; i < libs.length; i++) {
            String lib = libs[i];
            AppLog.i("Libraries", "[" + (i + 1) + "/" + libs.length + "] Loading library: " + lib);
            try {
                org.libsdl.app.SDL.loadLibrary(lib, this);
                AppLog.i("Libraries", "  -> SUCCESS: " + lib);
            } catch (UnsatisfiedLinkError e) {
                AppLog.e("Libraries", "  -> FATAL: UnsatisfiedLinkError loading " + lib + ": " + e.getMessage(), e);
                AppLog.flush();
                throw e;
            } catch (Throwable t) {
                AppLog.e("Libraries", "  -> FATAL: Error loading " + lib + ": " + t.getMessage(), t);
                AppLog.flush();
                throw new RuntimeException("Failed to load native library: " + lib, t);
            }
        }
        AppLog.i("Libraries", "All native libraries loaded successfully.");
    }

    @Override
    protected String[] getArguments() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("extra_args")) {
            String argsStr = intent.getStringExtra("extra_args");
            if (argsStr != null && !argsStr.trim().isEmpty()) {
                java.util.List<String> list = new java.util.ArrayList<>();
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("([^\"\\s]+|\"[^\"]*\")").matcher(argsStr.trim());
                while (m.find()) {
                    String match = m.group(1);
                    if (match.startsWith("\"") && match.endsWith("\"") && match.length() >= 2) {
                        match = match.substring(1, match.length() - 1);
                    }
                    list.add(match);
                }
                if (!list.isEmpty()) {
                    return list.toArray(new String[0]);
                }
            }
        }
        return new String[] {
            "-soc",
            "-rgl",
            // There is no logo.bmp next to fsgame.ltx on Android, so ShowSplash()
            // would only log "Couldn't create surface from image" and exit again.
            "-nosplash",
            "-force_flushlog"
        };
    }

    @Override
    public void setOrientationBis(int w, int h, boolean resizable, String hint) {
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            Intent launchIntent = getIntent();
            boolean mobile = launchIntent != null && launchIntent.getBooleanExtra("extra_native_mobile_experience", false);
            // Keep the entire SDL surface, not just its touch overlay, outside cutouts.
            lp.layoutInDisplayCutoutMode = mobile
                    ? android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
                    : android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN | android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Intent intent = getIntent();
        String path = (intent != null && intent.hasExtra("extra_game_path")) 
            ? intent.getStringExtra("extra_game_path") 
            : null;
        AppLog.init(this, path);
        AppLog.i("Activity", "OpenXRayActivity onCreate started");
        // From here on the process is expected to die abnormally sometimes.
        // The marker is only removed in onDestroy, so whatever survives until
        // the next launcher start is what CrashReporter treats as a crash.
        CrashReporter.markGameStarted(this, path);

        String[] args = getArguments();
        AppLog.i("Activity", "Launch arguments: " + Arrays.toString(args));

        String renderBackend = (intent != null && intent.hasExtra("extra_render_backend"))
            ? intent.getStringExtra("extra_render_backend")
            : "native";
        AppLog.i("Activity", "Selected render backend: " + renderBackend);
        configureRenderBackend(renderBackend);
        // Set before SDL starts native initialization; explicitly clear on a standard launch.
        try {
            boolean mobile = intent != null && intent.getBooleanExtra("extra_native_mobile_experience", false);
            if (mobile) android.system.Os.setenv("XRAY_NATIVE_MOBILE_UI", "1", true);
            else android.system.Os.unsetenv("XRAY_NATIVE_MOBILE_UI");
        } catch (android.system.ErrnoException e) {
            AppLog.w("MobileUI", "Unable to apply native typography preference: " + e.getMessage());
        }
        try {
            android.system.Os.unsetenv("XRAY_MOBILE_MOD_ROOT");
            android.system.Os.unsetenv("XRAY_MOBILE_MOD_INDEX");
        } catch (android.system.ErrnoException e) {
            AppLog.w("Mods", "Unable to clear previous mod environment: " + e.getMessage());
        }

        super.onCreate(savedInstanceState);

        hideSystemUI();
        if (mLayout == null) {
            AppLog.e("Activity", "SDL layout unavailable; skipping game preparation.");
            return;
        }
        setupTouchControls();
        startGameDirectoriesAsync();

        AppLog.i("Activity", "OpenXRayActivity onCreate finished successfully");
    }

    private void clearRenderEnvironment() {
        for (String key : new String[]{"SDL_VIDEO_EGL_DRIVER", "SDL_VIDEO_GL_DRIVER", "ANGLE_DEFAULT_PLATFORM"}) {
            try {
                android.system.Os.unsetenv(key);
            } catch (Exception e) {
                AppLog.e("RenderBackend", "Could not clear " + key, e);
                throw new IllegalStateException("Cannot reset renderer environment", e);
            }
        }
    }

    private void configureRenderBackend(String requested) {
        clearRenderEnvironment();
        String path = getApplicationInfo().nativeLibraryDir;
        File dir = path == null ? null : new File(path);
        boolean hasVulkan = getPackageManager().hasSystemFeature(
                PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        boolean angleReady = RenderPolicy.hasAnglePair(dir);
        mEffectiveRenderBackend = RenderPolicy.resolve(requested, angleReady, hasVulkan);
        android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
        android.content.pm.ConfigurationInfo info = am == null ? null : am.getDeviceConfigurationInfo();
        AppLog.i("RenderBackend", "Requested=" + requested + ", selected=" + mEffectiveRenderBackend
                + ", packagedANGLE=" + angleReady + ", VulkanFeature=" + hasVulkan
                + ", advertisedGLES=" + (info == null ? "unknown" : info.getGlEsVersion()));
        if (RenderPolicy.isAngle(mEffectiveRenderBackend)) {
            try {
                android.system.Os.setenv("SDL_VIDEO_EGL_DRIVER", new File(dir, "libEGL_angle.so").getAbsolutePath(), true);
                android.system.Os.setenv("SDL_VIDEO_GL_DRIVER", new File(dir, "libGLESv2_angle.so").getAbsolutePath(), true);
                android.system.Os.setenv("ANGLE_DEFAULT_PLATFORM",
                        RenderPolicy.ANGLE_VULKAN.equals(mEffectiveRenderBackend) ? "vulkan" : "gl", true);
            } catch (Exception e) {
                AppLog.e("RenderBackend", "ANGLE environment setup failed", e);
                clearRenderEnvironment();
                mEffectiveRenderBackend = RenderPolicy.NATIVE;
            }
        }
        if (RenderPolicy.isAngle(requested) && !RenderPolicy.isAngle(mEffectiveRenderBackend)) {
            Toast.makeText(this, "Requested ANGLE mode unavailable. Using native OpenGL ES.", Toast.LENGTH_LONG).show();
        }
        AppLog.i("RenderBackend", "Effective requested backend: " + mEffectiveRenderBackend
                + " (actual GPU renderer is reported by the native GL context)");
    }

    private void refreshTouchState() {
        if (mTouchOverlay != null) {
            mTouchOverlay.setInputEnabled(mLifecycle.canInput() && mSDLThread != null
                    && !mBrokenLibraries && !isFinishing() && !isDestroyed());
        }
    }

    @Override protected void onNativeStateChanged(boolean resumed) {
        mLifecycle.nativeResumed = resumed;
        refreshTouchState();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        mLifecycle.focused = hasFocus;
        if (!hasFocus) refreshTouchState();
        super.onWindowFocusChanged(hasFocus);
        refreshTouchState();
        if (hasFocus) hideSystemUI();
    }

    @Override
    protected void onResume() {
        AppLog.i("Activity", "OpenXRayActivity onResume");
        mLifecycle.resumed = true;
        mLifecycle.focused = hasWindowFocus();
        super.onResume();
        startPerformanceSampling();
        refreshTouchState();
        hideSystemUI();
    }

    public void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.view.Window window = getWindow();
            if (window != null) {
                window.setDecorFitsSystemWindows(false);
                android.view.WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    controller.hide(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                    controller.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
            );
        }
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN);
        setWindowStyle(true);
    }

    @Override
    protected void onPause() {
        AppLog.i("Activity", "OpenXRayActivity onPause");
        mLifecycle.resumed = false;
        stopPerformanceSampling();
        refreshTouchState();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        AppLog.i("Activity", "OpenXRayActivity onDestroy");
        mPreparationCancelled = true;
        mLifecycle.destroyed = true;
        stopPerformanceSampling();
        refreshTouchState();
        super.onDestroy();
        // A clean teardown: drop the crash marker so the next launcher start
        // does not offer to report a non-crash.
        CrashReporter.markGameStoppedCleanly(this);
        AppLog.close();
    }

    private boolean performanceLogEnabled() {
        return getIntent() != null && getIntent().getBooleanExtra("extra_performance_log", false);
    }

    private void startPerformanceSampling() {
        stopPerformanceSampling();
        if (!performanceLogEnabled() || mBrokenLibraries) return;
        mPerformanceSampling = true;
        mPerformanceHandler.post(mPerformanceTick);
    }

    private void stopPerformanceSampling() {
        mPerformanceSampling = false;
        mPerformanceHandler.removeCallbacks(mPerformanceTick);
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (performanceLogEnabled() || level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
                || level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
                || level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)
            logPerformance("trim=" + level);
    }

    @Override public void onLowMemory() {
        super.onLowMemory();
        logPerformance("low-memory");
    }

    private void logPerformance(String reason) {
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo info = new android.app.ActivityManager.MemoryInfo();
            if (am != null) am.getMemoryInfo(info);
            Runtime runtime = Runtime.getRuntime();
            long javaUsed = runtime.totalMemory() - runtime.freeMemory();
            long nativeAllocated = android.os.Debug.getNativeHeapAllocatedSize();
            long processPssKiB = android.os.Debug.getPss();
            int thermal = -1;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null) thermal = pm.getCurrentThermalStatus();
            }
            AppLog.i("Performance", reason + " javaHeapMiB=" + PerformancePolicy.toMiB(javaUsed)
                    + " nativeHeapAllocatedMiB=" + PerformancePolicy.toMiB(nativeAllocated)
                    + " processPssMiB=" + PerformancePolicy.toMiB(processPssKiB * 1024L)
                    + " systemAvailableMiB=" + PerformancePolicy.toMiB(info.availMem)
                    + " systemLowMemory=" + info.lowMemory + " thermalStatus=" + thermal);
        } catch (RuntimeException e) {
            AppLog.w("Performance", "Diagnostic sample unavailable: " + e.getMessage());
        }
    }

    private boolean hasStorageAccess() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? Environment.isExternalStorageManager()
                : ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
    }

    private void checkPreparationActive() throws java.io.IOException {
        if (mPreparationCancelled) {
            throw new java.io.InterruptedIOException("Game preparation cancelled");
        }
    }

    @Override
    protected boolean isNativeStartReady() {
        synchronized (mInitLock) {
            return mGameDataReady && !mPreparationCancelled;
        }
    }

    // Runs the first-run setup (asset extraction etc.) off the main thread so
    // the UI stays responsive. On OEM ROMs with aggressive watchdog/ANR
    // monitoring (e.g. MIUI) blocking the main thread for several seconds in
    // onCreate() was reported as a hang and the app got killed.
    private void startGameDirectoriesAsync() {
        synchronized (mInitLock) {
            if (mInitStarted) {
                return;
            }
            mInitStarted = true;
        }
        showLoadingOverlay();
        AppLog.i("Activity", "Preparing game data on background thread...");
        new Thread(() -> {
            try {
                synchronized (GAME_DATA_IO_LOCK) {
                    checkPreparationActive();
                    if (!hasStorageAccess()) throw new java.io.IOException("Storage access not granted");
                    createGameDirectories();
                    checkPreparationActive();
                }
                runOnUiThread(this::completeGameInit);
            } catch (Exception e) {
                if (mPreparationCancelled) return;
                AppLog.e("Activity", "Game preparation failed: " + e.getMessage(), e);
                AppLog.flush();
                runOnUiThread(() -> showPreparationError(e));
            }
        }, "GameDataInitThread").start();
    }

    private void completeGameInit() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (mPreparationCancelled) return;
        synchronized (mInitLock) {
            mGameDataReady = true;
        }
        mLifecycle.prepared = true;
        hideLoadingOverlay();
        AppLog.i("Activity", "Game data ready; SDL will start when surface and focus are ready.");
        SDLActivity.handleNativeState();
        refreshTouchState();
    }

    private void showPreparationError(Exception error) {
        if (isFinishing() || isDestroyed() || mPreparationCancelled) return;
        mLifecycle.failed = true;
        refreshTouchState();
        hideLoadingOverlay();
        new android.app.AlertDialog.Builder(this)
                .setTitle("Game data preparation failed")
                .setMessage("Engine was not started. Return to the launcher, check storage and game files.\n\n" + error.getMessage())
                .setCancelable(false)
                .setPositiveButton("Return to launcher", (dialog, which) -> finish())
                .show();
    }

    private void showLoadingOverlay() {
        if (mLoadingOverlay != null || mLayout == null) {
            return;
        }
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xFF000000);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);

        ProgressBar spinner = new ProgressBar(this);
        LinearLayout.LayoutParams spinnerLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT);
        content.addView(spinner, spinnerLp);

        TextView text = new TextView(this);
        text.setText("Preparing game data...");
        text.setTextColor(0xFFFFFFFF);
        text.setTextSize(16);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT);
        textLp.topMargin = (int) (16 * getResources().getDisplayMetrics().density);
        content.addView(text, textLp);

        overlay.addView(content, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT));
        mLayout.addView(overlay, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.bringToFront();
        mLoadingOverlay = overlay;
    }

    private void hideLoadingOverlay() {
        if (mLoadingOverlay != null) {
            ViewGroup parent = (ViewGroup) mLoadingOverlay.getParent();
            if (parent != null) {
                parent.removeView(mLoadingOverlay);
            }
            mLoadingOverlay = null;
        }
    }

    private void createGameDirectories() throws java.io.IOException {
        try {
            Intent intent = getIntent();
            String path = (intent != null && intent.hasExtra("extra_game_path")) 
                ? intent.getStringExtra("extra_game_path") 
                : null;
            File dir = (path != null && !path.trim().isEmpty())
                ? new File(path.trim())
                : new File(Environment.getExternalStorageDirectory(), "OpenXRay");

            AppLog.i("FileSystem", "Target game directory: " + dir.getAbsolutePath());
            RuntimePreflight.validateGameDirectory(dir, AppLog.collectDatabaseArchives(dir));
            // Game mode selected in launcher: soc / cs / cop.
            String gameMode = "soc";
            try {
                Intent modeIntent = getIntent();
                if (modeIntent != null && modeIntent.hasExtra("extra_game_mode")) {
                    String m = modeIntent.getStringExtra("extra_game_mode");
                    if ("cs".equals(m) || "cop".equals(m) || "soc".equals(m)) {
                        gameMode = m;
                    }
                }
            } catch (Exception ignored) {}
            AppLog.i("FileSystem", "Game mode for res overlay: " + gameMode);
            if ("cop".equals(gameMode)) {
                GameDataLayout.Report report = GameDataLayout.inspectCop(dir);
                AppLog.i("FileSystem", report.summary());
                GameDataLayout.ensureCopStorage(dir);
            } else if ("cs".equals(gameMode)) {
                AppLog.i("FileSystem", GameDataLayout.inspectClearSky(dir).summary());
                GameDataLayout.ensureClearSkyStorage(dir);
            } else {
                AppLog.i("FileSystem", GameDataLayout.inspectSoc(dir).summary());
                GameDataLayout.ensureSocStorage(dir);
            }

            // res/ is split per game: res/soc/* for Shadow of Chernobyl,
            // res/cop/* for Call of Pripyat, res/cs/* for Clear Sky.
            // Clear Sky used to share res/cop; it has its own folder now, so a
            // fix made for one build stops leaking into the other.
            String resBase = "cop";
            if ("soc".equals(gameMode)) {
                resBase = "soc";
            } else if ("cs".equals(gameMode)) {
                resBase = "cs";
            }
            AppLog.i("FileSystem", "Res source folder: " + resBase);

            String[] gamedataAssets = null;
            try {
                gamedataAssets = getAssets().list(resBase + "/gamedata");
            } catch (Exception e) {
                AppLog.w("FileSystem", "Res folder missing in APK: " + resBase);
            }
            if (gamedataAssets != null && gamedataAssets.length > 0) {
                AppLog.i("FileSystem", "Extracting assets to: " + new File(dir, "gamedata").getAbsolutePath());
                extractAssetFolder(resBase + "/gamedata", new File(dir, "gamedata"));
                // Engine fallback reads game_mode from openxray.ltx — keep it
                // in sync with the selected mode (flags -soc/-cs/-cop win anyway).
                // SoC keeps configs in gamedata/config, CS/CoP in gamedata/configs.
                patchGameMode(dir, gameMode);
            } else {
                throw new java.io.IOException("Missing bundled game overlay: " + resBase);
            }
            File targetFsgame = new File(dir, "fsgame.ltx");
            installFsgameConfig(resBase, targetFsgame);
            AppLog.i("FileSystem", "Asset check finished.");
            verifyOverlayScripts(dir, gameMode, resBase);
            RuntimePreflight.requireReadableFile(targetFsgame);
            if ("cop".equals(gameMode)) {
                byte[] installed = readFile(targetFsgame);
                if (installed == null) throw new java.io.IOException("Cannot read CoP filesystem config");
                GameDataLayout.validateCopFilesystem(new String(installed, java.nio.charset.StandardCharsets.UTF_8));
                AppLog.i("FileSystem", "CoP filesystem aliases verified; save directory ready");
            } else if ("cs".equals(gameMode)) {
                byte[] installed = readFile(targetFsgame);
                if (installed == null) throw new java.io.IOException("Cannot read Clear Sky filesystem config");
                GameDataLayout.validateClearSkyFilesystem(new String(installed, java.nio.charset.StandardCharsets.UTF_8));
                AppLog.i("FileSystem", "Clear Sky filesystem aliases verified; save directory ready");
            } else {
                byte[] installed = readFile(targetFsgame);
                if (installed == null) throw new java.io.IOException("Cannot read SoC filesystem config");
                GameDataLayout.validateSocFilesystem(new String(installed, java.nio.charset.StandardCharsets.UTF_8));
                AppLog.i("FileSystem", "SoC filesystem aliases verified; save directory ready");
            }
            prepareModIndex(dir, gameMode, intent == null ? "" : intent.getStringExtra("extra_mod_name"));
        } catch (Exception e) {
            throw new java.io.IOException("Could not prepare game data: " + e.getMessage(), e);
        }
    }

    private void prepareModIndex(File dir, String mode, String name) throws Exception {
        android.system.Os.unsetenv("XRAY_MOBILE_MOD_ROOT");
        android.system.Os.unsetenv("XRAY_MOBILE_MOD_INDEX");
        ModLayout.Selection selection = ModLayout.scan(dir, mode, name, this::checkPreparationActive);
        if (selection == null) {
            AppLog.i("Mods", "Managed mod disabled; base gamedata unchanged");
            return;
        }
        File index = new File(getCacheDir(), "mobile-mod-" + mode + ".index");
        byte[] manifest = (String.join("\n", selection.paths) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try (java.io.InputStream in = new java.io.ByteArrayInputStream(manifest)) { copyAtomically(in, index); }
        checkPreparationActive();
        android.system.Os.setenv("XRAY_MOBILE_MOD_ROOT", selection.root.getAbsolutePath(), true);
        android.system.Os.setenv("XRAY_MOBILE_MOD_INDEX", index.getAbsolutePath(), true);
        AppLog.i("Mods", "Selected " + name + ": " + selection.paths.size() + " files; " + selection.looseConflicts + " overlaps with base loose files. No files copied to gamedata.");
    }

    // The engine mounts game archives (.db) only for the directories listed in
    // fsgame.ltx. A stale or retail fsgame.ltx has no $arch_dir* entries, so the
    // engine ends up with "0 archives" and exits with "Cannot find file
    // system.ltx" while every log still looks healthy. Always install the
    // bundled config, keeping one backup of a previously used file.
    private void installFsgameConfig(String resBase, File targetFsgame) throws java.io.IOException {
        try {
            byte[] bundled;
            try (java.io.InputStream in = getAssets().open(resBase + "/fsgame.ltx")) {
                bundled = readAll(in);
            }
            if (bundled == null || bundled.length == 0) {
                throw new java.io.IOException("Missing bundled fsgame.ltx for " + resBase);
            }

            if (targetFsgame.exists()) {
                byte[] current = readFile(targetFsgame);
                if (current == null) throw new java.io.IOException("Cannot read existing " + targetFsgame);
                if (Arrays.equals(bundled, current)) {
                    AppLog.i("FileSystem", "fsgame.ltx is up to date (" + bundled.length + " bytes).");
                    return;
                }
                File backup = new File(targetFsgame.getParentFile(), "fsgame.ltx.user.bak");
                if (!backup.exists()) {
                    try (java.io.InputStream in = new java.io.ByteArrayInputStream(current)) {
                        copyAtomically(in, backup);
                    }
                    AppLog.i("FileSystem", "Previous fsgame.ltx (" + (current == null ? 0 : current.length)
                            + " bytes) backed up as fsgame.ltx.user.bak");
                }
            }

            try (java.io.InputStream in = new java.io.ByteArrayInputStream(bundled)) {
                copyAtomically(in, targetFsgame);
            }
            String text = new String(bundled, java.nio.charset.StandardCharsets.UTF_8);
            if (!text.contains("$arch_dir$")) {
                AppLog.w("FileSystem", "Bundled fsgame.ltx has no $arch_dir$ entry, game archives may not load.");
            }
            AppLog.i("FileSystem", "Installed bundled fsgame.ltx (" + bundled.length + " bytes).");
        } catch (Exception e) {
            throw new java.io.IOException("Could not install fsgame.ltx: " + e.getMessage(), e);
        }
    }

    private static byte[] readAll(java.io.InputStream in) throws java.io.IOException {
        if (in == null) {
            return null;
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static byte[] readFile(File file) {
        if (!file.exists()) {
            return null;
        }
        try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
            return readAll(in);
        } catch (Exception e) {
            return null;
        }
    }

    private void extractAssetFolder(String assetPath, File targetDir) throws java.io.IOException {
        checkPreparationActive();
        try {
            String[] files = getAssets().list(assetPath);
            if (files == null || files.length == 0) {
                File parent = targetDir.getParentFile();
                if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) {
                    throw new java.io.IOException("Cannot create asset directory for " + targetDir);
                }
                boolean shouldExtract = !targetDir.exists() || targetDir.length() == 0 
                        || targetDir.getName().endsWith(".script")
                        || targetDir.getName().endsWith(".vs")
                        || targetDir.getName().endsWith(".ps")
                        || targetDir.getName().endsWith(".s")
                        || targetDir.getName().endsWith(".h");
                if (shouldExtract) {
                    // Preserve existing overlay policy: changed bundled scripts/shaders
                    // still replace old copies. Avoid fsync and writes for identical files.
                    boolean same = false;
                    if (targetDir.isFile() && targetDir.length() > 0
                            && !new File(targetDir.getPath() + ".bak").exists()
                            && !new File(targetDir.getPath() + ".new").exists()) {
                        try (java.io.InputStream asset = getAssets().open(assetPath);
                             java.io.InputStream installed = new java.io.FileInputStream(targetDir)) {
                            same = PerformancePolicy.sameContent(asset, installed, this::checkPreparationActive);
                        }
                    }
                    if (!same) {
                        try (java.io.InputStream in = getAssets().open(assetPath)) {
                            copyAtomically(in, targetDir);
                        }
                    }
                }
            } else {
                if (!targetDir.isDirectory() && !targetDir.mkdirs()) {
                    throw new java.io.IOException("Cannot create overlay directory " + targetDir);
                }
                for (String file : files) {
                    extractAssetFolder(assetPath + "/" + file, new File(targetDir, file));
                }
            }
        } catch (Exception e) {
            throw new java.io.IOException("Overlay extraction failed at " + assetPath + ": " + e.getMessage(), e);
        }
    }

    private void copyAtomically(java.io.InputStream in, File destination) throws java.io.IOException {
        android.util.AtomicFile atomic = new android.util.AtomicFile(destination);
        java.io.FileOutputStream out = atomic.startWrite();
        try {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                checkPreparationActive();
                out.write(buffer, 0, read);
            }
            out.getFD().sync();
            checkPreparationActive();
            atomic.finishWrite(out);
        } catch (java.io.IOException | RuntimeException e) {
            atomic.failWrite(out);
            throw e;
        }
    }


    // Overlay scripts that must NOT exist in the game directory.
    //
    // Dropping one from res/<mode>/gamedata/scripts/ is not enough on its own:
    // earlier launches already extracted it and it is still on disk, and a loose
    // file shadows the same-named entry inside the .db archives. Without this the
    // retired copy keeps being loaded forever, because extractAssetFolder only
    // ever writes and never deletes.
    //
    // The list is deliberately not hardcoded. res/<mode>/backup/gamedata/scripts/
    // holds both the archive of every retired file and the manifest of what to
    // remove, so putting a file in there is the single action that retires it.
    // That path sits outside gamedata/, which means it ships inside the APK but
    // is never extracted to the device.
    //
    // Clear Sky currently retires 23 files and keeps exactly one overlay
    // (gamedata/scripts/_g.script, the game's own file plus the device()
    // compatibility shim). Everything the game ships is better than a copy we
    // maintain: xrs_dyn_music.script in particular was a foreign generation of
    // the module (music_start/fade_theme vs the game's start_theme/on_actor_update)
    // and broke callbacks for everything that registered through it.
    private void removeRetiredOverlayScripts(File gameDir, String gameMode) {
        String[] retired = listAssets(gameMode + "/backup/gamedata/scripts");
        if (retired == null || retired.length == 0) {
            return;
        }
        File scriptsDir = new File(new File(gameDir, "gamedata"), "scripts");
        if (!scriptsDir.isDirectory()) {
            return;
        }
        for (String name : retired) {
            if (!name.endsWith(".script")) {
                continue;
            }
            File f = new File(scriptsDir, name);
            if (!f.isFile()) {
                continue;
            }
            // Rename rather than unlink, so a failed boot can still be
            // inspected and the file put back by hand.
            File stale = new File(scriptsDir, name + ".overlay_stale");
            if (stale.exists() && !stale.delete()) {
                AppLog.w("FileSystem", "Stale copy blocks retiring " + name + ", leaving it in place.");
                continue;
            }
            if (f.renameTo(stale)) {
                AppLog.i("FileSystem", "Retired overlay script (renamed): " + name);
            } else if (f.delete()) {
                AppLog.i("FileSystem", "Retired overlay script (deleted): " + name);
            } else {
                AppLog.w("FileSystem", "Could not retire overlay script: " + name);
            }
        }
    }

    private String[] listAssets(String assetPath) {
        try {
            return getAssets().list(assetPath);
        } catch (Exception e) {
            AppLog.w("FileSystem", "Could not list assets under " + assetPath);
            return null;
        }
    }

    // Sanity-check that the OpenXRay-specific overlay scripts/configs of the
    // selected game mode are actually on disk before starting the engine.
    // A missing script folder (e.g. a stale manual sync) makes the engine
    // fall back into a broken state — doors with Lua on_use silently fail,
    // touch UI callbacks disappear, etc. So detect it and re-extract.
    private void verifyOverlayScripts(File gameDir, String gameMode, String resBase) throws java.io.IOException {
        removeRetiredOverlayScripts(gameDir, gameMode);
        String[] bundledScripts = getAssets().list(resBase + "/gamedata/scripts");
        if (bundledScripts == null || bundledScripts.length == 0) {
            throw new java.io.IOException("Missing bundled scripts for " + gameMode);
        }
        // Verify exactly the scripts shipped for the selected game. Clear Sky
        // does not ship the CoP script list; requiring it would reject valid installs.
        File scriptsDir = new File(new File(gameDir, "gamedata"), "scripts");
        int count = 0;
        for (String name : bundledScripts) {
            if (name.endsWith(".script")) {
                RuntimePreflight.requireReadableFile(new File(scriptsDir, name));
                count++;
            }
        }
        if (count == 0) throw new java.io.IOException("No bundled scripts for " + gameMode);
        File configDir = new File(new File(gameDir, "gamedata"),
                "soc".equals(gameMode) ? "config" : "configs");
        RuntimePreflight.requireReadableFile(new File(configDir, "openxray.ltx"));
        AppLog.i("FileSystem", "Overlay scripts check OK: " + count + " for " + gameMode);
    }

    // Keeps [compatibility] game_mode in the extracted openxray.ltx matched
    // with the launcher-selected game (soc/cs/cop).
    private void patchGameMode(File gameDir, String gameMode) throws java.io.IOException {
        try {
            // SoC: gamedata/config, Clear Sky / Call of Pripyat: gamedata/configs.
            String configName = "soc".equals(gameMode) ? "config" : "configs";
            File configDir = new File(new File(gameDir, "gamedata"), configName);
            if (!configDir.isDirectory() && !configDir.mkdirs()) {
                throw new java.io.IOException("Cannot create config directory " + configDir);
            }
            File cfg = new File(configDir, "openxray.ltx");
            if ("soc".equals(gameMode)) {
                byte[] original = readFile(cfg);
                if (original == null) throw new java.io.IOException("Missing SoC compatibility config");
                String previous = new String(original, java.nio.charset.StandardCharsets.UTF_8);
                String corrected = SocCompatibility.prepareConfig(previous);
                if (!previous.equals(corrected)) {
                    File backup = new File(configDir, "openxray.ltx.soc.user.bak");
                    if (!backup.exists()) {
                        try (java.io.InputStream in = new java.io.ByteArrayInputStream(original)) { copyAtomically(in, backup); }
                    }
                    try (java.io.InputStream in = new java.io.ByteArrayInputStream(corrected.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { copyAtomically(in, cfg); }
                }
                AppLog.i("FileSystem", "SoC game_mode verified; inherited Lua and slot configuration preserved");
                return;
            }
            if ("cs".equals(gameMode)) {
                byte[] original = readFile(cfg);
                if (original == null) throw new java.io.IOException("Missing Clear Sky compatibility config");
                String previous = new String(original, java.nio.charset.StandardCharsets.UTF_8);
                String corrected = ClearSkyCompatibility.prepareConfig(previous);
                if (!previous.equals(corrected)) {
                    File backup = new File(configDir, "openxray.ltx.cs.user.bak");
                    if (!backup.exists()) {
                        try (java.io.InputStream in = new java.io.ByteArrayInputStream(original)) { copyAtomically(in, backup); }
                    }
                    try (java.io.InputStream in = new java.io.ByteArrayInputStream(corrected.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { copyAtomically(in, cfg); }
                }
                if (!ClearSkyCompatibility.hasRecommendedLuaConfig(corrected)) {
                    AppLog.w("FileSystem", "Clear Sky Lua settings differ from bundled recommendations; user choices preserved");
                }
                AppLog.i("FileSystem", "Clear Sky game_mode and legacy slot ordering configured");
                return;
            }
            java.util.List<String> lines = new java.util.ArrayList<>();
            if (cfg.exists()) {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(cfg))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        lines.add(line);
                    }
                }
            }
            boolean inCompat = false;
            boolean compatFound = false;
            boolean modeSet = false;
            int compatHeaderIndex = -1;
            for (int i = 0; i < lines.size(); i++) {
                String trimmed = lines.get(i).trim();
                if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                    inCompat = "[compatibility]".equalsIgnoreCase(trimmed);
                    if (inCompat) {
                        compatFound = true;
                        compatHeaderIndex = i;
                    }
                } else if (inCompat && trimmed.startsWith("game_mode")) {
                    lines.set(i, "game_mode = " + gameMode);
                    modeSet = true;
                }
            }
            if (!compatFound) {
                lines.add("[compatibility]");
                lines.add("game_mode = " + gameMode);
            } else if (!modeSet && compatHeaderIndex >= 0) {
                lines.add(compatHeaderIndex + 1, "game_mode = " + gameMode);
            }
            byte[] updated = (String.join("\n", lines) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (!Arrays.equals(updated, readFile(cfg))) {
                try (java.io.InputStream in = new java.io.ByteArrayInputStream(updated)) {
                    copyAtomically(in, cfg);
                }
            }
            AppLog.i("FileSystem", "Patched openxray.ltx game_mode=" + gameMode);
        } catch (Exception e) {
            throw new java.io.IOException("patchGameMode failed: " + e.getMessage(), e);
        }
    }

    private void setupTouchControls() {
        if (mLayout == null) {
            AppLog.w("TouchControls", "mLayout is null, cannot setup touch overlay");
            return;
        }

        mTouchOverlay = new TouchOverlayView(this);

        Intent intent = getIntent();
        if (intent != null) {
            float opacity = intent.getFloatExtra("extra_touch_opacity", 0.6f);
            float scale = intent.getFloatExtra("extra_touch_scale", 1.0f);
            float sens = intent.getFloatExtra("extra_look_sensitivity", 1.0f);

            AppLog.i("TouchControls", "Touch controls params: opacity=" + opacity + ", scale=" + scale + ", sens=" + sens);
            // Кнопка детектора артефактов — только CoP и Clear Sky.
            String mode = intent.getStringExtra("extra_game_mode");
            mTouchOverlay.setGameMode(mode);
            boolean detector = "cop".equals(mode) || "cs".equals(mode);
            AppLog.i("TouchControls", "Detector button enabled: " + detector + " (mode=" + mode + ")");
            mTouchOverlay.setDetectorEnabled(detector);
            mTouchOverlay.setNativeMobileExperience(intent.getBooleanExtra("extra_native_mobile_experience", false));
            mTouchOverlay.setOverlayAlpha(opacity);
            mTouchOverlay.setControlsScale(scale);
            mTouchOverlay.setLookSensitivity(sens);
            mTouchOverlay.setMenuMode(intent.getBooleanExtra("extra_initial_menu_mode", false));
        }

        android.widget.RelativeLayout.LayoutParams params = new android.widget.RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        );
        if (mNativeTouchContext != null) mTouchOverlay.setNativeContext(mNativeTouchContext);
        mLayout.addView(mTouchOverlay, params);
        AppLog.i("TouchControls", "Touch overlay added to layout.");
    }

}

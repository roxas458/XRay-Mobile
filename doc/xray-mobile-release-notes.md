# XRay-Mobile 1.0.1 RC6.7 — Advanced NPC AI & A-Life Compatibility

Unofficial native Android development fork of Eternal-Entropia/openxray-android, based on OpenXRay; credit to the upstream developers. Not affiliated with GSC Game World.

RC2 device logs report duplicate MAIN_MNU during script-engine restart when starting a new SoC game. RC3 defers the compatibility fallback until after configured Lua registrators and before exporting class IDs. Duplicate-class assertions remain enabled. The fix is not yet validated on a device. RC4 retains this fix and reduces repeated texture lookups, archive-reader lifetime and per-texture logging. It also clears deleted GL handles and guards malformed texture sequences. Texture quality settings are unchanged. Compare deferred-upload timing and first-frame logs on the same device; no measured speedup yet. Android APK builds are manual-only on the development branch. APK publication occurs only after successful CI. ARM64, Android 7+, GLES 3+. Debug-signed test release; signature may differ from earlier CI builds. Back up saves before installing; do not uninstall without verified backups. Original game archives not included. Other RC1 features remain experimental; no claim of stable campaign support.

RC5 validates level stream and header, adds world-loading phase timings, avoids caching failed A-Life config reads, guards missing save writers and preserves last-save metadata on checked failures. Android prefetch reuses pooled geometry. Save recovery after interrupted writes is not implemented. No native build or physical-device validation has been performed for RC3–RC5.

RC5.1 introduces the four-page Zone-style Android launcher with original vector artwork and retains the existing game data, launch, control, mod and diagnostics functions. No device visual test or build has been performed. The game menu handles saved-game selection.

RC5.2: configurable per-game game/menu HUD, hidden-button recovery, balanced/full/left-handed presets, floating joystick, camera inversion and haptics. Existing engine action bindings remain unchanged. No device input test yet.

RC5.3 hardens texture uploads, early world load, save file metadata and preview, and HUD layout handling. Unsupported texture targets are reported, not newly implemented. Full save recovery, native compilation, JNI behavior and gameplay validation remain unverified.

RC5.4 reviews RC5.3 compiler diagnostics and corrects selected initialization, null checks, sentinel comparisons, renderer context, AI iteration, empty network backend, and Lua stack trace issues. Adds 17 source checks. It is not a warning-free build; compilation and device tests are pending.

RC5.5 targets actual tester logs from RC5.3 (Moto G200 5G). Optimized engine diagnostic build, fractional FPS pacing, opt-in detailed tracing, bounded repeated diagnostics, path validity guards, native compressed-format checks, Lua probe/hook cleanup and reduced touch HUD redraws. Existing missing legacy assets, map overlaps and NPC path failures still require targeted diagnosis. FPS improvement and native compilation have not been verified.

RC5.6: legacy atlas compatibility, safer navigation candidate handling, log batching and native log discovery. Based on RC5.3 tester logs, not a fresh device run. The old 54 same-vertex navigation failures, missing original resources, and measured FPS improvement still require retesting. No automatic build or publication.

RC6 fixes confirmed binocular state and UI lifetime issues, adds missing touch actions and guards optional HUD sounds. Existing bindings take precedence when a key is occupied. RC5.4–RC6 require native build and device validation; functional completeness is a release goal, not a confirmed status.

RC6.1 hardens Lua namespace/callback lookup, dialog lifetime, task transitions and item-use UI. Missing or broken original script content is not reconstructed or treated as successful. Full campaign compatibility remains unverified; RC5.4–RC6.1 need native build and device validation.

RC6.2 shares widescreen/normal animation lookup between playback and existence checks, recognizes cyclic animations, validates duration and sound handles, skips missing optional prefetch models and rejects malformed UI atlas rectangles. Missing required original resources remain diagnostic failures rather than fabricated assets. Full compilation and Android testing are pending.

RC6.3 prevents redundant texture sequence uploads, stops failed allocations early, bounds inactive model clones, resets texture state and adds memory telemetry. Asynchronous streaming, a total memory budget and runtime leak measurements remain future work; no device result is claimed.

RC6.4 initializes the original SoC no-outfit silhouette, guards missing outfit icons, synchronizes mobile menu mode with native dialogs, and avoids duplicate top-dialog updates. Original armor visibility is unchanged. Android build and device validation are pending; no measured FPS gain is claimed.

RC6.5 corrects normalized D3D border colors for GL/GLES sampler objects, maps D3D MAXMIPLEVEL to sampler minimum LOD instead of the invalid sampler MAX_LEVEL parameter, preserves LOD limits when global mip bias changes, and clamps anisotropy to the reported GPU limit. Older GLES edge-clamp fallback remains. No forced graphics-quality changes. Lighting, shadows, particles, weather, transparency and texture fidelity need comparative device testing; this does not establish parity or FPS gains. Manual APK build and disabled publication remain unchanged.

RC6.6 wraps game time across multiple days, uses actual game time for dynamic sun calculations, handles cyclic weather-effect lead-ins and degenerate keyframes before division, guards incomplete weather-effect descriptors, prevents invalid thunderbolt scheduling and stops expired flashes before sampling animation, clears stale rain items/splashes in dry weather and skips splash generation for missed or invalidated drops. Original weather assets, colors, rain density and quality settings are unchanged. No claim of lighting, fog, water or atmospheric visual parity; native compilation and comparative device tests pending.

RC6.7 validates cached offline routes against the current graph vertex, clears failed/obsolete paths and partial travel state, resets elapsed-time tracking on online/offline transitions or clock rollback, guards zero movement speed and time factor, initializes path speed, and avoids normalizing coincident positions. Patrol navigation stops or reverses without selecting an empty branch; empty/invalid patrol targets are not passed to detail navigation, and first/last point selection uses actual vertex IDs. Existing original AI tasks, spawn rules, update budgets, navigation restrictions and Lua bindings remain unchanged. No native build, device testing, NPC performance measurement or campaign AI parity claim.

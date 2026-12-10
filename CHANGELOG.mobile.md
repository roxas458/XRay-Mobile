# XRay-Mobile changelog

## 1.0.1-rc.9.8.1 — Runtime Crash Fix

- Fix a likely SoC startup crash identified from repeated device backtraces in CUIWndCallback::NewCallback during CMainMenu construction. Keep error-dialog slots aligned with their enum IDs even when optional XML templates are absent; skip unavailable dialogs safely and log missing templates. Preserve valid dialogs and callbacks. Add source regression coverage. VersionCode 62. Device confirmation and full Android build pending; UI atlas warnings are not addressed by this patch.

## 1.0.1-rc.9.8 — Final Performance Validation candidate

- Report measured gameplay frame cadence (FPS, interval count and elapsed milliseconds) separately from CPU/render/wait work. Reset partial sampling windows during excluded gameplay states or long gaps; retain existing capped frame-time histograms. Extend host frame-metrics and source checks. No change to graphics quality, simulation budgets or FPS caps. Full engine build and physical-device benchmarks remain pending.

## RC9.7 — Comprehensive Bug Fixes (targeted pass)

- Reset virtual controls when a tracked touch pointer is missing from a MOVE event, and cancel a two-finger gesture when native wheel dispatch fails. Add regression source checks. This is a targeted input audit, not an exhaustive engine audit; full JNI, Android lifecycle and compilation validation remain pending. RC9.7 was not independently packaged.

## 1.0.1-rc.9.6 — Loading & Savegame Stability

- RC9.6 adds Android same-directory temporary saves with checked writes, flush, fsync and atomic replacement before updating VFS metadata. Old saves are not truncated on a failed write or rename; existing headers, compression and extensions remain unchanged. Rejects oversized serialized saves before compression and validates outer chunk lengths, required chunks, spawn name/GUID framing and object packet sizes/IDs before world unload (preview checks the first object only). Removes unnecessary per-object stack allocation during load. Structural validation is not full semantic validation; original startup fallback behavior and spawn/GUID compatibility rules remain. Directory power-loss durability, full engine/Android compilation and real save regressions remain pending.

## 1.0.1-rc.9.5 — Physics & Collision Stability

- RC9.5 calculates bounded fixed-step plans before converting the step count to an integer, protects remainder and prediction calculations against invalid input and overflow, preserves the configured catch-up limit, and rejects invalid gravity. Motion rays and broad-phase boxes reject nonfinite geometry, contact effectors validate mass/velocity/force and clear temporary body pointers on all exits, and the existing island repair handles zero or overflowing quaternion norms. No intentional changes to default step, solver iterations, collision filters for valid geometry, or gameplay physics. Full native/Android build, ragdoll and collision regression tests and measured performance remain pending.

## 1.0.1-rc.9.4 — A-Life & Lua Optimization

- RC9.4 removes repeated A-Life registry searches, clears non-owning registry nodes directly while resetting the cursor, and promotes cached configuration readers by list splice without allocation or eviction. Online/offline debug diagnostics reuse resolved parent objects and avoid dereferencing a non-creature or missing parent. Lua startup requests move their owned names instead of duplicating them at dequeue or vector growth, retain LIFO ordering, and validate script time-budget conversion with elapsed-time accounting rather than an overflowing absolute deadline. Null script requests are rejected. No changes to A-Life update limits, switch distances, NPC logic, Lua GC settings or save format. Full native/Android build, gameplay compatibility and measured performance remain pending.

## 1.0.1-rc.9.3 — Memory & Resource Management

- RC9.3 corrects Theora alpha writes to use zero-based row/stride indexing, validates paired alpha streams and decoder dimensions, makes invalid/truncated video headers and missing streams return failure rather than terminate the process, and avoids zero keyframe divisors and EOF decoding loops. GLES video scratch above 4 MiB is released at video unload; sequence texture handles and necessary-texture pointer storage are released at explicit teardown. Texture memory totals saturate rather than wrap. No active texture eviction, quality/mip reduction or arbitrary A-Life reader invalidation. Full engine/Android build, actual memory and video regression measurements pending.

## 1.0.1-rc.9.2 — GPU & Rendering Optimization

- RC9.2 caches compressed texture capabilities, anisotropy limits and shader binary driver identity per initialized GLES context; invalidates on destruction, keeps fallback queries for other contexts, reuses immutable format translators and skips compression classification for uncompressed inputs. Shader cache file format, source/driver keys, DXT/ETC fallback and requested filtering stay unchanged. Buffer memory diagnostics use a restored copy-read binding instead of mutating the active VAO index binding, and staging maps reject overflow/out-of-range regions. Present rejects invalid framebuffer/surface state. No forced resolution, mip, shader or effect changes. Draw-call reduction and hardware-specific performance have not been measured. Full native/Android build and device validation pending.

## 1.0.1-rc.9.1 — CPU & Multithreading Optimization

- RC9.1 replaces unsafe task-ring publication with a fixed-capacity synchronized FIFO, corrects single-worker and zero-reported-core handling, protects the worker registry and atomic statistics, bounds work stealing to one pass, and uses generation-based worker wakeups. Android task waits help execute work and back off briefly when idle. Task completion uses acquire observation and captures parent before publishing completion. POSIX timed events normalize long timeouts. Core count and game simulation budgets are not reduced. The mutex queue trades some contention for correctness; full engine integration, shutdown stress and measured CPU/FPS impact remain pending.

## 1.0.1-rc.9 — Engine Stability & Performance Overhaul

- RC9 begins engine stability work: nonblocking watchdog checkpoints, bounded work/cadence percentiles, invalid Android surface size guard, direct-touch generation invalidation on input focus changes, adjacent hover coalescing, drag start/drop guards, and redundant drag destination callback removal. Fast drops with stale destinations are cancelled rather than applied to the wrong list. No intentional change to graphics quality, FPS caps, A-Life budgets, physics, save format or Lua. Full Android/native compilation, actual FPS/RAM comparisons and device validation pending.

## 1.0.1-rc.8.5 — Native Mobile Interface Polish

- RC8.5 hides only the cursor artwork after direct touch, preserving logical cursor visibility, hints and native hit testing. Hardware/relative mouse movement and ordinary mouse clicks/wheel restore it. Native Mobile Experience adds one-finger vertical list scrolling in the main menu, generic dialogs and inventory, using a density-aware threshold, stable starting anchor and bounded wheel steps. PDA retains two-finger pinch and inventory drag retains the 400 ms hold. Direct taps and holds use system haptic feedback when the existing haptics preference is enabled; a subtle touch ring follows the finger and fades for 180 ms on release. Cancelling and changing layouts clears feedback and scroll state, and failed direct event submissions attempt cancellation. Standard mode, saved layouts and graphics remain unchanged. Actual list behavior depends on native widgets supporting wheel input. Full Android/native compilation and physical-device validation pending.

## 1.0.1-rc.8.4 — Native Mobile Direct Touch Interface

- RC8.4 adds an opt-in normalized absolute touch bridge for the native main menu, inventory, PDA and other cursor-based dialogs. JNI submits tagged SDL events, dispatched in order on the engine input thread only to the matching active UI receiver. Taps select at the finger location, inventory/PDA long holds initiate primary input and subsequent movement follows the finger, and two-finger wheel gestures target their midpoint. Direct input does not warp the OS mouse or route into gameplay. Context changes and cancellation reset the direct gesture; cancellation attempts to discard active inventory drag rather than drop it. Standard mode, virtual controls, RC8.3 layout and manual gameplay HUD fallback remain. Engine cursor may still be drawn. Native compile, physical-device behavior and precise gesture/drag cancellation validation pending.

## 1.0.1-rc.8.3 — Native Mobile Responsive Interface

- RC8.3 keeps the Android SDL surface out of display cutouts in Native Mobile Experience, moves the stock minimap roots together within logical screen margins, and fits the original HUD status group and icon scroll window where their existing geometry permits. Runtime-only touch placement avoids conservative stock minimap/status regions where space permits, preserves saved layouts, centers the mode switch, and reduces inventory/PDA overlay button radii. Selected inventory/PDA close controls enlarge when parent geometry permits. This is a conservative layout pass, not a global inventory/PDA scale transform, and does not guarantee no overlap on custom layouts. Standard mode, original graphics, XML and RC8.1 gestures are preserved. Physical device and full native compilation pending.

## 1.0.1-rc.8.2 — Native Mobile HUD & Typography

- RC8.2 passes the existing opt-in Native Mobile Experience preference into the Android native process before SDL initialization, explicitly clearing it for standard launches. Original HUD interaction prompts use a bounded larger same-family font when available, wrap text, reserve a taller text region and move above the lower screen reserve for unaligned windows. Dialogue questions and answer bodies use bounded same-family font promotion and wrapping; question controls and rows have a minimum 34 logical UI units, and answer spacing is increased. Original assets, XML, unknown mod fonts, rendering quality, standard mode and RC8.1 gestures are preserved. No global font replacement, full HUD reflow, device-density guarantee or physical-device validation.

## 1.0.1-rc.8.1 — Native Mobile Inventory & PDA

- RC8.1 differentiates the inventory and PDA from generic dialogs via native JNI context IDs. Native Mobile Experience only: hold the free touch area for 400 ms to hold the primary mouse button at the current cursor, then move to drag; two free fingers scroll inventory lists vertically or map pinch sends wheel steps to the control under the cursor. Virtual controls retain priority. Context changes, cancellation, and layout rebuilds clear held input. The mode chip identifies inventory/PDA. Standard mode maps the new contexts back to the original dialog context. Original XML, font rendering, graphics, bindings and saved layouts are unchanged. Direct absolute touch, full native UI reflow and physical-device validation remain pending.

## 1.0.1-rc.8 — Native Mobile Experience

- RC8 introduces an experimental, opt-in Native Mobile Experience checkbox in Controls, off by default and persisted in launcher preferences. When enabled it adds compact icon captions in gameplay and the layout editor, explicit menu/game HUD switch labels, and separate menu pointer sensitivity normalized to the usable screen height. Off keeps RC7.4 pointer scaling and icon-only skin; the chip fit clamp is a general safety fix. No changes to saved layouts, graphics, original inventory/PDA XML, game font rendering or absolute touch menu coordinates. Device testing and APK build pending.

## 1.0.1-rc.7.4 — Advanced Mobile Input & Contextual Controls

- RC7.4 distinguishes gameplay, native main menu/loading and in-game dialogs through JNI; main menu hides inventory/PDA and alternate-click shortcuts while dialogs retain the existing controls. Manual menu/play switching remains available. Context changes rebuild layout and release held inputs. Overlapping circular controls select the nearest center, a second touch on a held button is consumed, menu drag ignores accumulated sub-threshold motion, haptics preference applies in menus, invalid scale/opacity values fall back safely. Existing layouts, bindings and RC7.3 skin retained. No true analog movement or object-specific interaction detection; Android/native validation pending.

## 1.0.1-rc.7.3 — Complete Touch Controls Redesign

- RC7.3 replaces colored rounded-square controls with a shared lightweight circular Canvas skin, monochrome vector pictograms, muted warm highlights, transparent concentric movement stick and a pill-shaped menu switch. Round hit testing is shared by the editor and runtime; held inputs retain margin. Modern default positions leave the center and upper-right more open. Classic, Minimal, Full and mirrored layouts remain optional; saved custom positions, visibility, opacity, profiles, key bindings and gesture handling are preserved. No new context-sensitive gameplay actions or true analog movement; native Android visual/input validation pending.

## 1.0.1-rc.7.2 — Prebuild Stability Audit

- RC7.2 replaces fixed shader option/name arrays with dynamic strings, serializes the diagnostic open-file registry with one shared mutex (logs outside lock, snapshot for dumps), and recognizes FPS launch flags at argument boundaries including end of command line. These are targeted source fixes, not proof of bug-free runtime. Graphics, FPS defaults and manual development workflow remain unchanged.

## 1.0.1-rc.7.1 — In-Game FPS Counter

- RC7.1 adds an optional Show FPS counter checkbox in Engine (off by default), saves the choice, applies native rs_fps after user.ltx and uses existing measured engine FPS, not the configured cap. Mobile counter is right-aligned near the top edge with resolution-relative sizing. Full stats and logging are independent. Console rs_fps on/off remains usable during a session; launcher choice is reapplied at next launch. Native compilation and on-device HUD positioning remain unverified.

## 1.0.1-rc.7 — Complete Trilogy Validation

- RC7 consolidates RC5–RC6.15 into a manual validation candidate. Fixes stale CI badging versionCode (33 versus 41 in RC6.15) by deriving version, code, artifact and APK filenames from Gradle. Adds metadata tests and explicit checks for both packaged vegetation shaders in each title; updates the old texture-memory test to match retained mip accounting. Repository tree review confirms required mode configurations, script files and 444 GL shader files per title; no retail .db/.xdb entries under res. Host Java policy suites passed 45 cases using copies verified against the repository blob hashes. Full native compile, packaged APK checks, device gameplay, performance and long-session validation are pending. Manual dispatch only; publication disabled; original graphics settings unchanged.

## 1.0.1-rc.6.15 — Final Performance & Stability Optimization

- RC6.15 audits previous changes and hardens chunk lookup against truncated headers, invalid sizes and signed seek narrowing; avoids registering null reader close. OpenAL target allocation now checks buffer failure and releases only valid handles, zeroes freed IDs, and validates listener inputs before updating shared state. Frame timing rejects nonpositive delta and avoids unsigned counter underflow without changing FPS targets. Shader preprocessing rejects missing/malformed includes and caps nesting; invalid cache writer is closed. Prior graphics and performance settings remain unchanged. No native build, device test, measured FPS or complete leak audit; disk-full cache write failures remain possible in the existing writer.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.14 — World Streaming & Memory Management

- RC6.14 tracks full mapped lengths separately from logical file/window lengths, unmaps exact regions, bounds archive entries before mapping and uses checked LZO decompression, releases failed allocations, handles empty archive entries, null mapping failures and stream close. Stream reads use bounded windows within the logical file, do not remap at exact EOF, support checked forward/backward seeking, and assemble strings safely across windows. Debug stream build-copy uses bounded 64 KiB buffers rather than full-file allocations. No changes to original archive formats, graphics, gameplay, AI or level assets; no background streaming architecture, native build or measured RAM/loading improvements.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.13 — Shader Cache & Loading Optimization

- RC6.13 adds a versioned disposable GL program binary cache for separate shader programs and monolithic linked programs, using the actual expanded shader text, stage/order, compiler options and GPU/driver fingerprint. Checks supported binary formats and entrypoints, fixed-size headers, bounded payload lengths and checksums; rejected binaries fall back to source compilation/linking. Stores actual returned binary length. Keeps shader references when a monolithic link fails. Optional -noshadercache bypasses cache. Monolithic shader stages still compile from source before linking; cache only avoids successful repeated program links. No changes to shader assets, graphics presets or automatic quality selection. Native compilation, cold/warm timing and device validation pending; no FPS gain or faster level loading claimed.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.12 — Advanced CPU & GPU Optimization

- RC6.12 batches OpenGL vegetation instance vec4 uniforms per existing draw batch instead of four scalar uploads per instance, preserving exact instance transforms, scale and lighting. Uses reflected uniform capacity, stage, type, program and location checks; retains scalar fallback for incompatible shader layouts and fallback uniforms. Supports both monolithic programs and separate vertex programs. Retains uniform capacity in reflection/equality/merge, sizes temporary merge storage by incoming table, avoids unused per-dump lighting computations and guards vegetation distance/fade divisions. No automatic graphics selection, changes to grass density, geometry, draw count, physics, or shader assets. Native compilation and GPU validation pending; no measured FPS gain, new shader binary cache or threading changes.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.11 — Extreme Engine Optimization

- RC6.11 removes automatic Ultra Low selection on low-RAM devices: new/unrecognized graphics preferences resolve to None, and existing saved selections remain intact (RC6.10 did not distinguish auto-selected and manual saved values). The existing performance-profile preference/default is unchanged. Ultra Low still requires selection or an explicit custom launch argument. Moves selected world-texture mip trimming ahead of fast DXT decoding: allocate and decode only retained levels, rebase once on successful decode; unsupported formats or disabled fast decoder retain the full CPU decode fallback. In Ultra Low, limits inactive model instances to two per asset and skips optional model prefetch; normal modes retain the previous budget and warm-up. Possible trade-off: more on-demand loading stalls. No gameplay or AI rules changed, no adaptive runtime resolution, GLES2 or ARMv7 implementation, no native build or measured performance improvement.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.10 — Low-End Device & Memory Optimization

- RC6.10 introduces Ultra Low, a separate launcher preset recommended by default only when no graphics preference exists and Android reports low RAM or <=3 GiB total memory. Caps effective resolution to 480p (optional experimental 360p), frame cap to 30, uses static sun shadow mode, reduces shadow map to 512, geometry LOD and bone update frequency, disables optional effects and caps audio targets to 16 and visual rain budget to 750. On Android only, uploads up to two fewer high-resolution mip levels for selected world-texture families; GPU allocation and tracked bytes use the retained mip chain. CPU decode still loads the full original image. Other modes retain native texture upload/audio/rain behavior. Selecting another managed graphics preset rewrites its settings; None retains in-game settings. No new renderer, 32-bit ABI or GLES2 support; existing minimum Android 7+, ARM64 and GLES3 capabilities still apply, including deferred-renderer limitations. FPS and RAM gains, native compilation and device compatibility remain unverified.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.9 — Audio, Sound Environment & Music Compatibility

- RC6.9 hardens shared Ogg Vorbis audio streaming: zero-fill unread tails, bound recovery attempts without subtracting error codes from output offsets, validate seeks and stream opens, reject incompatible channel/rate chains, oversized or empty PCM and truncated metadata, and align buffer sizes to sample frames. Fix duplicate concurrent source-cache insertion. Handle missing OpenAL devices and failed context activation, guard shutdown, initialize listener in right-handed coordinates and ignore invalid source/listener positions. Original music, voice, footsteps, ambient assets, attenuation rules and sound quality settings are unchanged. Actual 3D audio, Android backend behavior, audio memory and performance require native compilation and device tests.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.8 — Physics, Collision & Animation Compatibility

- RC6.8 initializes interpolation history, reads ODE position scalars without vector aliasing, rejects invalid/degenerate rotations, normalizes valid quaternions and retains the latest valid sample on update/reset failures. Handles null bodies and invalid interpolation timing. Deletes original animated-shell joints in reverse index order so erased entries are not skipped; preserves leave_joints=all. Guards invalid physics step/frame deltas and zero animation-speed sampling intervals. Existing collision geometry, fixed-step defaults, solver iterations, ragdoll parameters and original animation assets remain unchanged. No native build or measured physics, collision, door, ragdoll, animation or ARM64 performance validation.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.7 — Advanced NPC AI & A-Life Compatibility

- RC6.7 validates cached offline routes against the current graph vertex, clears failed/obsolete paths and partial travel state, resets elapsed-time tracking on online/offline transitions or clock rollback, guards zero movement speed and time factor, initializes path speed, and avoids normalizing coincident positions. Patrol navigation stops or reverses without selecting an empty branch; empty/invalid patrol targets are not passed to detail navigation, and first/last point selection uses actual vertex IDs. Existing original AI tasks, spawn rules, update budgets, navigation restrictions and Lua bindings remain unchanged. No native build, device testing, NPC performance measurement or campaign AI parity claim.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.6 — Lighting, Weather & Atmospheric Effects Compatibility

- RC6.6 wraps game time across multiple days, uses actual game time for dynamic sun calculations, handles cyclic weather-effect lead-ins and degenerate keyframes before division, guards incomplete weather-effect descriptors, prevents invalid thunderbolt scheduling and stops expired flashes before sampling animation, clears stale rain items/splashes in dry weather and skips splash generation for missed or invalidated drops. Original weather assets, colors, rain density and quality settings are unchanged. No claim of lighting, fog, water or atmospheric visual parity; native compilation and comparative device tests pending.
- Manual-only build and disabled publication retained.

## 1.0.1-rc.6.5 — Rendering Accuracy & Original Visual Fidelity

- RC6.5 corrects normalized D3D border colors for GL/GLES sampler objects, maps D3D MAXMIPLEVEL to sampler minimum LOD instead of the invalid sampler MAX_LEVEL parameter, preserves LOD limits when global mip bias changes, and clamps anisotropy to the reported GPU limit. Older GLES edge-clamp fallback remains. No forced graphics-quality changes. Lighting, shadows, particles, weather, transparency and texture fidelity need comparative device testing; this does not establish parity or FPS gains. Manual APK build and disabled publication remain unchanged.
- Add source-level sampler regression checks; native compilation and device validation pending.

## 1.0.1-rc.6.4 — Inventory, HUD & Native UI Compatibility

- Initialize the original SoC outfit silhouette even when the outfit slot is empty; check atlas entries and use the original default icon if an equipped outfit icon is unavailable.
- Publish native menu state from the game thread to Android through SDL/JNI; switch the overlay on the Android UI thread, retain manual MENU/PLAY fallback and release held inputs during layout reload.
- Avoid updating the same top dialog twice per frame.
- Preserve original armor HUD behavior: show outfit condition only while an outfit is equipped.
- Source checks only. Native callback, rendered silhouette, equipped armor indicator, all menu transitions and performance require Android validation. No automatic APK build or publication.

## 1.0.1-rc.6.3 — Advanced Memory Management & Streaming Optimization

- Prevent repeated deferred uploads of already loaded sequences and placeholder textures; avoid duplicating sequence resources and keep explicit unload/reload behavior.
- Guard empty sequences and saturate the existing 28-bit texture memory counter. Reset cached dimensions and timing on unload.
- Stop failed texture uploads early, and avoid retrying immutable allocation through a second allocation path after GL_OUT_OF_MEMORY.
- Cap inactive model clones per asset to eight on Android; discard excess at the existing safe deletion point, never evict active objects. Clear stale deferred-delete queue on destruction.
- Report tracked texture memory and process PSS, including Android low-memory callbacks. These are diagnostic metrics, not exact GPU residency.
- No forced mip reduction, asynchronous GL upload, active resource eviction, or global memory budget. Native compilation and actual memory/FPS improvements remain unverified. Manual build and publication policy unchanged.

## 1.0.1-rc.6.2 — Original Assets & Animation Compatibility

- Prefer exact widescreen HUD motion aliases, then use the same original alias without the aspect suffix. Use one resolver for playback and existence checks.
- Recognize cyclic and short animations by motion definition rather than arbitrary duration; compute simulated duration using the configured motion speed. Clear stale motion definitions and validate animation timing.
- Diagnose empty/malformed animation aliases, missing motion definitions and invalid speed values without manufacturing replacement animations. Required playback still reports missing aliases.
- Guard unavailable HUD sound handles and malformed optional sound entries while retaining sound-variant indices.
- Skip absent optional model prefetch entries and overlong names; required model loading remains strict.
- Reject invalid UI atlas entries and initialize texture lookup results. Preserve original atlas priority.
- Add source regressions. Native Android compilation and campaign/device testing remain pending; missing original resources are not recreated. Manual-only build; publication disabled.

## 1.0.1-rc.6.1 — Original Game Mechanics & Script Compatibility

- Validate Lua callback names, handle UTF-8 BOMs and restore stack depth on failed namespace lookup; use raw named field lookup instead of traversing mixed-key tables.
- Report missing required scripts and coroutine exceptions; preserve actual script predicates and avoid synthetic quest success.
- Guard stale dialog references, missing initial phrases, empty reply lists and optional dynamic text. Report previously swallowed dialog action exceptions.
- Avoid duplicate task state callbacks, reject invalid objective indices, and select the active task by its actual task type.
- Guard item-use notifications and interaction targets during UI and object transitions.
- Add source regressions and extend the standalone Lua policy tests. Native compilation and complete trilogy gameplay remain unverified. Manual build and publication policy unchanged.

## 1.0.1-rc.6 — Gameplay Compatibility & Functional Completeness

- Correct binocular zoom direction, optional vision configuration, spawn status, vision lifetime and UI checks; allow the original optical overlay when optional vision is disabled. Guard invalid zoom range.
- Remove invalid binocular UI objects and free resources on object removal.
- Safely stop absent optional HUD sounds and bound sound selection indices.
- Add customizable optical zoom controls, optional map/contact/night vision shortcuts and menu scroll/accept controls. Preserve existing layout profiles and user bindings; report occupied binding slots.
- Register 11 source regression checks. Full trilogy gameplay, original assets, all quest mechanics, measured frame rate and Android build remain unverified. Keep manual build and publication disabled.

## 1.0.1-rc.5.6 — Runtime Compatibility & Engine Polish

- Handle real single-tile SoC UI atlas entries without attempting to load nonexistent three-segment assets. Guard zero-area UI geometry and missing default texture names.
- Remove redundant graph probes with discarded results, reset direction signs per candidate, initialize path parameters and guard empty or too-short trajectory buffers. Keep genuine navigation failures visible.
- Batch ordinary native log writes (64 lines or 500 ms when messages arrive) and logcat writes (32 lines or 250 ms when messages arrive); keep explicit forced flushing, critical-line flushing, and closing flushes.
- Find native engine logs under the standard _appdata_/logs path as well as known legacy locations; avoid diagnosing startup failure from missing files alone. Exports retain prior session logs if found.
- Add 11 source regression checks. RC5.4–RC5.6 have not yet been compiled or tested on Android; missing original audio/animation assets and map overlaps remain unresolved. No automatic APK build or publication.

## 1.0.1-rc.5.5 — Frame Pacing & Runtime Compatibility

- RC5.3 tester logs on Moto G200 5G confirm SoC reaches gameplay, creates a save and loads the first level; startup model/texture prefetch was about 50 seconds. Real frame work varied substantially.
- Optimize Android engine modules at -O2 in diagnostic builds while retaining DEBUG checks; third-party targets keep existing flags.
- Use high-resolution fractional frame periods and five-second aggregate timing for game update, render and worker wait. Detailed phase logging is opt-in via -frametrace; keep the stall watchdog.
- Limit repeated missing HUD animation and missing texture diagnostics without changing asset lookups; throttle path failures, validate path endpoints and guard invalid patrol indices.
- Respect individual driver-reported compressed formats and core GLES ETC2/EAC instead of software-decoding supported formats based solely on full S3TC support.
- Fix invalid Lua diagnostic expressions and make continuous debug hooks opt-in (-luatrace) or enabled for an active hook profiler. Real Lua errors remain reported.
- Coalesce touch HUD redraws on display frames and avoid HUD redraw during camera-only gestures. Default new performance preferences to Smooth 60 FPS; preserve saved choices.
- Known remaining asset issues: missing legacy animations, sounds, UI textures and overlapping map rectangles. No replacement asset mappings are guessed. No claim that all FPS drops or pathfinding failures are resolved.
- Native build and real Android retest pending. Manual APK build and publication policy unchanged.

## 1.0.1-rc.5.4 — Engine Warning Cleanup & Runtime Stability

- Address 17 targeted engine source files after reviewing the RC5.3 compiler diagnostics: graph value initialization, sound statistics, UI and console pointer guards, server sorting, empty network backend, render-target dimensions, model-bone and community sentinels, AI level sentinel, iteration and Lua stack diagnostics.
- Clean up misleading indentation and align script token destructor declaration with definition. Preserve diagnostics rather than suppress warnings.
- Add 17 targeted source regression tests to the manual workflow. Keep builds manual and publication disabled.
- RC5.3 compiled successfully; RC5.4 has not yet been compiled or run on Android. External ODE diagnostics and other compiler warnings remain open.

## 1.0.1-rc.5.3 — Stability Audit

- Reject truncated textures and unsupported upload targets; avoid returning GPU handles after failed uploads and account for uploaded mip-chain memory.
- Require full S3TC extension rather than assuming any DXT extension supports all formats.
- Validate save-directory length and writer validity; guard filesystem stat failures and missing save-preview chunks, actor or graph entries.
- Propagate early level-load failure to client startup instead of asserting on the result; report missing level configuration.
- Prevent initial movement on floating joystick edge touches; align editor hitboxes and skip malformed per-button JSON entries.
- Update source regression checks. Android compilation, JNI execution and device testing remain pending; no claim of complete engine bug coverage.

## 1.0.1-rc.5.2 — Customizable Touch Controls

- New balanced, full and mirrored left-handed HUD presets; optional actions can be restored or hidden individually.
- Per-control normalized position, radius and opacity persisted per game; both gameplay and menu HUDs editable. Existing position-only layouts migrate without losing coordinates.
- Fixed or floating movement joystick, joystick radius/opacity/deadzone, vertical camera inversion, optional vibration. Mode switch remains visible as a fallback.
- Zone-style editor with direct drag, selection, precise sliders and preset reset. Existing SDL action bindings and global sensitivity/scale settings retained.
- Manual-only build; device usability and native input validation pending.

## 1.0.1-rc.5.1 — Zone Launcher Redesign

- Four persistent navigation tabs for campaign, engine, controls and data/mods; retain all existing control IDs and game launch paths.
- Original vector Zone landscape, olive metal panels, amber accents, larger touch targets and state-aware buttons. No retail artwork or audio bundled.
- Show game-data readiness on campaign page and link to storage/mod settings. Native game menu still handles saves; no separate save browser yet.
- Retain RC3–RC5 changes; Android APK builds remain manual only. Visual/device validation pending.

## 1.0.1-rc.5 — Gameplay Startup & World Loading Stability

- Validate level stream and header before loading collision and render geometry; log phase timings and object readiness.
- Guard missing A-Life command line, level and config readers; delay last-save bookkeeping until successful loading or new-game creation.
- Guard save compression and writer failures, preserve previous save name on those errors. No save-format change or transactional save recovery.
- Android model prefetch skips already pooled visuals and logs aggregate timings; optional missing prefetch configuration is handled.
- Retain RC3/RC4 and manual-only Android build. Native compilation and on-device verification pending.

## 1.0.1-rc.4 — Rendering & Resource Loading Optimization

- Avoid redundant DDS lookup for non-bump textures; retain KTX/DDS lookup priority and bump fallback.
- Release the archive reader after GLI loads the owned texture data, before CPU decode and upload; report empty texture data without attempting upload.
- Skip repeat loading of resident GL textures on Android and log aggregate deferred-upload time. Gate per-texture debug logs behind -texturetrace on Android.
- Reset deleted GL texture handles and accounting, release failed video textures, and guard invalid sequence rates and early-return binding recursion.
- Preserve RC3 object factory changes and manual-only Android build. Performance and gameplay require physical-device validation.

## 1.0.1-rc.3 — Object Factory & A-Life Startup Fix

- Run the SoC MAIN_MNU fallback only after configured Lua registrators and before exporting class IDs; preserve the duplicate-class assertion and reset lifecycle.
- Log whether the configured registrator supplied MAIN_MNU or the fallback was needed.
- Android build is manual-only; no push-triggered APK builds on this development branch.
- Device startup and new-game validation pending; texture performance changes deferred until profiling.

## 1.0.1-rc.2 — Black Screen & Lua Registration

- Fix unsafe exporter traversal when dependency discovery rehashes the node map; deduplicate identical registrar callbacks and avoid exporting a completed Lua VM twice.
- Log each registrar origin and native registration completion on Android; report both Lua names and the C++ type if luabind detects a conflict. Keep the upstream duplicate-class assertion intact.
- Add 9 host checks (242 expected total). The precise conflicting class was absent from RC1 logs; the black-screen fix is not yet verified on a device.

## 1.0.0-rc.1 — Trilogy Release Candidate

- Freeze the feature set from 0.13.0; retain the shared trilogy launcher.
- Build an ARM64 Android debug-signed test APK, verify signature and required overlay files, reject packaged .db/.xdb archives.
- Add 7 release packaging tests (233 expected total).
- Publish the exact verified APK, SHA256, build commit, signature information, installation notes and license as a GitHub prerelease only after CI passes.
- No physical device testing or stable signing key yet. Not a stable 1.0.0 release.

## 0.13.0 — Stability Update

- Replace readiness polling with SDL native-state notifications and explicit preparation completion.
- Gate touch input on preparation, Activity resume/focus, native resume, and absence of destruction/failure.
- Guard SDL transitions against absent surfaces and finishing/destroyed Activity.
- Detect case-folded mod directory collisions and reject oversized physical paths; check cancellation during index preparation.
- Add 14 regression checks (226 expected total). Device lifecycle and full trilogy gameplay still require validation.

## 0.12.0 — Mod Support

- Select one optional loose-resource mod per game, under mods/name/gamedata.
- Validate names, paths, case collisions, protected config and resource limits before launch.
- Native Android VFS registers mod resources at startup and reads their physical files without copying to base gamedata.
- Report overlaps with base resources; blank selection disables the managed overlay on restart.
- Add 25 host layout checks (212 expected total). Device mount and actual mod gameplay remain unverified.
- Queue builds instead of canceling the preceding Android validation run.

## 0.11.0 — Compatibility Update

- Stop creating script coroutines when module loading fails; register coroutine state before compiling its entry chunk.
- Restore Lua stack on failed console chunks and avoid fixed-size command formatting buffers.
- Check generated namespace headers and combined script buffer sizes; bound the missing-file cache.
- Destroy script processes before closing their VM and free old script buffers on reinitialization.
- Preserve inherited Lua thread-root workaround, script scheduling, gameplay scripts and mode-specific Lua options.
- Add 17 native policy checks (187 expected total). Actual Lua execution, quest progression and device behavior remain unverified.

## 0.10.0 — Engine & Gameplay Compatibility

- Retain the existing trilogy launcher.
- Match save previews and existence checks to the loader's selected .sav/.scop format.
- Reject incomplete headers, empty payloads and Android unpacked sizes over 512 MiB.
- Add checked LZO decoding and verify exact decompressed length before unloading the simulation.
- Close invalid save streams and release preview buffers on early returns.
- Add 13 native header-policy checks (170 expected total). Device gameplay and full save parser validation remain pending.

## 0.9.0 — Performance Update

- Add independent FPS profiles (keep current, 30/30, 45/30, 60/30, 90/60, engine maximum 501/60).
- Android-only engine defaults 60 gameplay / 30 menu; existing game config can override.
- Optional foreground memory and Android thermal status logs at 30-second intervals, stopped on pause/destroy.
- Compare bundled scripts/shaders against installed copies with bounded buffers and skip identical writes; preserve existing extraction policy and cancellation.
- Add 23 host checks (157 expected total). No device FPS, battery, thermal or memory benchmarks yet.

## 0.8.0 — Mobile Interface

- Add a manual MENU/PLAY mode switch, with normal launcher Start initially using menu mode.
- Compact menu overlay replaces gameplay controls with Back, Inventory, PDA, right click and Select.
- Relative touchpad, tap-to-click with movement/time thresholds and explicit held Select for dragging.
- Respect Android display cutout safe insets and preserve per-game proportional layouts.
- Fit overlay labels to available button widths and add a text shadow.
- Add 23 host checks (134 expected total). Native UI XML, fonts, game-state detection and direct absolute tapping are unchanged; device validation pending.

## 0.7.0 — Shadow of Chernobyl

- Recognize legacy lettered gamedata.db parts and inspect root archive layout without imposing CoP folder requirements.
- Validate SoC filesystem aliases, including singular gamedata/config, and initialize isolated appdata folders.
- Diagnose nonempty .sav saves, unfamiliar headers, foreign extensions and legacy locations without conversion.
- Normalize only game_mode=soc in stale configs with backup; preserve inherited Lua and slot settings.
- Remove inherited save-loading actions from graphics config for all three games.
- Add 23 host checks (111 expected total). Native startup and gameplay still require device verification.

## 0.6.0 — Clear Sky

- Clear Sky-specific resource inventory, canonical folders and filesystem alias validation.
- Count native .sav files; warn about foreign extensions, legacy save locations and unrecognized save headers. No conversion or deletion.
- Restore game_mode=cs and legacy slot ordering in stale Clear Sky configs, with one pre-change backup. Preserve user Lua choices and report differences from bundled defaults.
- Remove inherited save-loading actions from Clear Sky graphics writes; CoP behavior unchanged.
- Add 24 host checks; real-device gameplay, Lua behavior and save loading still unvalidated.

## 0.5.0 — Call of Pripyat

- Recognize .db/.xdb numbered archives and ignore unrelated Windows database files.
- Report CoP resource groups and native .scop saves; missing groups warn rather than reject repacked installs.
- Prepare canonical CoP save/log/screenshot folders and verify installed filesystem aliases.
- Remove inherited save-loading commands from CoP graphics configuration; leave saves and legacy locations untouched.
- Atomically update game-mode config and filesystem backup.
- Add 22 host filesystem/config tests. Archive contents, Lua gameplay, FPS and actual save loading remain unverified on devices.

## 0.4.0 — Touch Controls

- Clear virtual input on focus loss, pause, destruction, cancellation and layout changes.
- Gate touch input on SDL startup; retain per-pointer roles and correct shared mouse-button transitions.
- Configurable joystick radius and dead zone with hysteresis; normalize camera movement to display height and retain subpixel deltas.
- Per-game layout profiles using the previous shared layout as a migration fallback; editor follows selected game.
- Validate coordinates and keep controls on screen; editor tracks one drag pointer.
- Add 17 host-side math tests. Physical gamepad and gyroscope behavior are not newly implemented or validated.

## 0.3.0 — Rendering Engine

### Android build hotfix

- Select GameSpy's existing non-threaded implementation on Android to avoid unavailable pthread_cancel. Legacy GameSpy network behavior is not validated; synchronous DNS may block. Desktop builds are unchanged.

- Shared renderer selection policy; require both packaged ANGLE libraries and Vulkan feature for ANGLE/Vulkan.
- Native GLES fallback on missing prerequisites or preload failure (not a guarantee of context recovery).
- Launcher GPU capability summary and native GL context diagnostics; actual GLES version and texture/MRT limits.
- Preserve in-game graphics settings in None mode and write user.ltx atomically; cache only successful writes.
- Aspect-matched 480p resolution option and 14 host policy checks.
- CI uses the runner's preinstalled SDK manager directly, avoiding the failed obsolete tools installation in 0.2.0.
- Native build, GPU behavior and performance remain unverified.

## 0.2.0 — Android Runtime

- Configure Android SDK before calling sdkmanager; fixes the 0.1.0 CI setup failure.
- Validate storage access, game directory and nonempty readable archives before launch.
- Do not release the SDL native-start gate after failed game preparation; show an error and return to launcher.
- Serialize preparation, cancel abandoned extraction and use atomic file writes for bundled overlay files and fsgame.ltx.
- Validate scripts actually bundled for each mode (Clear Sky no longer uses a stale CoP script checklist).
- Add six host-side preflight checks; native build and device validation remain pending.

## 0.1.0 — Foundation

- Independent mobile application version and launcher branding.
- Manual bug tracker defaults to this fork; no credentials required for normal builds.
- Dedicated Android ARM64 debug build workflow with package checks and checksum.
- Build guide and per-game device validation criteria.
- Upstream engine, game modes, save paths and input behavior preserved.

Status: development alpha; build and device validation pending.

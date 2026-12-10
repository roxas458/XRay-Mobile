# XRay-Mobile 1.0.1 RC9.8.1 — Installation and testing

## Requirements
- Android 7.0+ (API 24+), ARM64 Android OS, OpenGL ES 3.0+.
- A lawful PC copy of each title you want to test; no original game archives are included.
- Space for the APK, copied game data, saves and extracted overlays. Actual RAM/GPU compatibility is unverified.
- Use the verified APK artifact from the development branch's manually dispatched CI run, or an explicitly approved prerelease. Verify its SHA256 against SHA256SUMS. On a PC with Android build-tools, use apksigner verify --verbose --print-certs <apk> to inspect the certificate. Debug certificates are not a stable publisher identity.

## Install
Back up your existing game folders and saves, including _appdata_/savedgames, before changing versions. If Android rejects an upgrade because signing certificates differ, do not remove the old installation until backups are verified. Earlier CI debug APKs may have different signing certificates. The candidate is a debug APK intended for voluntary testing, not a production-signed release.

Copy the original game data to separate directories under your chosen OpenXRay root, for example:

    /storage/emulated/0/OpenXRay/
        soc/   (original gamedata.db* files)
        cs/    (original database archives and their folders)
        cop/   (original database archives and their folders)

Preserve the original directory layout. Select the root and game in the launcher. Android may request file access to load your chosen data; review the requested permission. Bundled overlays are extracted automatically; do not overwrite your original PC installation or mix games. The port maintains separate _appdata_ folders. The menu/play switch is manual.

## Mods (experimental)
Put one compatible loose-resource mod in <mode>/mods/<name>/gamedata. Select its folder name in the launcher. Clear the name and restart to disable managed mods. No native binary plugins, archive mods, stacking or ZIP installation. Keep independent backup saves.

## Acceptance checklist
For each title, record device, Android version, GPU, resolution, FPS cap and exact APK commit:
- Clean installation and launch with valid data; missing-data error.
- Main menu, new game, movement, inventory, PDA, dialogue.
- Pause/resume, loss of focus, repeated launches.
- Save/load/restart, representative quest triggers and transitions between levels.
- Observe memory/thermal logs and any crashes.
- Test one trusted compatible mod separately, then disable it.

Report failures with reproducible steps and logs after removing personal information. A successful CI build is not proof of a playable campaign. RC1 reached native script export on a physical device but aborted before the menu. RC2 reached the menu but failed during new-game startup with a duplicate MAIN_MNU. RC5 requires a fresh device retest, including repeated new games and save reloads. Compare the Android texture upload timings and first-frame time with RC2 using the same game data and graphics settings.

RC5: test a new game, save and reload, return to menu, then start a second new game. Back up saves first. Report world startup, A-Life startup and Android model prefetch timing lines plus any fatal errors. Do not test corrupt saves using your only copy.

RC5.1 launcher: select the game in Campaign; set root directory and mod in Data / Mods; configure rendering in Engine and touch in Controls. Open Game Menu to load a save. Test all tabs, keyboard, small landscape screens and both launch buttons.

RC5.2 controls: open Controls / Edit Controls Layout, select Game HUD or Menu HUD, drag a control or use Buttons for size, opacity, visibility and coordinates. Presets replace the draft; Save applies per game. Test simultaneous movement/look/actions, switching menu mode, pause/resume and restoring hidden controls.

RC5.4: verify sound debug overlay, inventory and server UI, loading an AI level, NPC navigation and Lua diagnostics; repeat RC5.3 gameplay, save/load, rendering and touch tests in each game. APK publication remains disabled pending explicit approval.

RC5.5: test the same saved scene with native resolution and the aspect-matched 720p option (Smooth 60 profile). Export logs after 5–10 minutes per run and compare [perf] work_avg, max, >=40ms, update_max, render_max and wait_max. Use -frametrace or -luatrace only for targeted diagnostics; leave them disabled for performance comparisons. Record device and in-game settings. Repeat new game, save/load, suspend/resume and inventory/menu tests. Do not mix versions when comparing results.

RC5.6: check inventory, PDA, save/load menus and both horizontal/vertical scrollbars; compare performance with the same resolution/profile; export logs and confirm native engine log is present if the engine created it. Check NPC movement and map transitions in all three campaigns. Enable -force_flushlog for focused crash investigation only; normal logs are batched and the final buffered ordinary lines can be lost on abrupt termination.

RC6: test binocular open/close, optical zoom +/- and reselect, plus PDA, map, contacts, inventory scrolling, dialogue choices, detector and flashlight in each supported campaign. Optional shortcuts are enabled through HUD Workshop; retain existing user layout settings. Test scene transitions and save/load, and compare the same scene FPS at identical graphics settings. If a custom key conflicts, inspect the Launcher log before changing bindings. No automatic APK publication.

RC6.1: test dialogue branching and scripted text, repeat conversations, quest acceptance/completion/failure and rewards, PDA markers, item pickup and use, save/reload and level transitions for each game. Export engine/logcat logs on failure and record the exact quest and dialogue. Check RC6 binoculars and RC5.5 performance changes as part of the same cumulative build. No automatic APK publication.

RC6.2: test HUD animation transitions on both native and 720p resolutions, inspect animation and audio playback, equip/unequip items, open inventory/PDA/menu, start a new game and load existing saves in each campaign. Export logs with exact section/alias and resource names if a required resource is missing. Compare frame timing with identical settings; no automatic publication.

RC6.3: compare processPssMiB and tracked texture memory in the same scene after repeated level changes and save loads; check animated textures, video menus, model reappearance, frame timing and Android low-memory events. Test at identical graphics settings for at least 30 minutes per campaign. No automatic APK publication.

RC6.4: start a new SoC game, open inventory without an outfit, equip and remove an outfit, check its silhouette and HUD condition bar. Open/close inventory, PDA, trade, dialogue, pause and main menu; verify touch layout switches and no held input persists. Compare menu frame times at identical settings. Test the same UI transitions in CS and CoP. Manual MENU/PLAY remains available. No automatic APK publication.

RC6.5: compare the same save/scene, graphics settings, resolution, time of day and weather on the Android device and original PC release. Inspect texture mip transitions, terrain, foliage, shadow edges, sky, fog, transparent surfaces, water and particles; test anisotropy at minimum and maximum supported settings. Record GPU/driver, GL errors and screenshots. Test all three campaigns and the prior RC6.4 menu/inventory fixes. Do not infer visual parity or FPS improvement from source checks.

RC6.6: compare sunrise, sunset, midnight transitions, weather effects at exact keyframes and across midnight, repeated rain/dry transitions and lightning in each title. Check sky, clouds, fog, dynamic sun, shadow edges, water reflections, indoor/outdoor rain and particle behavior at identical settings. Record device/GPU, logs and screenshots; include prior RC6.4 and RC6.5 regressions. No visual parity or FPS measurement is claimed.

RC6.7: for each campaign, observe NPC and creature patrols (including dead ends, single-point and returning patrols), inactive/active transitions as the player travels, stationary offline objects, save/reload and level transitions. Compare original task progression and frame timing with identical settings; report exact location, route and logs for any stalled NPC. No confirmed FPS or AI parity improvement. Prior RC6.4–RC6.6 regressions remain in scope.

RC6.8: compare movement, stairs, slopes, door collisions, movable props, animated physics shells, ragdoll transitions, pause/resume, low frame rate, and save/reload across all three games. Compare frame timing with identical settings; report invalid physics step messages and reproducible glitches with logs. Native build and device validation remain pending.

RC6.9: test original music, NPC dialogue, footsteps, doors, indoor/outdoor ambient audio, directional mono sources, stereo music, looping sounds, volume controls, pause/resume and repeated level loads on each title. Compare audio glitches, memory and frame times at identical settings; test supported output routes and report OpenAL errors. Missing or malformed optional sounds should not corrupt audio buffers. No native build or measured audio parity claimed.

RC6.10: select Ultra Low in Engine graphics presets, start at 480p or choose experimental 360p. Compare each campaign against Potato and normal settings on the same save, device, weather and scene for frame time, PSS and tracked texture bytes, audio channels, rain and menu readability. Verify UI textures and save thumbnails remain unchanged and changing to another managed preset restores its settings. Do not equate FPS cap with achieved FPS. No 32-bit/GLES2 support or universal device guarantee.

RC6.11: on a fresh install verify None is selected even on low-RAM devices. An existing Ultra Low selection may have been stored by RC6.10; manually select another managed graphics preset to restore its quality settings, or None to retain in-game settings. Compare DXT CPU decoding, texture memory, startup time and first-use model stutter across all three games. Test fast decoder on/off and native compressed paths. No automatic hardware-based quality reduction.

RC6.12: compare grass-heavy scenes at identical camera, weather, density and graphics settings. Verify still/waving grass, full and partial batches, separate/monolithic shader paths, GL errors, modded shaders, frame times and screenshots for all titles. Check that None remains the fresh-install graphics default. No native build or measured performance improvement claimed.

RC6.13: compare first launch and repeat launch with identical settings; compare -noshadercache, cold and warm cache. Verify shader changes/mods, driver/backend switches and corrupt/truncated cache recovery in each title. New cache directory shaders_cache_oxr_v2 under game app data is disposable. Old cache is not used. No measured timings or native validation yet.

RC6.14: verify repeated level loading, archive and loose-file/mod loading, save reload, transitions and long sessions for each game. Compare mapped memory/PSS and frame timing with identical settings; include logs for corrupted archive rejection or stream bounds failures. Native compilation and device tests pending.

RC6.15: validate startup and repeat launch, archive/loose resources, malformed mods, low audio resources, pause/resume, level changes and extended gameplay. Compare frame-time samples and PSS on identical settings. Full native compile and trilogy device tests remain required before release.

RC7: see VALIDATION.md (doc/xray-mobile-rc7-validation.md in the repository). Keep separate data folders and test each campaign independently. No release sign-off until the APK checks and device matrix are complete.

RC7.1: Engine > Show FPS counter. Enable or disable before launch; test in each campaign at 360p, 480p and normal resolution. Compare displayed measured FPS with logs where available; ensure no clipping or overlap with touch controls. The launcher checkbox is independent of frame rate limits and thermal logging.

RC7.2: validate shader options, optional file diagnostics and FPS toggle. See the RC7 device matrix. Do not treat successful compilation as campaign validation.

RC7.3: Controls > Edit layout > Presets > Modern, then Save to replace existing custom positions only if desired. All layouts use the new circular skin. Test both HUD modes, two-thumb input, drag/release, cutouts, opacity, all three campaigns and FPS overlap. Context-aware action visibility is not implemented.

RC7.4: verify transitions from main menu to gameplay, inventory/PDA/dialog and back, held input release, overlapping controls, menu tap/drag and manual switching in all three campaigns. No object-specific interaction prompts or analog movement changes.

RC8: Controls > Native Mobile Experience (experimental). Compare off/on using the same saved layout in all three campaigns; check labels in gameplay/editor, menu pointer response, cutouts, and switch between modes. Disable before restarting to return to the standard RC7.4 experience. Original native game UI is unchanged.

RC8.1: Enable Native Mobile Experience, open the inventory and position the virtual cursor on an item. Hold a free touch area for 400 ms, slide, then release to test drag/drop. Position the cursor over a scrollable list and move two free fingers vertically. In PDA, place the cursor over the map and pinch/spread two free fingers. Verify cancellation, mode switching, both fingers lifting in either order, virtual button priority, and unchanged standard mode in SoC, CS and CoP. These are trackpad gestures, not direct touch at screen coordinates; map zoom depends on the active control accepting wheel input.

RC8.2: Compare Standard and Native Mobile Experience in each campaign using the same display and HUD layout. Check long Russian/English interaction prompts, dialogue questions and answers, text wrapping, minimum row selection, scrolling, and overlap with touch controls at 16:9, 18:9 and 20:9. Check mod-provided fonts and relaunch with the option disabled. The prompt adjustment reserves bottom space but does not detect every custom control position.

RC8.3: Compare both modes at 16:9, 18:9, 20:9 and 21:9 with cutouts on either side, stock/custom and mirrored layouts. Verify minimap compass and map alignment, status panel, inventory/PDA close controls and gesture hit targets. Runtime relocation is not saved and may differ from the editor preview. Crowded layouts can retain overlaps; full window scaling remains future work.

RC8.4: With Native Mobile Experience on, tap main-menu buttons, dialogue responses, inventory items and PDA tabs directly. Hold inventory items for 400 ms and drag, test cancel/pause and crossing out of the window, and verify two-finger wheel gestures over the target list/map. Verify switching contexts never clicks the next screen or moves the gameplay camera; compare Standard off/on and 16:9/20:9 cutouts. Cursor is still rendered by the original engine. No native build or device test is claimed.

RC8.5: Compare both modes in all three campaigns. Verify hidden cursor artwork but working tooltips and drag/drop, restored pointer with an external mouse or relative fallback, vertical list scrolling without a click, horizontal swipe rejection, two-finger PDA pinch, cancelled drags, feedback on tap/hold, and haptics disabled. Test context switches, app background/resume and screen cutouts. No APK build or measured performance improvement claimed. Next planned milestone: engine stability, bug fixing and measured performance optimization.

RC9: compare RC8.5 and RC9 with same device, save, graphics, renderer and FPS cap. Three 60-second runs per scenario (standing, walking, populated location, inventory/PDA). Check background/resume, fast drops, repeated UI switches and all three campaigns. Record frame_trace.log and logcat. Work and cadence percentiles are capped at 256 ms, maxima are uncapped; cadence is not display presentation timing. No measured improvement yet.

RC9.1: compare RC9 baseline on the same save/settings; inspect work/cadence percentiles and wait maxima, CPU usage, thermal state, startup and repeated new/load/exit cycles. Test 1-core emulation and many-core Android, pause/resume and device rotation. Host queue stress does not validate engine scheduling or thread-local task lifetime. No APK or benchmark claimed.

RC9.2: Compare RC9.1 and RC9.2 on identical renderer, save, quality, resolution, VSync and FPS limit. Test cold/warm shader cache, DXT and ETC2 inputs, uncompressed UI textures, forced CPU decode, anisotropy, pause/resume, renderer reset and memory diagnostics during rendering. Test Mali/Adreno if available. Compare frame_trace.log render/work/cadence metrics and load times; no benchmark or APK claim yet.

RC9.3: Compare RC9.2 and RC9.3 process PSS, native heap and texture estimates at startup, video playback/exit, repeated new/load/disconnect and a 30-minute session. Verify normal OGM, alpha OGM, malformed/truncated videos, animated textures and unchanged game visuals. PSS and resource estimates are not equivalent to actual GPU memory. Full device/engine testing pending.

RC9.4: compare identical saves in all three campaigns, populated locations, NPC online/offline transitions, level travel, reload and Lua-heavy mods. Verify script startup order, round-robin fairness, default and custom script budgets, registry clear/repopulate, no additional script errors and unchanged A-Life behavior. GC policy is unchanged. Record CPU frame-update timings and memory; no measured improvement yet.

RC9.5: compare identical saves at normal and low FPS, movement, doors, ladders, movable props, ragdoll, level transitions, pauses and resume. Verify contact forces, interpolation, normal collision behavior, no new physics errors, unchanged ODE settings and existing catch-up behavior. Record physics timings and frame metrics; no device benchmark or native compile claimed.

RC9.6: back up saves before testing. In each campaign, test manual/quick/auto save, overwrite, load, preview, transitions, restart and large mod saves. Simulate full storage, invalid destination and app termination during a temporary write; verify previous save remains readable. Test malformed chunk lengths and packet sizes in copies only. Compatibility with old saves must be confirmed on-device; structural validation does not validate every nested game record.


RC9.8: use the same game data, scene, settings and device for baseline and candidate. With diagnostics enabled, capture frame_trace.log and performance logs; record measured_fps, cadence_elapsed_ms, cadence_intervals, capped p95/p99 work times, PSS and thermal state. Note long gaps and crashes separately. Repeat each scenario at least three times; test interrupted touch gestures, pause/resume, old saves and level transitions for each title. No device performance results are prefilled.

RC9.8.1: back up saves, install the new APK, then start SoC twice with the same game data and settings used for RC9.8. Verify main menu, new game and existing save loading. If a crash persists, export the complete logs. Optional missing dialog warnings may remain; report them along with any UI regressions.

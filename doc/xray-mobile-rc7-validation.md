# RC9.8 — Complete Trilogy Validation

**State: candidate, not validated release.** Record results for the same APK SHA256 and commit. Source checks are not device tests. Do not mark a row PASS without evidence. A failed or untested required row blocks stable release.

## Build gate
- [ ] Manually dispatch Android ARM64 APK on development/1.0.1-rc2-lua-registration.
- [ ] All prebuild source and host tests succeed; retain full logs.
- [ ] NDK/CMake/Gradle compile and link; verify APK structure, signature, badging, overlays and SHA256.
- [ ] Install on a device with backup saves; verify original game data is not bundled.
- [ ] Record build commit, APK hash, version, device model, Android, GPU/driver, backend, resolution, graphics preset and FPS cap.

## Required device matrix

| Test | SoC | CS | CoP |
|---|---|---|---|
| Fresh start / main menu | NOT RUN | NOT RUN | NOT RUN |
| Start new game twice | NOT RUN | NOT RUN | NOT RUN |
| Save, reload, restart | NOT RUN | NOT RUN | NOT RUN |
| Inventory, PDA, dialogue, controls | NOT RUN | NOT RUN | NOT RUN |
| Movement, physics, interactions, quests | NOT RUN | NOT RUN | NOT RUN |
| NPC navigation and A-Life | NOT RUN | NOT RUN | NOT RUN |
| Weather, lighting, foliage, UI | NOT RUN | NOT RUN | NOT RUN |
| Ambient sound, voice, music | NOT RUN | NOT RUN | NOT RUN |
| Level transition and return to menu | NOT RUN | NOT RUN | NOT RUN |
| Pause/resume, loss of focus | NOT RUN | NOT RUN | NOT RUN |
| Interrupted multitouch / lost pointer recovery | NOT RUN | NOT RUN | NOT RUN |
| Existing RC9.6 saves and level transitions | NOT RUN | NOT RUN | NOT RUN |
| Warm shader cache / cold cache | NOT RUN | NOT RUN | NOT RUN |
| 30-minute continuous session | NOT RUN | NOT RUN | NOT RUN |
| Manual Ultra Low selection and return | NOT RUN | NOT RUN | NOT RUN |
| FPS counter toggle, measured FPS, readability | NOT RUN | NOT RUN | NOT RUN |
| Optional Native Mobile Experience off/on, captions, menu sensitivity | NOT RUN | NOT RUN | NOT RUN |

Run the matrix on a representative ARM64/GLES device, then repeat important rows on distinct low-memory and GPU/driver configurations where available. Neither universal compatibility nor support for ARMv7/GLES2 is claimed.

## Performance evidence
Use identical game version, save, scene, resolution, preset, FPS limit and backend for baseline and candidate. Record cold and warm launch times, frame-time samples (median/p95 if available), FPS, PSS and memory after loading, after returning to menu and after the long session. Note overheating, thermal throttling, audio glitches, visual regressions and crashes. Record samples only if measured; do not infer FPS from theoretical reductions in GL calls or buffer sizes.

## Report
For each failing test: title, hardware/software, APK hash, steps, expected result, observed result, sanitized engine/logcat excerpts and screenshot if useful. Keep original saves backed up. No public release until explicit approval and critical failures are resolved.


RC9.8 cadence evidence: capture [perf] windows after warm-up; use total cadence_intervals / total cadence_elapsed_ms * 1000 for comparable measured FPS. Record p95/p99 work time and p95 cadence as capped window percentiles, not as whole-run percentiles. Investigate long gaps separately. Run three matching samples per title and configuration, and record PSS and thermal status where available. Host checks do not fill any device PASS cell.

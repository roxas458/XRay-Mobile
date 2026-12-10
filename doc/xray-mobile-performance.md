# Performance Update 0.9.0

Base 0.8.0: successful Android APK and 134 host checks.

The launcher offers independent frame-rate profiles using the existing native rs_fps_limit and rs_fps_limit_in_menu commands (range 30–501). The limits are requested ceilings, not performance guarantees; the inherited millisecond limiter is approximate, VSync and hardware can impose other limits. Keep current does not reset previously applied caps. Profiles apply on changed launcher selections, after the graphics preset; graphics quality and resolution remain independently selected. Fresh Android engine defaults are 60/30, desktop defaults unchanged. Existing configs/presets may override defaults. Use lower limits and lower resolution on constrained phones.

With diagnostics enabled, a foreground handler samples Java heap, native heap allocations, available system RAM, low-memory flag and Android thermal status every 30 seconds; thermal status requires Android 10+, -1 means unavailable. These are not total process RSS, GPU memory, actual device temperature or power measurements. No extra permissions, no background periodic logging after pause/destroy. No automatic thermal throttling or unsafe overrides.

Unchanged files previously selected for extraction are compared using two 8 KiB buffers, checked for cancellation, and not rewritten if identical; changed scripts/shaders still follow inherited replacement rules. This may reduce storage writes on repeat launches but does not cache archive data or guarantee reduced startup time. Native data loading/allocators unchanged.

Device acceptance: compare 30/45/60 targets at identical quality and resolution; track frame times, memory, thermal states and load duration across multiple runs; check background/foreground transitions and actual game logs for each title. 23 new host checks, expected 157 total; no hardware benchmarks yet.

## CI recovery

The first 0.9.0 attempt passed all 157 host checks and installed the Android toolchain, but Maven Central returned HTTP 429 before compilation. Gradle dependency caching is enabled using setup-java with Android Gradle files as the cache inputs. Build retries at most twice after 90/180 seconds, only when output reports a 429 rate limit. Other failures exit immediately. The first run may still have a cold cache; external rate limits cannot be guaranteed to disappear. No engine code is changed by this CI fix.

## RC9 stability baseline

RC9 begins engine stability work: nonblocking watchdog checkpoints, bounded work/cadence percentiles, invalid Android surface size guard, direct-touch generation invalidation on input focus changes, adjacent hover coalescing, drag start/drop guards, and redundant drag destination callback removal. Fast drops with stale destinations are cancelled rather than applied to the wrong list. No intentional change to graphics quality, FPS caps, A-Life budgets, physics, save format or Lua. Full Android/native compilation, actual FPS/RAM comparisons and device validation pending.

## RC9.1 — CPU scheduler

RC9.1 replaces unsafe task-ring publication with a fixed-capacity synchronized FIFO, corrects single-worker and zero-reported-core handling, protects the worker registry and atomic statistics, bounds work stealing to one pass, and uses generation-based worker wakeups. Android task waits help execute work and back off briefly when idle. Task completion uses acquire observation and captures parent before publishing completion. POSIX timed events normalize long timeouts. Core count and game simulation budgets are not reduced. The mutex queue trades some contention for correctness; full engine integration, shutdown stress and measured CPU/FPS impact remain pending.

## RC9.2 — GLES driver work

RC9.2 caches compressed texture capabilities, anisotropy limits and shader binary driver identity per initialized GLES context; invalidates on destruction, keeps fallback queries for other contexts, reuses immutable format translators and skips compression classification for uncompressed inputs. Shader cache file format, source/driver keys, DXT/ETC fallback and requested filtering stay unchanged. Buffer memory diagnostics use a restored copy-read binding instead of mutating the active VAO index binding, and staging maps reject overflow/out-of-range regions. Present rejects invalid framebuffer/surface state. No forced resolution, mip, shader or effect changes. Draw-call reduction and hardware-specific performance have not been measured. Full native/Android build and device validation pending.

## RC9.3 — Memory and resource lifetime

RC9.3 corrects Theora alpha writes to use zero-based row/stride indexing, validates paired alpha streams and decoder dimensions, makes invalid/truncated video headers and missing streams return failure rather than terminate the process, and avoids zero keyframe divisors and EOF decoding loops. GLES video scratch above 4 MiB is released at video unload; sequence texture handles and necessary-texture pointer storage are released at explicit teardown. Texture memory totals saturate rather than wrap. No active texture eviction, quality/mip reduction or arbitrary A-Life reader invalidation. Full engine/Android build, actual memory and video regression measurements pending.

## RC9.4 — A-Life and Lua

RC9.4 removes repeated A-Life registry searches, clears non-owning registry nodes directly while resetting the cursor, and promotes cached configuration readers by list splice without allocation or eviction. Online/offline debug diagnostics reuse resolved parent objects and avoid dereferencing a non-creature or missing parent. Lua startup requests move their owned names instead of duplicating them at dequeue or vector growth, retain LIFO ordering, and validate script time-budget conversion with elapsed-time accounting rather than an overflowing absolute deadline. Null script requests are rejected. No changes to A-Life update limits, switch distances, NPC logic, Lua GC settings or save format. Full native/Android build, gameplay compatibility and measured performance remain pending.

## RC9.5 — Physics stability

RC9.5 calculates bounded fixed-step plans before converting the step count to an integer, protects remainder and prediction calculations against invalid input and overflow, preserves the configured catch-up limit, and rejects invalid gravity. Motion rays and broad-phase boxes reject nonfinite geometry, contact effectors validate mass/velocity/force and clear temporary body pointers on all exits, and the existing island repair handles zero or overflowing quaternion norms. No intentional changes to default step, solver iterations, collision filters for valid geometry, or gameplay physics. Full native/Android build, ragdoll and collision regression tests and measured performance remain pending.

## RC9.6 — Save and loading stability

RC9.6 adds Android same-directory temporary saves with checked writes, flush, fsync and atomic replacement before updating VFS metadata. Old saves are not truncated on a failed write or rename; existing headers, compression and extensions remain unchanged. Rejects oversized serialized saves before compression and validates outer chunk lengths, required chunks, spawn name/GUID framing and object packet sizes/IDs before world unload (preview checks the first object only). Removes unnecessary per-object stack allocation during load. Structural validation is not full semantic validation; original startup fallback behavior and spawn/GUID compatibility rules remain. Directory power-loss durability, full engine/Android compilation and real save regressions remain pending.

## RC9.7–RC9.8 — Final performance candidate

RC9.7 releases virtual controls on lost tracked pointers and cancels rejected two-finger wheel dispatch. RC9.8 adds measured_fps, cadence_intervals and cadence_elapsed_ms to [perf] lines in frame_trace.log and Android logs. FPS is 1000 times intervals divided by elapsed milliseconds, including frame pacing; work_avg and work percentiles instead measure frame work before pacing. The first interval is counted only after a prior eligible frame. Partial windows are discarded when gameplay sampling is ineligible or gaps exceed 2000 ms; such gaps must be assessed separately from watchdog and loading logs, not hidden as performance gains. Values of 256 in capped percentiles mean 256 ms or greater. Compare matching scenes, presets, backends, FPS caps and device conditions; aggregate FPS by total intervals divided by total elapsed time, not an unweighted mean of windows. Host arithmetic checks are not a device benchmark. No full Android build or measured performance improvement is claimed.

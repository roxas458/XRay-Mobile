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

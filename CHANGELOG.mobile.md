# XRay-Mobile changelog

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

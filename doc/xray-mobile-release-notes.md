# XRay-Mobile 1.0.1 RC3 — Object Factory & A-Life Startup Fix

Unofficial native Android development fork of Eternal-Entropia/openxray-android, based on OpenXRay; credit to the upstream developers. Not affiliated with GSC Game World.

RC2 device logs report duplicate MAIN_MNU during script-engine restart when starting a new SoC game. RC3 defers the compatibility fallback until after configured Lua registrators and before exporting class IDs. Duplicate-class assertions remain enabled. The fix is not yet validated on a device. Android APK builds are manual-only on the development branch. APK publication occurs only after successful CI. ARM64, Android 7+, GLES 3+. Debug-signed test release; signature may differ from earlier CI builds. Back up saves before installing; do not uninstall without verified backups. Original game archives not included. Other RC1 features remain experimental; no claim of stable campaign support.

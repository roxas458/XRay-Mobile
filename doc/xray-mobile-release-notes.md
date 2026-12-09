# XRay-Mobile 1.0.1 RC2 — Black Screen & Lua Registration

Unofficial native Android development fork of Eternal-Entropia/openxray-android, based on OpenXRay; credit to the upstream developers. Not affiliated with GSC Game World.

RC1 physical-device logs from Shadow of Chernobyl show successful asset preparation, archive mounting and shader compilation, followed by a luabind duplicate-class assertion during native export. RC2 deduplicates identical registrar callbacks, guards completed VM export and avoids mutation of the hash map being iterated during sorting. On Android each registrar's source and the actual conflicting Lua names and C++ type are logged. The luabind assertion remains enabled. The logs do not establish which class was duplicated or whether identical callbacks caused this particular crash. Retest on the same device with the same game files and report fresh logs.

9 new host checks (242 expected total). APK publication occurs only after successful CI. ARM64, Android 7+, GLES 3+. Debug-signed test release; signature may differ from earlier CI builds. Back up saves before installing; do not uninstall without verified backups. Original game archives not included. Other RC1 features remain experimental; no claim of stable campaign support.

# Android Runtime 0.2.0

Base: Foundation commit c3e346aadef2f823de4e84406e2b0b3f9150bdb9.

0.1.0 CI: all five APK verifier tests and recursive submodules passed, but sdkmanager was not found. The native compiler did not run. The updated Android workflow explicitly installs SDK command-line tools.

## Runtime behavior

- Launch is blocked if storage permission, readable/writable directory or readable nonempty archives are missing. This is a basic check, not an archive integrity or game version validator.
- The worker serializes game data preparation, stops after cancellation, and reports preparation failures without allowing the native thread to start. Existing SDL lifecycle handling is preserved.
- Extracted overlay files and fsgame.ltx use Android AtomicFile, and errors propagate to the start gate. Other inherited config writes and retirement logic are unchanged.
- Verify scripts from the selected mode's actual bundled assets. In the baseline Clear Sky ships _g.script, not the previously hardcoded xrs_dyn_music.script and xr_s.script.
- Application ID, JNI, renderer, native libraries and storage layout unchanged.

## Validation

Host: `bash scripts/test_mobile_runtime.sh` (six cases); `python3 -m unittest discover -s scripts -p test_verify_mobile_apk.py -v` (five cases).

Device: try missing permissions, missing archives, zero-byte archive, valid files, interrupted preparation, return to launcher, relaunch, and each trilogy mode. Confirm that failed preparation never releases the native-start gate. Check logs and saves; avoid testing on the only copy of user data. Native build, package inspection and physical device tests must be confirmed separately.

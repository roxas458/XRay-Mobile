# Engine & Gameplay Compatibility 0.10.0

Base 0.9.0 built successfully; 157 host checks. Existing trilogy launcher remains.

Native save existence and preview use the same extension as CALifeStorageManager: .sav in SoC/CS, .scop in CoP. Files with another extension are not silently converted or selected. Header validation requires a compressed payload beyond the 12-byte header, the existing marker and minimum version, a nonzero declared decompressed size, and a 512 MiB Android upper limit to reject extreme allocations. This chosen policy is not a measured retail maximum; very large mod saves may need separate support. Desktop does not use this cap.

The new checked LZO decoder uses lzo1x_decompress_safe and requires exact output length. The loader decodes before unloading/reloading the simulation. Invalid streams close and restore previous save-name state; preview buffers use scoped cleanup. The ordinary RTC decoder is unchanged. This does not guarantee safe handling of every validly compressed but malformed internal chunk; deeper parsing, caller behavior, archive compatibility and actual gameplay need device tests. No save files are modified by this patch.

13 new host C++ header-policy checks (not a desktop game build). CI still compiles only Android ARM64. Test real saves and new games from all three titles, wrong-extension duplicates, truncated and damaged files, reload after an unsuccessful load, repeated previews and level transitions. No real device results yet.

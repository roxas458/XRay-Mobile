# XRay-Mobile — 0.10.0 Engine & Gameplay Compatibility

Unofficial Android development fork of [Eternal-Entropia/openxray-android](https://github.com/Eternal-Entropia/openxray-android), based on OpenXRay. The Android port is credited to Eternal Entropia and lesad710; see the original README below and both license files.

**Development alpha:** the launcher exposes all three games, but successful compilation, installation and gameplay of this fork have not yet been verified. See [Foundation build and validation guide](doc/xray-mobile-foundation.md) and [Android Runtime validation notes](doc/xray-mobile-runtime.md).

The mobile application version is independent of the upstream engine version. Original PC game files must come from a lawful copy and are not supplied as part of this project.

---

<div align="center">
  <p>
    <a href="https://github.com/OpenXRay">
      <img src="misc/media/OpenXRayCover.png" alt="Open for everyone" />
    </a>
  </p>
</div>

<h1 align="center">
  OpenXRay
</h1>

This rep is alpha for openxray port on android with support soc, cs, cop

Install: each game lives in its own subfolder:
- /storage/emulated/0/OpenXRay/soc <- gamedata.db of Shadow of Chernobyl
- /storage/emulated/0/OpenXRay/cs  <- all gamedata and .db of Clear Sky
- /storage/emulated/0/OpenXRay/cop <- all gamedata and .db of Call of Pripyat

Select the game mode in the launcher and press start. The res/ overlay
(gamedata, shaders, configs, fsgame.ltx) is packed inside the APK and copied
automatically into the mode subfolder — manual copying is not needed.

another forks of this port:

1) lesad710 telegram channel about openxray-android fork: https://t.me/st_mobile_port

2) https://stalker-mobile.ru/ Warning: There are donations in this fork

thanks: https://github.com/TmLev/xray-16/tree/refs/heads/tmlev/shadow-of-chernobyl

The author is not affiliated with GSC Game world. license use MIT

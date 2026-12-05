# Touch Controls 0.4.0

Base 0.3.0: successful Android ARM64 build at 2e87b41a5aab4e4d2b997448d05c2f3ac5493858. No PC workflows are active in the development branch.

The touch overlay preserves the inherited SDL input mapping. Joystick dead zone has a 25% narrower release threshold to reduce repeated transitions near the edge; size and dead zone are adjustable in the editor. Camera deltas are normalized to 720px display height and accumulated across fractional movement. This changes feel on devices with other resolutions; check sensitivity. Controls are clamped within bounds. Mouse button state transitions are sent only when the aggregate touch state changes. Focus/pause/resize clears touch-owned input. Touch is gated on SDL thread creation, not proof the game world is fully loaded.

Select SoC, CS or CoP in the launcher before opening the layout editor. Save stores a separate profile. Previous shared layout is used as fallback until a mode is saved; reset then Save restores defaults for the selected mode. Existing global opacity, scale and sensitivity remain shared. Gyroscope and new physical gamepad mapping are not part of this commit.

Host tests: bash scripts/test_mobile_touch.sh (17 checks) and previous suites (25). Device checks: multitouch movement/look, button sharing, pause/resume, cancel gestures, rotation/resize, game-specific profile persistence, editor size/deadzone, fractional camera movement, menu navigation. No real device tests performed.

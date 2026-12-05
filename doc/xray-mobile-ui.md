# Mobile Interface 0.8.0

Base 0.7.0: successful Android APK and 111 host checks. This is a shared Android overlay improvement, not a rewrite of the native UI resources.

Normal Start starts in menu mode; New Game starts in gameplay mode. The always-visible MENU/PLAY chip toggles explicitly, without guessing native game state. In menu mode, gameplay controls are hidden and the lower row provides BACK (Esc), INV (I), PDA (P), ALT (right mouse) and SELECT (left mouse). Drag on the free area to move the existing game cursor; a brief tap without a drag clicks at the current cursor position, not at the touched coordinate. Hold SELECT with a second finger to drag while moving the cursor. Switch back to PLAY for gameplay. The toggle owns its gesture and releases old touch inputs before rebuilding controls; it may overlap a custom layout, in which case the toggle has priority. The mode is not automatically synchronized with menus/dialogs, and native button mapping depends on game settings.

Cutout insets are applied when Android dispatches them, on API 28+, with proportional coordinates in the safe area. Native HUD/menus are not resized. Label fitting and shadows affect only Android overlay text. Original inventory, PDA, dialog layout and fonts remain unchanged. No promise of absolute screen tap, native aspect-ratio correction or full UI compatibility until device tests.

Device acceptance: check both launch modes, toggle with active touches, menu cursor and click, hold Select plus drag, pause/resume, back/inventory/PDA, cutouts, 16:9/20:9 and tablets, all three games. Host tests exercise geometry and gesture policy (23 new; expected 134 total), not Android SDL integration. Only Android ARM64 CI is active.

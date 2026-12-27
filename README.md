# Minimalist Watch Face — Galaxy Watch 6 Classic

A dead-simple, AMOLED-friendly watch face for the Galaxy Watch 6 Classic (Wear OS 4):

- Pure black background (`#000000`) — blacks are truly off on AMOLED
- Thin white hour and minute hands
- Subtle gray second hand so it never competes for attention
- 60 tick marks; 5-minute ticks slightly longer and brighter
- Bottom complication strip: **date** (left), **steps** (center), **battery** (right)
- Center pin dot
- Golden **phoenix** emblem at bottom center — its fire ashes fly when you rotate the watch's **physical rotating bezel**
- Wear OS **tile** (swipe from the face): date, steps, battery in a single glanceable screen

## Files

| File | Purpose |
|------|---------|
| `preview.html` | Open in any browser to see the design instantly. Drag/press arrow keys to simulate bezel rotation and watch the phoenix ashes fly. |
| `watchface/watchface.xml` | Samsung Watch Face Format (WFF) source — import into Watch Face Studio. |
| `watchface/res/images/*.svg` | Hand / pin / background / phoenix graphics referenced by the WFF. |
| `tiles/` | Wear OS tile service (ProtoLayout) — companion glanceable screen. |

## Try it now

Open `preview.html` in a browser. It draws the face with JavaScript (`requestAnimationFrame`, smooth second hand) at 452×452 (the 47 mm Classic resolution); it scales down gracefully for the 43 mm.

**Phoenix + bezel (preview only):**
- Press **← / → arrow keys**, or **drag left/right** on the face, to simulate rotating the Galaxy Watch 6 Classic's physical rotating bezel.
- Each bezel "click" makes the phoenix emit a burst of fire ashes that fly outward and drift down with gravity.
- A gold bezel ring flashes around the face edge to confirm the rotation.

Steps and battery in the preview are static placeholders. When built and installed on the watch, bind the three complication slots to Wear OS system data providers:

- `date`   → DATE (SHORT_TEXT)
- `steps`  → STEP_COUNT (SHORT_TEXT / RANGED_VALUE / GOAL_PROGRESS)
- `battery` → BATTERY_LEVEL (RANGED_VALUE / SHORT_TEXT)

## Install on the watch (Watch Face Studio)

1. Install [Watch Face Studio](https://developer.android.com/watch/studio) (Windows or macOS).
2. File → Open → choose the `watchface/` folder, or recreate it in WFS:
   - Canvas: 452×452 (47 mm) or 396×396 (43 mm)
   - Background: black image/layer
   - Phoenix: static layer at bottom center, zIndex above background, below hands (`res/images/phoenix.svg`)
   - Hour hand: rotating layer, pivot at center, value type `HOUR_12`
   - Minute hand: rotating layer, pivot at center, value type `MINUTE`
   - Second hand: rotating layer, pivot at center, value type `SECOND`
   - Center pin: small white circle on top (zIndex above hands)
   - Complication slots: bottom-left / bottom-center / bottom-right (zIndex above everything)
3. Build → Export APK.
4. On the watch: Settings → About watch → Software info → tap the build number 7× to unlock Developer options → enable **adb debugging** and **Debug over Wi-Fi**.
5. Note the watch's IP address, then on your PC:

   ```bash
   adb connect <watch-ip>
   adb install -r <path-to-exported-apk>
   ```

The face will appear in your watch's watch-face list (long-press the current face → +).

## Rotating bezel → phoenix ashes (on-device)

The Galaxy Watch 6 Classic's physical rotating bezel generates `KEYCODE_ROTATE_UP` / `KEYCODE_ROTATE_DOWN` key events. In the watch-face app (Android/Kotlin), override `onKeyDown`/`onKeyUp` in your `WatchFaceService.Engine`, detect those key codes, and trigger the ash particle burst from the phoenix's position. In the browser preview, arrow keys and drag stand in for the bezel.

## Wear OS tile

The `tiles/` directory is a companion tile you swipe to from the watch face (Tiles carousel). It shows the same three values — date, steps, battery — in a single glanceable ProtoLayout column:

- `tiles/AndroidManifest.xml` — declares the `TileService` with `BIND_TILE_PROVIDER`
- `tiles/res/xml/tile_layout.xml` — ProtoLayout column with date / steps / battery text
- `tiles/src/main/java/.../MinimalistTileService.kt` — provides the tile data and layout

Build it as a Wear OS module (Gradle, ProtoLayout library) alongside the watch-face APK. On the watch, swipe left/right on the face to reach the tile; long-press a tile to add/remove it from the carousel.

## Design notes

- Round face only (the Classic is round).
- 47 mm: 452×452 px; 43 mm: 396×396 px — center point is half of either.
- Keep it black: avoid dark gray backgrounds on AMOLED, they waste battery and look washed-out next to true black.
- Complication text is deliberately muted (60% opacity) so it never competes with the hands.
- Phoenix is gold/amber (`#ffb300`, `#ff8c00`) so it glows against black without overwhelming the face.

## References

- [Wear OS complications — Android Developers](https://developer.android.com/training/wearables/wff/complications)
- [Wear OS tiles — Android Developers](https://developer.android.com/training/wearables/tiles)
- [Common tile layouts — Android Developers](https://developer.android.com/design/ui/wear/guides/foundations/common-layouts/tiles)
- [Build custom complications for Galaxy Watch — Samsung Developer](https://developer.samsung.com/sdp/blog/en/2025/09/09/build-custom-complications-for-galaxy-watch)

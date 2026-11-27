# MKS TinyBee DIY High-Speed 3D Printer — Verified Calibration & Geometry Reference

**Board:** MKS TinyBee V1.0 (`BOARD_MKS_TINYBEE`, ESP32 8MB Flash)  
**Firmware:** Marlin `bugfix-2.1.x` (`Marlin/Configuration.h`, `Marlin/Configuration_adv.h`)  
**WebUI:** `firmware/webUI/index.html` (`index.html.gz` on SPIFFS, live at `http://192.168.0.102/`)

---

## 1. Verified Homing & Axis Directions (DO NOT FLIP!)

- **X Axis (`X_HOME_DIR 1`, `INVERT_X_DIR true`, `X_MAX_ENDSTOP_HIT_STATE LOW`):**
  - Limit switch is on the **RIGHT**.
  - `G28 X` homes **RIGHT**.
  - `X+` moves nozzle **RIGHT**; `X-` moves nozzle **LEFT**.
  - Physical X rail max travel: **240 mm**.
- **Y Axis (`Y_HOME_DIR 1`, `INVERT_Y_DIR true`, `Y_MAX_ENDSTOP_HIT_STATE LOW`):**
  - Limit switch is at the **REAR** (behind the bed).
  - `G28 Y` homes **REAR** (moving opposite crashes into the Y motor!).
  - **NEVER invert `Y_HOME_DIR` or `INVERT_Y_DIR`!**
  - Physical Y bed max travel: **250 mm**.
- **Z Axis (`Z_HOME_DIR -1`, `Z_MIN_PROBE_USES_Z_MIN_ENDSTOP_PIN`):**
  - Uses BLTouch on `Z_STOP_PIN` (`GPIO 22`), servo on `SERVO0_PIN` (`GPIO 2`).
  - `BLTOUCH_HS_MODE false` (required so probe retracts cleanly; never enable `BLTOUCH_FORCE_SW_MODE`).

---

## 2. Print Bed Geometry & Verified Live Offsets (`M503`)

- **Print Bed Size:** `200 × 200 mm` (`X_BED_SIZE 200`, `Y_BED_SIZE 200`, `Z_MAX_POS 200`)
- **Firmware Travel Bounds:** `X_MAX_POS 228`, `Y_MAX_POS 232`
- **Verified Home Offset (`M206`):**
  ```gcode
  M206 X0.00 Y0.00 Z0.00
  ```
  - Effective switch coordinates after `G28`: `X = 228.00` (within 240 mm rail), `Y = 232.00` (within 250 mm travel).
  - Post-homing center (`XY_AFTER_HOMING { 100, 100 }`): nozzle rests at exact **`100 mm` from right edge, `100 mm` from front edge**, and `G29` probes symmetrically (`X=15..185`).
- **Verified BLTouch Probe Offset (`M851`):**
  - Physical mounting: BLTouch pin is **28 mm LEFT** of nozzle and **30 mm IN FRONT** of nozzle.
  ```gcode
  M851 X-28.00 Y30.00 Z-3.20
  ```
- **Restore All Verified EEPROM Settings (if EEPROM is ever reset):**
  ```gcode
  M92 X80.00 Y80.00 Z400.00 E94.69
  M203 X350.00 Y350.00 Z8.00 E50.00
  M201 X3500.00 Y3000.00 Z100.00 E5000.00
  M204 P2500.00 R2500.00 T3000.00
  M205 J0.015
  M206 X0.00 Y0.00 Z0.00
  M851 X-28.00 Y30.00 Z-3.20
  M301 P18.96 I1.29 D69.65
  M304 P30.64 I2.77 D225.95
  M593 X F40.00 D0.15
  M593 Y F40.00 D0.15
  M500
  ```

---

## 3. Pending Notes for Next Firmware Upload (`Configuration.h`)

- **Why `G29` leaves extra empty space on the RIGHT side right now (`probe.h:262`):**
  - Compiled `X_MAX_POS` is currently `210`, while true physical X endstop is at `228` (`210 + M206 X18`).
  - `probe.max_x()` clamps BLTouch right bound to `_MIN(X_BED_SIZE - PROBING_MARGIN, X_MAX_POS + M851_X)` = `_MIN(185, 210 - 28)` = `182 mm` (and soft endstop clamps nozzle at `210` instead of `228`).
  - **Fix for next compile/upload:** Bake `X_MAX_POS 228` and `Y_MAX_POS 232` directly into `Configuration.h` (with `M206 X0 Y0 Z0`), and tune `PROBING_MARGIN_LEFT` / `PROBING_MARGIN_RIGHT` (e.g. `PROBING_MARGIN 15` or `PROBING_MARGIN_RIGHT 10` since BLTouch can physically reach up to `228 - 28 = 200 mm`) so `G29` covers the full right side symmetrically without hugging only the left side.
- **FIXED IN SOURCE (`menu_probe_offset.cpp`):** Marlin's `Probe Offset Wizard` previously jumped to `(72, 130)` (28 mm left, 30 mm forward) after `G28` because `XY_AFTER_HOMING { 100, 100 }` already centered the nozzle and `wizard_move_screen()` added `probe.offset_xy` (`-28, +30`) a second time. Patched `menu_probe_offset.cpp` so next compile keeps it at `(100, 100)`.



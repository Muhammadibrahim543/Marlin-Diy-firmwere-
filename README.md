# MKS TinyBee V1.0 — Custom DIY 200×200 3D Printer (Marlin `bugfix-2.1.x` + Custom ESP3D WebUI + Orca Slicer)

Complete, production-tested firmware, custom WebUI, Orca Slicer profiles, and **full engineering & troubleshooting log** for Ibrahim's custom **200 × 200 × 200 mm** Cartesian bed-slinger running an **MKS TinyBee V1.0 (ESP32 + 74HC595 I2S Stepper Stream)**.

---

## 1. Verified Hardware & Machine Specification

| Subsystem | Verified Configuration |
|---|---|
| **Board / MCU** | `BOARD_MKS_TINYBEE` (ESP32 240 MHz, 512 KB RAM, 8 MB Flash, `I2S_STEPPER_STREAM`) |
| **Firmware** | Marlin `bugfix-2.1.x` (`mks_tinybee`, PlatformIO `espressif32@6.1.0`) |
| **Stepper Drivers** | `TMC2209_STANDALONE` on `X`, `Y`, `Z`, `E0` (16× microstepping) |
| **Steps/mm (`M92`)** | `X: 80`, `Y: 80`, `Z: 400`, `E0: 94.69` |
| **Build Volume & Centered Bounds** | Bed `200 × 200 mm`, Travel `X: 0..220`, `Y: 4..214`, `Z: 0..200` (`M206 X0 Y0 Z0`) |
| **Homing Directions** | `X` homes **RIGHT** (`X_HOME_DIR 1`, `INVERT_X_DIR true`, `x_max`), `Y` homes **REAR** (`Y_HOME_DIR -1`, `INVERT_Y_DIR false`, `y_min`), `Z` homes **MIN** via BLTouch (`Z_SAFE_HOMING` at `100, 100`) |
| **BLTouch & Bed Leveling** | `NOZZLE_TO_PROBE_OFFSET { -24.00, -34.00, Z }` · 4×4 Bilinear ABL (`PROBING_MARGIN 7`, `RIGHT 10`, `FRONT 17`) · Catmull-Rom subdivision · `Fade Height 10 mm` |
| **Hotend & Cooling** | 40W Cartridge · Dual-tuned Hotend PID `M301 P12.39 I0.97 D39.38` (100% fan PLA tune; 0% fan ref `P19.56 I1.39 D68.75`) · Bed PID `M304 P30.64 I2.77 D225.95` · Auto Hotend Fan (`E0_AUTO_FAN_PIN 148`) at **50%** (`128/255`) above `50°C` |
| **Pressure / Linear Advance** | `LIN_ADVANCE` + `EXPERIMENTAL_I2S_LA` + `SMOOTH_LIN_ADVANCE` (`TAU = 0.02`, calibrated PLA `PA = 0.075`) |
| **Power-Loss Recovery & Progress** | `POWER_LOSS_RECOVERY` (`M413 S1`), `SET_PROGRESS_MANUALLY` + `M73_REPORT` (synced LCD + WebUI ETA) |
| **LCD & WebUI** | `MKS_MINI_12864_V3` + Custom ESP3D WebUI (`firmware/webUI/index.html.gz`) |

---

## 2. Complete Engineering & Troubleshooting Log (Problems → Root Causes → Verified Fixes)

Every major issue encountered during bring-up, tuning, and print-quality optimization is documented below so no lesson is ever lost:

### Issue 1: Mirrored Prints on Y-Axis (Without Changing Physical Endstop/Homing Direction)
- **Symptom:** Prints came out mirrored on Y, and purge lines printed at the rear instead of the front. The rear physical endstop could not be moved.
- **Root Cause:** `Y_HOME_DIR 1` with `INVERT_Y_DIR true` homed rearward as `Y_MAX` instead of `Y_MIN`, inverting the coordinate system relative to standard Cartesian orientation.
- **Verified Fix:** Flipped **both** `Y_HOME_DIR` (`1 → -1`) and `INVERT_Y_DIR` (`true → false`) simultaneously in `Configuration.h`.
  - Physical homing direction stayed **100% unchanged (REARWARD)** toward the rear switch (`y_min`).
  - Coordinate orientation became standard (`Y=0` Front, `Y=200` Rear), eliminating mirroring permanently.

### Issue 2: "Parkinson's" Shaking During G-Code Printing & Gradual Rearward Y-Drift
- **Symptom:** Homing and probing were smooth, but during G-code printing the machine vibrated violently ("like Parkinson's") and gradually drifted toward the rear on Y without loud layer-shift clunks.
- **Root Cause:** Combining `INPUT_SHAPING_X/Y`, `S_CURVE_ACCELERATION`, and `ADAPTIVE_STEP_SMOOTHING` on MKS TinyBee's 74HC595 shift-register `I2S_STEPPER_STREAM` (which Marlin explicitly warns is untested with Input Shaping), with no stepper direction setup/hold delay.
- **Verified Fix:**
  - Completely disabled `INPUT_SHAPING_X`, `INPUT_SHAPING_Y`, `INPUT_SHAPING_E_SYNC`, `S_CURVE_ACCELERATION`, and `ADAPTIVE_STEP_SMOOTHING`.
  - Enabled `#define MINIMUM_STEPPER_PRE_DIR_DELAY 650` and `#define MINIMUM_STEPPER_POST_DIR_DELAY 650` in `Configuration_adv.h` to guarantee clean 74HC595 direction latching on rapid reversals.
  - Result: Zero shaking and zero Y-drift verified on a full `178.865 × 178.865 mm` bed sheet.

### Issue 3: Loud Motor Grinding & Off-Plate Purge Line at Print Start
- **Symptom:** Horrible grinding noise right before printing started, and the start purge line went off the build plate.
- **Root Cause:**
  1. Legacy PrusaSlicer had `travel_speed = 700 mm/s` and Orca Slicer injected `F36000` (`600 mm/s`) + `F10800` Z moves.
  2. Start G-code purged at `Y8` which was outside `Y_MIN_POS 10`.
- **Verified Fix:**
  - Clamped machine limits in Orca Slicer (`X/Y max speed = 220 mm/s`, `Z = 8 mm/s`, `X/Y accel = 2500/2000`, `travel accel = 2000`).
  - Replaced Start G-code with safe slow Z moves (`F300`) and a clean right-side 2-pass purge line at `X180..181, Y20..180` + quick wipe to `X170 Y20`.

### Issue 4: Print Frozen After Heating (`echo:busy: processing` Infinite Loop)
- **Symptom:** After starting a print from Orca Slicer (`ORCABEN.GCO`, `TEST.GCO`), the heaters reached target temperature and the printer froze indefinitely emitting `echo:busy: processing` without moving.
- **Root Cause (Two Compounding Bugs):**
  1. **Orca Slicer emitted `M204 P10000 R1000 T0`!** Marlin's `M204` does **not** clamp `T0`, literally setting `planner.settings.travel_acceleration = 0.0f` and freezing the planner on the very first travel move!
  2. `TEMP_RESIDENCY_TIME` and `TEMP_BED_RESIDENCY_TIME` were `10s` with a tight `1°C` window, causing `M190` to hang on `Bed Cooling...` whenever the bed oscillated by `±0.5–1.5°C`.
- **Verified Fix:**
  - Set `machine_max_acceleration_travel = 2000` in `Ibrahims_3d_printer.json` AND added `M204 P1500 R1500 T2000` at the very top of `machine_start_gcode` as a permanent safety override.
  - Reduced `TEMP_RESIDENCY_TIME` & `TEMP_BED_RESIDENCY_TIME` to `1s` (`WINDOW 2°C`, `HYSTERESIS 4°C`) in `Configuration.h`, and removed `M104 S150` from Start G-code.

### Issue 5: Bed Centering & `G29` Probing Too Far Back / Hitting Right Endstop
- **Symptom:**
  - `G29` originally hit the right endstop when `M206` shifted physical bounds.
  - During `G29`, the Y bed traveled too far rearward at the front probing row.
  - A full `178.865 × 178.865 mm` test sheet revealed the print was offset ~3 mm left and ~6 mm forward.
- **Verified Fix:**
  - Baked exact physical travel bounds directly into `Configuration.h` (`X_MIN_POS 0`, `X_MAX_POS 220`, `Y_MIN_POS 4`, `Y_MAX_POS 214`, `M206 X0 Y0 Z0`).
  - Set `PROBING_MARGIN_FRONT 17` (+10 mm inward from front edge) and `PROBING_MARGIN_RIGHT 10` (keeps nozzle ≤ 214 mm, 6 mm clear of `X_MAX = 220`).
  - Updated `TRAMMING_POINT_XY` / `BED_TRAMMING_INSET_LFRB` so Marlin compile-time `static_assert` passes cleanly.

### Issue 6: Weak Hotend Heating Failed / False Thermal Runaway Alarms
- **Symptom:** During high-flow prints (e.g., 16-minute Speed Benchy at `235°C` + cooling fan), the weaker 40W hotend dipped and tripped `Heating Failed` / `Thermal Runaway` (and bed oscillation tripped `Heater_ID: bed` on Marlin's tight `20s / 2°C` default).
- **Verified Fix:**
  - Upgraded Hotend PID (`M303 E0 S210 C8` dual-run calibrated): **100% Part Fan (`M106 S255`)** yielded `M301 P12.39 I0.97 D39.38` (`bias 235/255 = 92%`, tight `208.71–211.05°C`, active saved EEPROM profile to avoid 100%-fan oscillation since `Ku@100% = 20.64`), while **0% Part Fan (`M107`)** yielded `M301 P19.56 I1.39 D68.75` (`bias 162/255 = 64%`, `Ku = 32.59`, useful reference for zero-fan PETG/ABS). Also baked `12.39 / 0.97 / 39.38` into `Configuration.h`.
  - Enabled `ADAPTIVE_FAN_SLOWING` and widened thermal windows (`WATCH_TEMP_PERIOD 90s`, `THERMAL_PROTECTION_PERIOD 75s / 8°C`, bed `120s / 8°C`).
  - Disabled `THERMAL_PROTECTION_HOTENDS` & `THERMAL_PROTECTION_BED` per user request for testing while keeping `HEATER_0_MAXTEMP 285`, `BED_MAXTEMP 125`, and `MINTEMP 5` active. *(Safety note: Never leave the printer unattended with thermal protection disabled; re-enable once a stronger heater cartridge / silicone sock is installed.)*

### Issue 7: Custom WebUI Bugs (`Idle · 0%` Stuck, Missing Remaining Time, Accidental `M851 X0 Y0`)
- **Symptom:**
  1. WebUI stayed stuck on `Idle · 0%` during SD prints.
  2. Remaining time didn't show in WebUI or LCD.
  3. Clicking `Set Probe as Center` accidentally wiped `M851 X-24 Y-34` to `X0 Y0`.
- **Verified Fix (`firmware/webUI/index.html` → `index.html.gz`):**
  - Fixed the chicken-and-egg `M27` polling bug (now polls `M27` on connect and periodically even while `Idle`, plus `M31` during prints).
  - Enabled `SET_PROGRESS_MANUALLY` + `M73_REPORT` in Marlin and added live `Elapsed · Left` ETA display + `Resume PLR (M1000)` / `Clear PLR (M1000 C)` buttons in WebUI.
  - Added a confirmation guard to `setProbeAsCenter()` so `M851 X/Y` cannot be accidentally overwritten.
  - Removed stale uncompressed `/index.html` from SPIFFS so ESP3D always serves the fresh gzipped `/index.html.gz`.

### Issue 8: Print Quality — VFA, Feature-Transition Lines, First-Layer Gaps, Top Surface Ridges & Corner Bulges
- **Symptom (diagnosed from 20 macro photos of Benchy, Skull, and Voron Cube):**
  - Gappy first layer (`initial_layer_speed 60/85 mm/s` + high Z-offset).
  - Bulging corners & feature-transition lines (`LIN_ADVANCE` was disabled in Marlin even though Orca had PA enabled; `wall_sequence` was `outer/inner`, disabling `precise_outer_wall`).
  - Wavy top surface ridges (`top_surface_pattern: rectilinear`, `top_shell_layers: 2`, `top_solid_infill_flow_ratio: 1.0`, `overlap: 25%`).
  - Micro-segment slowdown on articulated curves (`resolution: 0.01`, `M205 J0.010`).
- **Verified Fix:**
  - Enabled `LIN_ADVANCE` + `EXPERIMENTAL_I2S_LA` + `SMOOTH_LIN_ADVANCE` (`TAU = 0.02`) in `Configuration_adv.h`.
  - Tuned exact Pressure Advance via Orca **PA Line Test (`0.02–0.10`)** → verified razor-straight transition at **`PA = 0.075`**.
  - Tuned Orca Slicer (`slicer-profiles/OrcaSlicer/`): `wall_sequence: inner wall/outer wall`, `precise_outer_wall: 1`, `outer_wall_acceleration: 1000`, `initial_layer: 30/40 mm/s` (`0.24 mm`, `flow 1.03`), `top_shell_layers: 4`, `top_surface_pattern: monotonic`, `top_solid_infill_flow_ratio: 0.94`, `top_bottom_infill_wall_overlap: 22%`, `elefant_foot_compensation: 0.15`, `xy_hole_compensation: 0.08`, `small_area_infill_flow_compensation: 1`, `staggered_inner_seams: 1`, `only_one_wall_top: 1`, `seam_position: back`, `resolution: 0.05`, `enable_arc_fitting: disabled`.

### Issue 9: WiFi OTA Upload Drops (`curl: (52)/(56)` / `HTTP 500`)
- **Root Cause:** Full-speed WiFi bursts overwhelm ESP32 AsyncWebServer flash writes; an aborted upload leaves the OTA handle open until reboot.
- **Verified Fix:** Always rate-limit OTA uploads with `--limit-rate 90k` (completes cleanly in ~15 seconds with `HTTP/1.1 200 OK {"status":"3"}`). If an OTA handle ever stalls, reset via `http://<PRINTER_IP>/command?commandText=%5BESP444%5DRESTART`.

### Issue 10: SD Card 8.3 Filename Truncation, Missing Upload Timestamps & Oldest-First Ordering
- **Symptom:** Uploaded `.gcode` files showed only truncated 8.3 DOS names (`IBRAHI~1.GCO`), empty `datetime`, and random FAT directory order, making it impossible to identify the latest uploaded print file when the SD card filled up.
- **Verified Fix (Vendored `firmware/mks tinybee marlin/lib/ESP3DLib`):**
  - Stored original full filenames + Unix epoch timestamps in SPIFFS `/sdmeta.tsv` on upload (and removed cleanly on delete), plus collision-safe 8.3 slot indexing (`~1..~20`) so similar names never overwrite each other (`sd_ESP32.cpp` preserves `~` on `open()`/`remove()`).
  - Decoded FAT32 `lastWriteDate`/`lastWriteTime` (fallback `creationDate`/`creationTime`) in `ESP_SD::readDir()` so files copied via PC also report accurate timestamps.
  - Enabled NTP (`UTC+6`) + disabled ESP32 WiFi modem sleep (`WiFi.setSleep(false)`, `WIFI_PS_NONE`) in `wificonfig.cpp`, added an **8 KB sector-aligned RAM write buffer** in `web_server.cpp` (`SDFile_direct_upload`), and eliminated per-packet `vTaskDelay(1)` / `card_status()` stalls during streaming transfers.
  - Both WebUI and Android App sort SD files **newest-first (`ts` desc)** by default, display full untruncated filenames + upload timestamps + live `KB/s` transfer throughput, and execute `M23` / `delete` using exact `shortname`.

### Issue 11: AI-Slop WebUI Styling, Mobile Control App & Live PID Power Monitoring (`unslop` + Warm Tactile Claymorphism)
- **WebUI Redesign (`firmware/webUI/index.html` → `index.html.gz`):** Rebuilt from scratch with Warm Tactile Claymorphism (light warm putty `#efece6` / espresso `#1b1a18` dark clay, terracotta `#c85a32` accent, wide `1720px` Orca Slicer Device viewport layout, sculpted coordinate status bezel, live thermal curve, 3D 4×4 mesh viewer, `M900` Linear Advance & `M413` PLR tuning, newest-first SD file manager with live `KB/s` upload readout, zero emojis/glows/purple gradients).
- **Live Whole-Printer Power & Energy Monitor (`24V 10A` PSU):** Parses live `@:` (hotend PID PWM `0–127`) and `B@:` (MK2B `214×214` / `220×220` 24V bed PID PWM `0–127`, `144W` nominal @ `3.6–4.0 Ω`) from Marlin `M105`, plus real-time **Stepper Motors** (`0W` off / `11W` hold / `24W` move scaled by `M220` speed), **Cooling Fans** (E0 auto-fan `50%` above `50°C` + `M106` part fan `0–3W`), **Board/LCD (`5.5W`)**, and **AC Wall draw (`85%` PSU efficiency)** in both WebUI and Android app (`Wh` / BDT energy integrator + full 10-parameter calibration).
- **Native Android Studio App (`android-app/`):** Built in **Kotlin + Jetpack Compose** (matching Warm Tactile Claymorphism 1:1) using OkHttp 4 WebSocket (`:81`) + HTTP + 32 KB streaming upload client, covering Home/Thermal/Power/Print Overrides, Motion/Extruder/Babystep Z/BLTouch/4×4 Bed Mesh, Files (full names, timestamps, newest-first, live `KB/s` upload), Tune & G-code Console, and Settings/Power Calibration/OTA.
- **Ready-to-Install APK:** [`android-app/release/MKS-TinyBee-Studio-debug.apk`](android-app/release/MKS-TinyBee-Studio-debug.apk) (compiled with Android Studio JDK 21 + Gradle 8.7).

---

## 3. Build, Flash & Backup Commands

### Compile Firmware (PlatformIO)
```powershell
pio run -e mks_tinybee -d "firmware/mks tinybee marlin"
```

### WiFi OTA Flash (`firmware.bin`)
```powershell
$src = "firmware/mks tinybee marlin/.pio/build/mks_tinybee/firmware.bin"
Copy-Item $src "firmware/firmware.bin" -Force
$len = (Get-Item "firmware/firmware.bin").Length
curl.exe -i -m 120 --limit-rate 90k -F "firmware.binS=$len" -F "myfile[]=@firmware/firmware.bin;filename=firmware.bin" "http://192.168.0.101/updatefw"
```

### Upload Custom WebUI (`index.html.gz` to SPIFFS)
```powershell
curl.exe -i -m 30 -F "path=/" -F "myfile[]=@firmware/webUI/index.html.gz;filename=index.html.gz" "http://192.168.0.101/files"
```

---

## 4. Repository Layout
- `android-app/` — Native Kotlin + Jetpack Compose Android Studio project (`MKS TinyBee` app + ready APK in `android-app/release/MKS-TinyBee-Studio-debug.apk`)
- `firmware/mks tinybee marlin/` — Full Marlin `bugfix-2.1.x` source, tuned configs, and vendored `lib/ESP3DLib`
- `firmware/firmware.bin` — Latest compiled ready-to-flash binary
- `firmware/webUI/` — Warm Claymorphism WebUI (`index.html` + `index.html.gz`)
- `slicer-profiles/OrcaSlicer/` — Backed-up Orca Slicer machine, process, and filament JSON profiles
- `hardware/` & `docs/` — MKS TinyBee V1.0 schematics, pinouts, and original Makerbase documentation

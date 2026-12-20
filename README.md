# Kage MTK

**Kage MTK** is an Android utility for monitoring and managing MediaTek (MTK) devices through a simple interface. It provides access to CPU, GPU, thermal, memory, and system tools using privileged execution via **Root** or **Shizuku**.

> **Disclaimer:** This application can modify low-level system settings and partitions. Incorrect operations may cause instability, data loss, bootloops, or device damage. Use it at your own risk, and make backups before making changes.

## Features

- **Device information** — View device, temperature, memory, and battery status.
- **CPU management** — Inspect CPU frequency policies, available governors, frequency ranges, and cores.
- **GPU management** — Read and adjust supported GPU devfreq/gpufreq controls where exposed by the kernel.
- **Thermal controls** — View thermal status and manage supported MediaTek thermal controls, including restore options.
- **Memory tools** — Inspect RAM and swap, manage ZRAM/swap, and access cache-related tools.
- **System tools**
  - Clear app cache and Dalvik cache.
  - Manage selected Google Mobile Services (GMS) packages.
  - Change display resolution and density with a revert option.
- **Partition tools** — Back up and flash supported `.img` partitions, with verification and rollback-related safeguards.
- **Debloater** — Search installed packages and manage app packages.
- **Shell terminal** — Run shell commands in privileged mode.
- **Script runner** — Import, edit, save, and execute shell scripts.
- **Material-inspired UI** — Theme options, dynamic colors, and light/dark/system modes.
- **Localization** — Indonesian and English.

Feature availability depends on the device, Android version, kernel, and exposed sysfs nodes. Not every feature is supported on every MediaTek device.

## Requirements

- Android 8.0 (API 26) or newer.
- A MediaTek-based device for MTK-specific controls.
- **Root access or Shizuku** for privileged operations.
- A compatible kernel that exposes the relevant CPU/GPU/thermal controls.

Some features may require additional permissions or may not work on stock or restricted kernels.

## Privileged Access

Kage MTK supports privileged execution through:

- **Root** — Grant root permission to the app when prompted.
- **Shizuku** — Start Shizuku and authorize Kage MTK.

Privileged access is required for system-level actions. Without it, functionality may be limited.

## Build

### Using Android Studio

1. Clone or download this repository.
2. Open the project in Android Studio.
3. Allow Gradle to sync.
4. Select **Build → Build APK(s)**.
5. Find the debug APK at:

   `app/build/outputs/apk/debug/app-debug.apk`

### Build Environment

- Android SDK: compile/target SDK 34
- Minimum Android SDK: 26 (Android 8.0)
- Java: 17
- Android Gradle Plugin: 8.5.2
- Kotlin: 1.9.24

## Safety Notes

- Back up important data before using flash, debloat, or system modification features.
- Do not disable thermal protection unless you understand the risks. Excessive temperatures can harm hardware.
- Flash only images intended for your exact device and partition.
- Be careful when changing CPU/GPU frequencies, display settings, or system packages.
- Review shell commands and scripts before executing them.
- Some operations may be irreversible or may prevent the device from booting.

## Project Structure

```text
KageMTK/
├── app/
│   └── src/main/
│       ├── assets/       # Shell scripts used by the app
│       ├── kotlin/       # Kotlin application source
│       └── res/          # Android resources and launcher icons
├── build.gradle.kts
└── settings.gradle.kts
```

## License


Kage MTK is licensed under the **GNU General Public License v2.0 (GPL-2.0)**.

You may use, modify, and redistribute this software under the terms of the GPL-2.0. Include a copy of the license in the repository as `LICENSE`.

Full license text: https://www.gnu.org/licenses/old-licenses/gpl-2.0.html


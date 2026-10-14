# Zenvora Environment Baseline Report

**Generated Date:** 2026-10-06  
**Status:** Verified Environment Baseline

---

## 1. Operating Environment
- **OS:** Windows 10 / 11 (64-bit build 10.0.26100)
- **Architecture:** x86_64
- **Shell Environment:** PowerShell 5.1 / PowerShell 7

---

## 2. Android Toolchain Baseline
- **JDK:** OpenJDK 21.0.8 (Microsoft 64-Bit Server VM LTS)  
  *Path:* `C:\Program Files\Android\openjdk\jdk-21.0.8`
- **Android SDK Location:** `C:\Users\Ridham Bhavnagariya\AppData\Local\Android\Sdk`
- **Installed Compile SDK Platforms:**
  - `android-35` (Android 15) — **Primary Compile SDK Baseline**
  - `android-34` (Android 14) — **Primary Target SDK Baseline**
  - `android-33`, `android-31`, `android-29`
- **Build Tools Available:** `36.1.0`, `35.0.0`, `34.0.0`, `33.0.1`
- **Platform Tools (ADB):** ADB version 1.0.41 (v36.0.0-13206524)  
  *Path:* `C:\Users\Ridham Bhavnagariya\AppData\Local\Android\Sdk\platform-tools\adb.exe`
- **Android NDK:** Installed at `C:\Users\Ridham Bhavnagariya\AppData\Local\Android\Sdk\ndk`
- **Kotlin & Compose Support:** Enabled via JDK 21 and Gradle Android Plugin 8.x + Jetpack Compose Compiler plugin.

---

## 3. Development Tools & Utility Baseline
- **Git:** Version 2.52.0.windows.1 (`git --version`)
- **Python:** Python 3.13.7 (`py --version`)
- **PowerShell:** PowerShell 5.1 / 7 (`Get-ChildItem`, `Select-Object`)

---

## 4. Repository Dependencies & Reference Tools
- **`repos/code-review-graph`:** Python 3.10+ compatible (verified on Python 3.13.7). Used for AST code knowledge graph analysis over MCP.
- **`repos/superpowers-main`:** Markdown and agentic TDD methodology reference.
- **`repos/ui-ux-pro-max-skill`:** Python 3.x search scripts + CSV datasets for Material 3 and Jetpack Compose design rules.

---

## 5. Tool Installation Log
| Tool / Dependency | Version | Reason for Inclusion | Source | Installation Status |
| :--- | :--- | :--- | :--- | :--- |
| **OpenJDK** | 21.0.8 LTS | Kotlin & Android SDK compilation requirement | System Pre-installed | **Verified Available** |
| **Android SDK Platforms** | API 34 & 35 | Target SDK 34 / Compile SDK 35 compilation | Android SDK Manager | **Verified Available** |
| **Android Build-Tools** | 35.0.0 / 34.0.0 | APK / AAB compilation and resource processing | Android SDK Manager | **Verified Available** |
| **ADB Platform Tools** | 36.0.0 | Device & emulator communication | Android SDK Manager | **Verified Available** |
| **Python** | 3.13.7 | Spike evaluation scripts & design system search tools | System Pre-installed | **Verified Available** |
| **Flutter** | N/A | **NOT REQUIRED** (Zenvora uses native Kotlin + Jetpack Compose) | N/A | **Excluded by Policy** |

---

## 6. Warnings & Environment Notes
- **Path Resolution:** Commands `java`, `python`, and `adb` require full pathing or environment variable additions in standard PowerShell terminals (`C:\Program Files\Android\openjdk\jdk-21.0.8\bin`, `C:\Users\Ridham Bhavnagariya\AppData\Local\Android\Sdk\platform-tools`).
- **Emulator / Device Testing:** Connected test target `Ucamera001` or isolated Python/JVM test runners are used for spike verification.

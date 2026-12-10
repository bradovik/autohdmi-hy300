# AutoHDMI for HY300-A

A lightweight Android utility that automatically switches a compatible HY300-A projector to its HDMI **input** at power-on, while keeping the original projector launcher, settings and remote controls available.

Designed for people using an external streaming device, such as a Fire TV Stick, who want the projector to behave like a regular HDMI display instead of manually selecting Source every time it starts.

**Version:** 1.6 · **Status:** tested on one physical HY300-A · **Build:** Windows command line

> This is an independent, device-specific project, not an official firmware update. HY300/HY300-A units can ship with different hardware and firmware. Compatibility with other variants is not guaranteed.

## Features

- Automatically opens the projector's native HDMI input after a full Android boot.
- Uses the manufacturer's existing Source activity, not simulated remote key presses.
- Keeps the stock launcher and settings accessible. Press Home to return normally.
- Makes at most one recorded successful launch request per boot on the tested firmware; it does not continuously force HDMI to the foreground.
- No root, accessibility service, internet permission, custom launcher, firmware flashing or permanent ADB connection required.
- A temporary foreground service is used during startup, not a permanent background watchdog.

## Compatibility

The original version 1.6 was tested on an HY300-A running Android 12 (API 31), firmware build `JM_P1-20260630`, with a HiSilicon-based platform and a Fire TV Stick 4K Max (2nd generation) connected via HDMI. The projector was tested with full power-off and power-on using the remote. This English-language source package preserves the tested startup logic but has not been independently rebuilt or retested on hardware.

The firmware must expose the following native activity to ordinary applications:

```text
com.hisilicon.tvsetting/.main.QuickSourceActivity
```

The tested projector remembered its HDMI input internally as `HDMI2`. AutoHDMI does not change that property or hard-code an HDMI port. The selected source depends on the manufacturer's activity and current configuration.

The APK targets Android 12 (API 31) and has a minimum SDK of 24 for the APIs it uses. This is **not** a claim of compatibility with all Android 7+ devices or other projector models. Background activity launch policies and vendor process management may differ.

## Build from source (Windows)

You do not need Android Studio, Gradle, an emulator or WSL. The included `build.cmd` uses the official Android command-line tools and Java 17.

### 1. Download or clone this repository

Use **Code → Download ZIP** on GitHub, or clone the repository using Git. Extract the source to a writable folder such as `C:\AutoHDMI`.

### 2. Install JDK 17

Download [Microsoft Build of OpenJDK 17](https://learn.microsoft.com/en-us/java/openjdk/download#openjdk-17), or run this in Command Prompt (CMD):

```cmd
winget install --id Microsoft.OpenJDK.17 -e
```

Close and reopen CMD, then verify both commands report Java 17:

```cmd
java -version
javac -version
```

### 3. Download Android SDK Command-line Tools

Open the [official Android SDK download page](https://developer.android.com/studio#command-tools). In **Command line tools only**, download the **Windows** ZIP. Accept the SDK terms if you agree.

Place the ZIP, without extracting or renaming it, next to `build.cmd`. The script accepts the official `commandlinetools-win-<revision>_latest.zip` naming pattern, as well as `commandlinetools-win_latest.zip`. Keep only one matching ZIP in this folder.

Example before building:

```text
C:\AutoHDMI\
  app\
  build.cmd
  README.md
  commandlinetools-win-<revision>_latest.zip
```

### 4. Compile and sign the APK

Run each command separately in CMD:

```cmd
cd /d C:\AutoHDMI
build.cmd
```

On the first build, the script extracts the SDK tools into `sdk\` and uses `sdkmanager` to install Android API 35 and Build Tools 35.0.0. Review and accept any SDK license prompts if you agree. Internet access is required on the computer to download these build dependencies, not by the installed app.

The script compiles the Java code and resources, creates and aligns the APK, signs it with a locally generated test key, and verifies the signature. The output is:

```text
C:\AutoHDMI\out\AutoHDMI.apk
```

Only proceed if the build completes successfully and signature verification passes. The build script does not run ADB or modify your projector.

**Signing:** `out\local-test.jks` is the local signing key. Keep it private and back it up securely if you intend to install later updates over the same application. The included script uses a test-key password (`android`), not a secure release-key setup. Never publish the keystore. A separately managed release key with a strong password is recommended if you distribute official binary releases; changing signing keys requires users of the old key to uninstall before installing the new APK.

## Install on the projector

### 1. Get ADB

Download [Android SDK Platform-Tools for Windows](https://developer.android.com/tools/releases/platform-tools) from Google and extract the `platform-tools` folder to `C:\platform-tools`.

On the projector, temporarily enable its ADB/debugging option, if available, and find its local IP address. Menu names vary by firmware. The tested HY300-A uses TCP port `13111`; other devices may use another port, or only support USB ADB. Use your own device's address and port. Keep ADB on a trusted local network and do not expose it to the internet.

### 2. Connect and check compatibility

In CMD, run these commands individually. Replace `PROJECTOR_IP` with your projector's actual IP address (for example, a private LAN address). Do not enter the placeholder literally.

```cmd
cd /d C:\platform-tools
adb disconnect
adb connect PROJECTOR_IP:13111
adb devices
```

Confirm that the projector is the only connected device and that its state is `device`. Accept the authorization prompt on the projector if one appears. Do not connect to your Fire TV Stick or change its settings.

With the projector on its Home screen and the HDMI device connected, test the manufacturer's native source activity:

```cmd
adb shell -n am start -W -n com.hisilicon.tvsetting/.main.QuickSourceActivity
```

The projector should switch to the desired HDMI input. A successful command exit is not sufficient if the screen does not actually switch. If the activity is missing, requires elevated privileges, selects the wrong source or does not display the HDMI input correctly, stop here: your firmware may be incompatible. Do not use root to make the test pass.

### 3. Install and open AutoHDMI once

```cmd
adb install -r C:\AutoHDMI\out\AutoHDMI.apk
```

After `Success`, open the app once to clear the Android package's initial stopped state:

```cmd
adb shell -n am start -n br.com.autohdmi/.MainActivity
```

Select **Open HDMI now** to verify that the app itself can launch the HDMI input. Return to Home using the projector remote if desired.

### 4. Test automatic startup

Power the projector off normally using the remote, then turn it on again. Do not open AutoHDMI or select Source manually during startup. The projector should switch to HDMI automatically once its startup components are ready.

Press Home to confirm the original launcher remains accessible. There should be no repeated forced switch to HDMI during the same boot. Test a second full power cycle to check that the app remains eligible for startup.

Once verified, disable ADB/debugging on the projector. ADB and the computer are not needed for everyday use. The Fire TV Stick does not need any modification.

## How it works

```text
LOCKED_BOOT_COMPLETED
        |
        v
Temporary foreground service (Direct Boot)
        |
        v
Wait for Android user storage to be unlocked
        |
        v
8-second empirical readiness delay
        |
        v
Launch the manufacturer's QuickSourceActivity
        |
        v
Native HDMI input screen
```

The original firmware sometimes force-stopped ordinary cached processes during startup and when returning to the launcher. A temporary foreground service helped the app survive the early cleanup on the tested unit. The guard is scheduled to stop after 75 seconds; the HDMI launch request is made earlier. The app then exits its own idle process without calling Android's force-stop operation. It also keeps a conventional `BOOT_COMPLETED` fallback with a four-second delay when the early guard is unavailable.

The eight-second delay is an empirical compromise: opening HDMI too early caused a black screen on the tested device. The app records its launch request using the boot counter and device-protected preferences. It cannot verify actual HDMI signal or playback, and a successfully submitted launch request is not proof of visible video. The foreground service is not immune to explicit force-stop. The firmware must allow background activity launches; some Android builds block them. The tested firmware permitted the launch without the app declaring an overlay permission.

For Android API background, see [Direct Boot](https://developer.android.com/privacy-and-security/direct-boot) and [foreground service start restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start).

## Permissions and privacy

| Declared permission | Purpose |
| --- | --- |
| `RECEIVE_BOOT_COMPLETED` | Receive full boot notifications, including Direct Boot. |
| `FOREGROUND_SERVICE` | Keep temporary startup work running while the projector initializes. |

The application stores local boot diagnostics only. It has no `INTERNET` permission, no analytics or external dependencies, and does not request accessibility access, root or overlay permissions. It does not change protected partitions, bootloader settings, system packages or the Fire TV device.

## Troubleshooting

- **Black screen:** The native HDMI subsystem may not be ready, or your firmware may behave differently. Use the projector's Home button and select Source manually. Do not shorten the eight-second delay without testing.
- **Manual HDMI works, but automatic startup does not:** Open AutoHDMI once and verify that the device really performs a full Android boot. Firmware may force-stop the package or block background activity launches. Check the local boot diagnostics in the app. The app does not attempt to bypass a force-stop.
- **No HDMI signal:** Check the HDMI cable and external streaming device. AutoHDMI only switches the input.
- **Signature mismatch (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`):** Rebuild with the original signing key, or uninstall the old APK before installing a differently signed copy (this removes the app's local data).
- **ADB is not recognized:** Use `C:\platform-tools\adb.exe` or change to the platform-tools directory before running `adb` commands.
- **Build fails:** Check Java 17, the SDK ZIP name, SDK license acceptance and the complete error. Do not install a stale APK left by an earlier build.

Optional diagnostics with ADB temporarily enabled and connected:

```cmd
adb shell -n "settings get global boot_count; dumpsys package br.com.autohdmi | grep 'stopped='"
adb shell -n "logcat -b all -d | grep -iE 'AutoHDMI|QuickSourceActivity|Force stopping' | tail -n 80"
```

If you report an issue, include the projector model, Android version, firmware build, whether manual HDMI works and relevant sanitized log excerpts. Do not share personal identifiers, IP addresses, serial numbers, signing keys or full system logs containing sensitive data.

## Uninstall / revert

Uninstall AutoHDMI from the projector's app settings, or connect ADB temporarily and run:

```cmd
adb uninstall br.com.autohdmi
```

The stock launcher and manual Source selection remain available. No factory reset or firmware restoration is required. A factory reset will remove the sideloaded app; a firmware update may affect compatibility.

## Project layout

```text
app/src/main/
  AndroidManifest.xml
  java/br/com/autohdmi/
    MainActivity.java
    BootReceiver.java
    BootGuardService.java
  res/values/strings.xml
build.cmd
.gitignore
.gitattributes
README.md
```

SDK downloads, build outputs and signing keys are generated locally and intentionally excluded from Git. No vendor APKs or firmware images are included.

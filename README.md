# 📽️ AutoHDMI for HY300-A

![Version 1.6](https://img.shields.io/badge/version-1.6-blue?style=flat-square)
![Android 12](https://img.shields.io/badge/tested%20on-Android%2012-3DDC84?style=flat-square&logo=android&logoColor=white)
![Java](https://img.shields.io/badge/language-Java-orange?style=flat-square)
![No root](https://img.shields.io/badge/root-not%20required-success?style=flat-square)
[![License](https://img.shields.io/badge/license-see%20LICENSE-lightgrey?style=flat-square)](LICENSE)

**Turn your HY300-A into a regular HDMI display — without losing its original Android projector features.**

AutoHDMI is a lightweight Android utility that automatically switches a compatible HY300-A projector to its HDMI input when it powers on. It was created for people who use an external streaming device, such as a Fire TV Stick, and want to skip the projector's Home screen without replacing its launcher or modifying its firmware.

The original Home screen, settings and remote controls remain available whenever you need them.

> [!NOTE]
> This is an independent, device-specific project, not an official firmware update. HY300 and HY300-A projectors may ship with different hardware and firmware. Version 1.6 was tested on one physical HY300-A; compatibility with every variant is not guaranteed.

---

## ✨ Features

- 🔌 Automatically selects the native HDMI input on a full Android boot.
- 🏠 Preserves the stock launcher, settings and manual Source selection.
- ⚡ Uses Direct Boot and a temporary foreground service to handle the tested firmware's startup behavior.
- 🛡️ No root, firmware flashing, custom launcher or accessibility service required.
- 🔒 No internet permission, analytics, ads or external app dependencies.
- 🎮 No changes to the connected Fire TV Stick or other HDMI device.
- ♻️ Fully removable by uninstalling the app; no factory reset required.

AutoHDMI records at most one accepted automatic launch request per boot. It does not continuously force HDMI to the foreground. Press **Home** to use the projector normally.

## 📋 Compatibility

| Component | Tested configuration |
| --- | --- |
| Projector | HY300-A |
| Platform | HiSilicon-based |
| Operating system | Android 12 (API 31) |
| Firmware build | `JM_P1-20260630` |
| HDMI source | Amazon Fire TV Stick 4K Max (2nd generation) |
| Internal input identifier | `HDMI2` |
| Startup | Full power-off and power-on using the remote |
| App version | `1.6` (version code `9`) |

The original version 1.6 was successfully tested on the configuration above. The English-language source package preserves its startup logic but has not been independently rebuilt and retested on physical hardware.

The firmware must expose the following native activity to ordinary applications:

```text
com.hisilicon.tvsetting/.main.QuickSourceActivity
```

AutoHDMI does not hard-code a port or modify the projector's stored source. The selected input depends on the manufacturer's activity and current configuration. The APK targets Android 12 (API 31), with a minimum SDK of 24; this does not imply compatibility with all Android 7+ devices.

## 📦 Get AutoHDMI

Choose one of the following options:

| Option | Recommended for |
| --- | --- |
| **Prebuilt APK** | Users who only want to install the app |
| **Build from source** | Developers or users who want to inspect and compile the app themselves |

> [!TIP]
> If a prebuilt APK is available in this repository's **Releases** section, you can skip the entire build process. Download the APK from a trusted release and follow the [installation instructions](#-install-on-the-projector). Java and the Android SDK are not required to install a prebuilt APK.

## 🛠️ Build from source (Windows)

No Android Studio, Gradle, emulator or WSL is required. The included [`build.cmd`](build.cmd) uses Java 17 and the official Android command-line tools.

### 1. Download the source

Use **Code → Download ZIP** on GitHub, or clone this repository with Git. Extract it to a writable directory, for example `C:\AutoHDMI`. Make sure `build.cmd` and the `app` folder are directly inside that directory.

### 2. Install JDK 17

Download [Microsoft Build of OpenJDK 17](https://learn.microsoft.com/en-us/java/openjdk/download#openjdk-17), or run the following command in Windows Command Prompt (CMD):

```cmd
winget install --id Microsoft.OpenJDK.17 -e
```

Close and reopen CMD, then verify that both commands report Java 17:

```cmd
java -version
javac -version
```

### 3. Download Android SDK Command-line Tools

1. Open the [official Android SDK Command-line Tools download page](https://developer.android.com/studio#command-tools).
2. Find **Command line tools only** and download the **Windows** ZIP. Review the SDK terms and accept them if you agree.
3. Place the downloaded ZIP next to `build.cmd`, without extracting or renaming it.

The script accepts the official `commandlinetools-win-<revision>_latest.zip` naming pattern, as well as `commandlinetools-win_latest.zip`. Keep only one matching ZIP in the directory.

Your directory should look like this:

```text
C:\AutoHDMI\
├── app\
├── build.cmd
├── README.md
└── commandlinetools-win-<revision>_latest.zip
```

### 4. Compile and sign the APK

Run these commands individually in CMD:

```cmd
cd /d C:\AutoHDMI
build.cmd
```

On the first build, the script extracts the command-line tools to `sdk\` and uses `sdkmanager` to install:

| SDK component | Version |
| --- | --- |
| Android SDK Platform | `android-35` |
| Android SDK Build Tools | `35.0.0` |

Review and accept any SDK license prompts if you agree. Internet access is needed on the computer for downloading the build dependencies, not by the installed app.

The script compiles Java and resources, packages and aligns the APK, signs it with a local test key, and verifies the signature. It does not run ADB or modify the projector.

**Output:**

```text
C:\AutoHDMI\out\AutoHDMI.apk
```

Only install the APK if the build completes successfully and signature verification passes.

> [!CAUTION]
> Keep `out\local-test.jks` private and back it up securely for future updates. The build script creates a local test key with the password `android`; it is not a production release-signing setup. Never upload the keystore to GitHub. For distributed APKs, use a separately managed release key with a strong password. APKs signed with different keys cannot update each other in place.

## 🚀 Install on the projector

### 1. Download ADB

Download [Android SDK Platform-Tools for Windows](https://developer.android.com/tools/releases/platform-tools) from Google. Extract the `platform-tools` folder to `C:\platform-tools`.

Temporarily enable the projector's ADB/debugging option and find its local IP address. Menu names and availability vary by firmware. The tested HY300-A exposes network ADB on TCP port `13111`; another firmware may use a different port or only support USB ADB.

### 2. Connect to the projector

Run each command separately in CMD. Replace `PROJECTOR_IP` with your projector's actual local IP address, and adjust the port if necessary.

```cmd
cd /d C:\platform-tools
adb disconnect
adb connect PROJECTOR_IP:13111
adb devices
```

Accept the authorization prompt on the projector if one appears. Confirm that the projector is the only connected device and that its state is `device` before proceeding. Do not connect to the Fire TV Stick.

### 3. Check HDMI compatibility

With the projector on Home and an HDMI device connected, run:

```cmd
adb shell -n am start -W -n com.hisilicon.tvsetting/.main.QuickSourceActivity
```

The projector should switch to the desired HDMI input. A successful command alone is not sufficient: verify that the picture actually appears.

> [!IMPORTANT]
> If the activity is missing, requires elevated privileges, opens the wrong input or fails to show HDMI correctly, stop here. Your firmware may be incompatible. Do not use root or modify protected system files to make this test pass.

### 4. Install the APK

For an APK built with `build.cmd`:

```cmd
adb install -r C:\AutoHDMI\out\AutoHDMI.apk
```

For a downloaded release APK, replace that path with the actual downloaded file path (use quotes if the path contains spaces).

After ADB reports `Success`, open AutoHDMI once:

```cmd
adb shell -n am start -n br.com.autohdmi/.MainActivity
```

This clears the initial Android package stopped state. Select **Open HDMI now** to test the native HDMI handoff. Some older binaries may display the interface in Portuguese instead.

### 5. Test automatic startup

1. Power the projector off normally using its remote, then turn it on again.
2. Do not open AutoHDMI or manually select Source during startup.
3. Confirm that the projector switches to HDMI and displays the connected device.
4. Press **Home** and verify that the original launcher is still accessible without an unwanted second HDMI switch.
5. Test a second full power cycle to confirm repeatable behavior.

> [!WARNING]
> Disable ADB/debugging on the projector once testing is complete. ADB is not needed for everyday operation. Keep any temporary ADB connection on a trusted local network and never expose it to the internet.

## ⚙️ How it works

```mermaid
flowchart TD
    A[Projector powers on] --> B[LOCKED_BOOT_COMPLETED]
    B --> C[Temporary foreground service]
    C --> D[Wait for user storage to unlock]
    D --> E[8-second readiness delay]
    E --> F[Native QuickSourceActivity]
    F --> G[HDMI input]
    C --> H[Service ends after startup window]
    I[BOOT_COMPLETED] -. Fallback if guard is unavailable .-> J[4-second delay]
    J --> F
```

### Why use Direct Boot and a foreground service?

During testing, the manufacturer's resource-management routines sometimes force-stopped cached applications. A temporary foreground service helped AutoHDMI survive the early cleanup on the tested firmware. It is scheduled to stop after 75 seconds; **this is not the HDMI startup delay**. The HDMI launch request happens earlier. Once its work is complete, the app exits its own idle process rather than invoking Android's force-stop operation.

Opening HDMI too early also caused a black screen on the tested device. The eight-second delay after user storage is unlocked is an empirical readiness margin that resolved that behavior. A conventional `BOOT_COMPLETED` fallback with a four-second delay is retained when the early guard is unavailable.

The app uses the Android boot counter and device-protected preferences to avoid repeated accepted launch requests during the same boot. It cannot confirm actual HDMI signal or video playback. A successful launch request is not proof of visible video, and the foreground service is not immune to an explicit force-stop. Background activity launch behavior also varies by firmware; the tested device allowed the native activity to open without the app declaring an overlay permission.

For additional Android API background, see [Direct Boot](https://developer.android.com/privacy-and-security/direct-boot) and [foreground service start restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start).

## 🔐 Permissions and privacy

| Declared permission | Purpose |
| --- | --- |
| `RECEIVE_BOOT_COMPLETED` | Receives normal and Direct Boot notifications. |
| `FOREGROUND_SERVICE` | Runs temporary startup work while the projector initializes. |

The app stores local boot diagnostics only. It does not declare `INTERNET`, request accessibility access, root or overlay permissions, or include analytics or external app dependencies. It does not change protected partitions, bootloader settings, system packages or the connected HDMI device.

## 🧰 Troubleshooting

<details>
<summary><strong>HDMI opens, but the screen stays black</strong></summary>

The native video subsystem may not be ready, or your firmware may behave differently. Press Home and select Source manually. Check the HDMI device and cable. Do not shorten the eight-second delay without testing.

</details>

<details>
<summary><strong>Manual HDMI works, but automatic startup does not</strong></summary>

Open AutoHDMI once and ensure the projector performs a full Android boot rather than waking from standby. The firmware may force-stop the app or block background activity launches. Check the local diagnostics in AutoHDMI. It does not attempt to bypass an explicit force-stop.

</details>

<details>
<summary><strong>No HDMI signal</strong></summary>

Check the cable, port and external streaming device. AutoHDMI only switches the input; it cannot repair a missing video signal or enable HDMI-CEC.

</details>

<details>
<summary><strong>ADB is not recognized or cannot connect</strong></summary>

Run the command from `C:\platform-tools` or use `C:\platform-tools\adb.exe`. Verify that temporary debugging is enabled, the IP address and port are correct, and the projector is on the same trusted network.

</details>

<details>
<summary><strong>APK signature mismatch (INSTALL_FAILED_UPDATE_INCOMPATIBLE)</strong></summary>

Rebuild with the original signing key, or uninstall the old APK before installing a differently signed copy. Uninstalling removes the app's local data.

</details>

<details>
<summary><strong>The build fails</strong></summary>

Check Java 17, the SDK ZIP name, SDK license acceptance and the complete build error. Do not install a stale APK left by a previous build.

</details>

### Collect diagnostic information

With ADB temporarily enabled and connected, run:

```cmd
adb shell -n "settings get global boot_count; dumpsys package br.com.autohdmi | grep 'stopped='"
adb shell -n "logcat -b all -d | grep -iE 'AutoHDMI|QuickSourceActivity|Force stopping' | tail -n 80"
```

The app's main screen also displays the boot counter, received boot events, last launch request and temporary service status.

## ♻️ Uninstall / revert

Uninstall AutoHDMI using the projector's app settings, or temporarily connect ADB and run:

```cmd
adb uninstall br.com.autohdmi
```

The original launcher and manual Source selection remain available. No factory reset or firmware restoration is required. A factory reset removes the sideloaded app, and firmware updates may affect compatibility.

## 📁 Project layout

```text
.
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/br/com/autohdmi/
│   │   ├── MainActivity.java
│   │   ├── BootReceiver.java
│   │   └── BootGuardService.java
│   └── res/values/strings.xml
├── build.cmd
├── .gitignore
├── .gitattributes
├── LICENSE
└── README.md
```

SDK downloads, signing keys and build outputs are generated locally and intentionally excluded from Git. No vendor APKs or firmware images are included.

## 🤝 Feedback and contributions

If you test AutoHDMI on another HY300 or HY300-A variant, consider opening an issue with your projector model, Android version, firmware build, manual HDMI test result and relevant sanitized diagnostics. Compatibility reports and focused pull requests are welcome.

Do not share private keys, personal identifiers, serial numbers, IP addresses or unsanitized system logs.

## 📄 License

See the [LICENSE](LICENSE) file for the terms governing the use, modification and distribution of this project.

AutoHDMI is an independent project and is not affiliated with the projector manufacturer, HiSilicon or Amazon.

---

**Enjoy your projector as a regular HDMI display — with the original Android experience still available whenever you need it.**

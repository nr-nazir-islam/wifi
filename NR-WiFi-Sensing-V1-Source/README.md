# NR WiFi Sensing V1

## What this prototype does
- Android app reads the RSSI of the phone's currently connected Wi-Fi network.
- The app serves a local dashboard on port 8765.
- An Android TV or other browser on the same LAN can open `http://PHONE_IP:8765`.
- The dashboard shows signal level and changes over time.

## Important limitations
This is an RSSI demonstration, not CSI sensing. It cannot determine centimetre/inch object size, identify people/objects, count them, or determine their true 2D positions. The radar background and dot are illustrative only. RSSI changes can be caused by people, doors, interference, router power changes, or normal radio fading.

## Build
1. Upload this folder to a GitHub repository.
2. Open Actions and run **Build NR WiFi Sensing APK** (or push to `main`).
3. Download artifact `NR-WiFi-Sensing-debug`.
4. Install `app-debug.apk` on the Android phone.
5. Connect phone and TV to the same ordinary Wi-Fi router.
6. Open the app and leave it running.
7. Read the phone IP and URL shown in the app, then open that URL in the TV browser.

## Notes
- Phone and TV must be on the same local network; guest Wi-Fi/client isolation may block access.
- Keep the phone app open; this V1 does not run as a background service.
- Android vendor restrictions and Wi-Fi settings may affect RSSI readings.
- This prototype does not use the phone hotspot as a CSI receiver.

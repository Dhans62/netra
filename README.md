# Netra

English | [Bahasa Indonesia](README.id.md)

A local network scanner for Android. No ads, no accounts, no tracking.

> **Source-available, not open source.** Free to use, study, modify and share for
> noncommercial purposes under the [PolyForm Noncommercial License 1.0.0](LICENSE).
> Adding ads, paid or premium features, or any other commercial use is not permitted.

## Features

- Scan the local /24 subnet and list every device that answers
- Subnet map: one dot per address, so you can see the whole network at a glance
- Tap to copy an IP; your own IP, gateway and public IP at the top
- Device names from reverse DNS, SSDP/UPnP and mDNS (TVs, printers, routers, Chromecast)
- Manufacturer and model for devices that announce themselves via UPnP
- Per-device detail sheet with a light port scan and an "open in browser" shortcut
- Manual labels, stored only on your phone
- Live network map (gateway in the center, refreshes every 15 s, can be paused)
- NetBIOS names for Windows PCs and Samba shares
- Follows the system light/dark theme

Planned: ping, CSV export and share, settings, app icon and bundled fonts.

## Limitations (Android, not bugs)

- Android 10+ does not let apps read other devices' MAC addresses without root,
  so vendor detection by MAC is not possible.
- Devices that block every probe (many modern phones) may not appear.
- Only the /24 around your IP is scanned.
- Labels are tied to a hostname or service name. A device with neither can lose
  its label when its IP changes.

## Responsible use

Only scan networks you own or have permission to scan.

## Build

Push to `main`, open a pull request, or run the **Build APK** workflow manually
from the Actions tab. The APK is attached as an artifact and published to Releases.

Local build: JDK 17, Android SDK 35, Gradle 8.9, then `gradle assembleDebug`.

### Stable signing key (optional)

Without a fixed key, every CI build is signed with a new debug key and cannot be
installed over the previous one. To fix that, generate a keystore once:

```
keytool -genkeypair -v -keystore netra.jks -alias netra -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 netra.jks
```

Add these repository secrets: `NETRA_KEYSTORE_B64` (the base64 output),
`NETRA_KS_PASS`, `NETRA_KEY_ALIAS`, `NETRA_KEY_PASS`. Never commit the keystore.

## License

PolyForm Noncommercial License 1.0.0. See [LICENSE](LICENSE).
If you want to use Netra commercially, ask the author for separate permission.

## Author

Dev by dhan - [github.com/dhans62](https://github.com/dhans62)

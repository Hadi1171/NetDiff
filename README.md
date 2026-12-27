# NetDiff

Android app to compare public IP and network metadata between two internet connections.

## Features
- Separate capture for home fiber Wi-Fi and mobile data
- Public IP, ISP, organization, ASN, country, active transport and configured DNS servers
- Side-by-side comparison
- GitHub Actions workflow to build a debug APK

## Build
Requires JDK 17, Android SDK (API 35), and Gradle 8.9.

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Notes
- Run the first test while connected to the fiber router, then switch to mobile data and run the second.
- The IP metadata lookup uses the public ipwho.is endpoint; an internet connection is required.
- DNS entries shown are the DNS servers configured for the active Android network, not a DNS leak test.
- Network metadata can provide clues but cannot prove how a third-party service such as Filimo identifies an eligible carrier connection.

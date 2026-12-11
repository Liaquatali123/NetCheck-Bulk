# NetCheck Bulk

A mobile-first Android reachability checker for explicitly supplied hosts.

## Scope
- DNS resolution
- TCP connection to an explicitly supplied host/port
- TLS handshake with hostname verification and SNI (for HTTPS targets)
- HTTP response status and latency
- Bulk input, bounded concurrency (maximum 15), progress, filters, history, import/export

## Explicit exclusions
No port scanning, subnet enumeration, network discovery, vulnerability scanning, or CIDR expansion. Only targets entered or imported by the user are checked.

## Build
Open this repository in Android Studio (Hedgehog or newer), let Gradle sync, then run the `:app` configuration.

- Kotlin + Jetpack Compose
- Minimum Android: API 24
- Target SDK: 35
- MIT License

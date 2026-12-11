# NetCheck Bulk

**NetCheck Bulk** is a native Android utility for checking reachability of hosts explicitly supplied by the user. It is built with Kotlin, Jetpack Compose, coroutines and OkHttp.

## What it checks

- DNS resolution and DNS timing
- TCP connectivity to the single explicitly selected port
- TLS handshake with SNI and HTTPS hostname verification
- HTTP response code (including redirects and restricted responses)
- Per-stage and total latency
- Bulk checks with a maximum of 15 concurrent connections
- Progress, reachable/failed filters, stop control and result summaries
- Import targets from a text file, paste from clipboard, export a TXT report
- Local recent-check history and remembered input

## Input formats

One target per line:
- example.com (HTTPS on port 443, with verified TLS)
- example.com:8443 (TCP 8443 only)
- https://example.com/health
- http://example.com/status
- 192.0.2.10:443

A bare hostname defaults to HTTPS on port 443. An explicit host:port entry performs TCP-only reachability. The application checks only the host and port specified by each line. It does not try adjacent ports.

## Explicit exclusions

No port scanning, CIDR expansion, subnet enumeration, network discovery, vulnerability scanning, wildcard expansion, or automatic target discovery. CIDR and local-only hostnames are rejected.

## Reachability semantics

A successful TCP connection is considered reachable even if an HTTP request later fails. HTTP 3xx, 4xx and 5xx responses are still valid HTTP responses and do not mean the host is unreachable. HTTPS checks enforce certificate-chain and hostname validation.

## Build locally

Open the project in Android Studio (JDK 17, Android SDK 35, Gradle 8.9), sync Gradle, then run the app configuration.

Command: gradle --no-daemon testDebugUnitTest assembleDebug

A GitHub Actions workflow runs unit tests and assembles a debug APK on pushes and pull requests to main. The APK and test reports are uploaded as workflow artifacts.

- Minimum Android: API 24
- Target Android: API 35
- Package: com.liaquatali.netcheck
- License: MIT

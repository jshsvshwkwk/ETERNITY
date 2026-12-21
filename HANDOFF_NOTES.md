# ETERNITY — current update

Base: the full `ETERNITY_fixed.zip` source archive, retaining the existing package, Gradle configuration, navigation, profile and GitHub Actions workflow. No new project was created. Displayed title `ETERNITY 0.03` and version `v 1.0` remain unchanged.

Changes: active-route-only navigation snow landings (including rejection of stale layout callbacks), continuous RGB color slider for particles with the previous preference key, and a large adaptive information card opening an intentionally empty About screen. The general theme HEX controls are unchanged.

Verification: Kotlin PSI parser reported zero syntax errors in all five Kotlin source files. A JVM test compiled the actual color-scale and landing-registry logic and checked 10,001 scale samples, both endpoints, round trips, route switches and stale callbacks. The existing snow engine ran for 12,000 simulated frames using native drawing stubs; this is not a GPU benchmark. Gradle and Android SDK are not installed in the current environment, so full Android compilation, UI tests and real FPS remain unverified. No Git push was performed.

## Progression and weather update
Base: ETERNITY_snow_info.zip. Added window frame metrics (API 24+), independently toggled fireflies, lightning and rain, local demo economy, glory milestones, shop, quests and separate leaderboard. Daily reward is a single local demo claim, not a server-verified daily reward. Rain uses translucent haze rather than actual backdrop blur. No backend or real users. Kotlin PSI syntax check passed for nine files; standalone economy model compiled and passed claim/purchase checks. Android compilation and on-device performance not verified. No Git push performed.

## Trade prototype
Added manual coordinate configuration, screen capture, screenshot pixel picker, accessibility gestures, ML Kit OCR with crop hashing, guarded +0.01 G order loop and movable overlay. No Shizuku integration or automatic coordinates yet; no C++ implementation. Picker uses a frozen screenshot. Android compilation and actual trading are unverified. Kotlin PSI syntax check passed for 15 files. No push performed.

# Third-party notices

This application's own source code is licensed under **GPL-3.0-only**
(see `LICENSE`). It incorporates or depends on the following third-party work:

- **InstallerX Revived** (wxxsfxyzm/InstallerX-Revived) — GPL-3.0-only.
  The settings shell's UI framework was adapted from InstallerX Revived and keeps
  the original copyright/license headers in every ported file:
  - `ui/md3/` — Material 3 Expressive settings widgets (BaseWidget, SwitchWidget,
    NavigationItemWidget, RadioButtonWidget, SegmentedColumn, ListItemMotion,
    NavigationIcon and shape constants).
  - `ui/miuix/` — Miuix settings widgets (Switch, navigation row) and bottom bar colors.
  - `ui/ix/color/` — Material Color Utilities color theme config, dynamic color engine
    and preset seed colors.
  - `ui/ix/theme/` — Material 3 Expressive / Miuix theme wrappers, backdrop blur
    helpers and the shared theme state.
  - `ui/ix/effects/` — FloatingBottomBar, damped drag animation, interactive
    highlight and liquid-glass effect helpers (portions also Apache-2.0/derived from
    KernelSU / Kyant0/AndroidLiquidGlass, as noted in their headers).
  - `ui/ix/predictiveback/` and `ui/ix/nav/` — predictive-back navigation
    transitions and NavDisplay navigation glue (portions derived from
    weishu/KernelSU, GPL-3.0).
  - `ui/shell/` — HOME / CREATIVE WORKSHOP / SETTINGS pages and settings shell glue
    written for Vol17A17 on top of the adapted components.
  Installer-specific features, dependencies (Koin, Room, installer engine, etc.)
  were not copied.
- **KernelSU** (weishu/KernelSU) — GPL-3.0. Portions of InstallerX Revived's
  `Navigator`, pager/back-handler, FloatingBottomBar drag helpers and predictive
  transitions derive from KernelSU; requests/result buses and installer-specific
  code were removed.
- **AOSP SystemUI** (Android Open Source Project) — Apache License 2.0.
  The UI behavior, dimensions, tests and reference implementation derive in
  part from AOSP SystemUI (including Android 17 volume-dialog sources).
- **AndroidX / Jetpack Compose / Material 3 / Activity Compose** — Apache License 2.0.
- **AndroidX NavigationEvent** — Apache License 2.0 (predictive back / back dispatch).
- **Material Icons Extended** (AndroidX) — Apache License 2.0.
- **Miuix** (`top.yukonga.miuix.kmp:miuix-*`) — Apache License 2.0. Used for the
  Miuix UI family, Miuix blur/backdrop effects and `miuix-nav` navigation runtime.
- **Material Color Utilities / material-kolor** — Apache License 2.0. Used by the
  settings theme engine to generate Material color schemes.
- **Kotlinx Serialization** — Apache License 2.0. Used for type-safe route keys.
- **Lottie for Android** (Airbnb) — Apache License 2.0.
- **HiddenApiBypass** (LSPosed/AndroidHiddenApiBypass) — Apache License 2.0; used to
  reach AOSP's hidden ViewTreeObserver touchable-region API.
- **Shizuku** (RikkaApps/Shizuku) — Apache License 2.0. Optional privileged helper.
- **Android SDK / platform APIs** — Android SDK license.

Reference checkouts under `ref/` are used during development and are **not**
part of the application source release. They include, among others:

- **InstallerX Revived** (wxxsfxyzm/InstallerX-Revived) — GPL-3.0-only.
- **FineVolume** (broknhrt2562/finevolume) — Apache-2.0. Reference for
  accessibility/Shizuku volume-panel architecture and key repeat; not copied.
- **Haze** (chrisbanes/haze) — Apache-2.0. Candidate for Compose blur; not yet a dependency.
- **AOSP SystemUI** — Apache-2.0 reference sources.

The Apache 2.0 license text is in `docs/licenses/APACHE-2.0.txt`.
Copyright notices and license texts of Gradle dependencies are included in the
built artefacts as provided by those projects.

See `docs/UI-SHELL-PORT.md` for the settings-shell architecture and remaining TODO items.

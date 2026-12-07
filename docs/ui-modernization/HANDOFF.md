# UI redesign handoff (2026-12-07)

Branch `ui-redesign`, PR #4 (rollychop/TrueCalc). Built, unit tests pass, every tool checked on a Galaxy M34 in light and dark.

## Design system ("instrument panel")
- Look: aluminium background, flat off-white panels with a 1dp hairline, ink buttons. Amber "signal" is used only for the result readout accent and the `=` key.
- Memorable element: the readout, an inverted ink strip showing each tool's result (`ResultHero`).
- Fonts are bundled in `res/font`. Instrument Sans for UI, Geist Mono for numbers.
  - `TextStyle.forValue(text)` (in `Type.kt`) switches word values ("31 years") to the sans face.
- Tokens:
  - `ui/theme/Color.kt`: primary is ink, tertiary is amber.
  - `TcColors.kt`: readout, signal, hairline, panel, chart[ink, signal, sage, clay, slate], positive/negative. Read via `TcTheme.colors`.
  - `Type.kt`: numberDisplay/Large/Medium/Small.
  - `Shape.kt`: 4/8/12/16.
  - `Dimens.kt`: `Spacing`, `Sizes`.
- Kit (`ui/components/kit/Kit.kt`): TcPanel, TcDivider, TcSectionLabel, TcRow, TcIconButton, TcButton(Ink|Signal|Quiet), TcChip, TcTopBar, TcDot.
  - Use these instead of Material Card, ListItem or TopAppBar.
- Tool kit (`ui/components/tool/*`): same signatures as before, restyled internally. New tool screens: ToolScreen → InputSection → ResultHero → BreakdownSection → ToolInfo.
- Charts (`ui/components/chart/`, Canvas only):
  - DonutChart, StackedBar, ScaleGauge, LineChart, StackedColumnChart, ChartLegend, DataTable.
  - Helpers: ChartFormat (12K / 1.2L / 3.4Cr), ChartSection.
  - `StackedBar(legendValues = false)` shows only the colour key. Use it when the breakdown rows already list the values.
- Domain schedules: `EmiCalc.schedule` / `yearlySchedule`, `InterestCalc.yearlyGrowth`, `RecurringDepositCalc.yearlyGrowth`. Tested in `ScheduleCalcTest`.

## Release prep done
- Splash screen: `Theme.TrueCalc.Starting`.
- New icon: ink calculator with an amber `=` key, plus a monochrome layer.
- Wallpaper colours now off by default.
- Notification permission is no longer requested at launch; it's in Settings.
- In-app update `RESULT_OK` fix.
- `PRIVACY.md` added, with a Settings link.
- CI fix: `setup-android` now installs `packages: platform-tools`. The old default "tools" package no longer exists.

## Open / next
- Play blockers:
  - The GitHub signing key and its passwords are committed in `keystore/`. Rotate the key and remove it from git.
  - Create a Play upload key, kept out of git.
  - Fill in the Data Safety form.
- Unused dependency: `compose-charts` in `app/build.gradle.kts` and `libs.versions.toml`.
- The `.github`-flavor launcher ("True Calc GH") picks up the new icon on its next install.
- Nits:
  - The scientific keypad has a duplicate `( )` key alongside separate `(` and `)` keys.
  - Calorie values have no thousands grouping.
  - Settings has a "Notifications" heading above a single "Notifications" row.
  - The legacy `mipmap-*/ic_launcher.webp` files still use the old art. They are unused on minSdk 26.
- Device testing:
  - adb: `$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe`.
  - Install with `./gradlew :app:installPlayDebug`.
  - Package `com.brohit.truecalc`.

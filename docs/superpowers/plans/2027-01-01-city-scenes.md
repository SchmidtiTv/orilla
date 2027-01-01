# City Scenes and Frozen Water Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 31 cities get a scene of their own, and fresh water freezes when it snows at 0 °C or colder.

**Architecture:** Skymere's Apache-licensed brushes move to a package `cityart`, painting through an adapter on our `Scene`. `Landscape.LANDMARK` is a sixth landscape, worked out from the coordinates and never saved. `Scene` decides what is really painted (`landscape`) and whether the water is ice (`frozen`).

**Tech Stack:** Kotlin, Jetpack Compose, Gradle. No new dependencies.

**Spec:** `docs/superpowers/specs/2027-01-01-city-scenes-design.md`

## Global Constraints

- Nothing from Skymere's `LakeArt.kt`, `scene` package or shaders.
- `scene`, `landscape` and `cityart` do not depend on Android.
- Every file from Skymere starts with a notice: where it comes from, Apache 2.0, and that it was changed.
- Texts in English, Spanish and German.
- A landscape picked by hand always wins. Nothing new is saved or downloaded.
- No commits until the user asks.

## Review Focus

- A place saved with two decimals, or at the edge of a city's reach → still finds the right city (Task 1).
- 0.4 °C, which is shown as 0° → frozen, like any other 0° (Task 1).
- A very small widget → the normal landscape, never an unreadable city (Task 3).
- A landscape picked by hand in Paris → the picker still shows the city under “Auto” (Task 4).
- The sun passing behind a tower while the day plays → only the tower covers it (Task 3).

---

### Task 1: The cities and the freezing rule

**Files:** Create `src/dev/nonit0/orilla/cityart/City.kt`, `previews/Cities.kt`. Modify `scene/Scene.kt` (companion), `build.gradle.kts` (tool `cities`, output `build/cities.png`).

**Produces:** `enum class City(seed: Int, lat: Double, lon: Double, reachKm: Double, freshWater: Boolean, …)`, `City.at(lat: Double, lon: Double): City?`, `Scene.freezes(sky: Int, celsius: Double): Boolean`.

- [x] In `Cities.kt`, before drawing, `check` that: every city is found at its own coordinates rounded to two decimals; Versailles (48.80, 2.13) is Paris; Madrid (40.42, −3.70), Yokohama (35.44, 139.64) and (0, 0) are none; 19 cities have fresh water and 12 do not; `freezes(SNOW, 0.0)` and `freezes(SNOW, .4)` are true, `freezes(SNOW, 1.0)` and `freezes(RAIN, -3.0)` false.
- [x] `./gradlew cities` fails: `City` does not exist.
- [x] Write both. The closest city within reach wins. The rule rounds like the temperature on the screen.
- [x] `./gradlew cities` passes the checks.

### Task 2: Ice

**Files:** Modify `scene/Scene.kt`, `ui/home/Sheet.kt`, `weather/Weather.kt`.

**Produces:** `State.freezing: Boolean`, set by `Weather.snapshot` from the temperature in Celsius; `Scene.frozen: Boolean`.

- [x] `frozen` = `freezing`, not the skeleton, and the lake or a city with fresh water. `water()` paints ice then, as in the approved test, with stronger cracks by day. The rowboat goes on the far shore.
- [x] `Sheet.look` includes `frozen`.
- [x] `cities` also draws the lake and the coast in the snow at −4 °C: only the lake freezes.

### Task 3: The city scenes

**Files:** Create in `cityart`: `Canvas.kt` (adapter), `Basics.kt`, `Brush.kt`, `CityArt.kt`, `WorldArt.kt`, `IndiaArt.kt`, `LocalArt.kt`. Create `res/raw/skymere_license.txt`. Modify `landscape/Landscape.kt`, `scene/Scene.kt`, `scene/Falling.kt`, `ui/Painter.kt`, `ui/home/Sheet.kt`.

**Produces:** `Landscape.LANDMARK = 5` (`COUNT` stays 5), `State.city: City?`, `State.fallback: Int`, `Scene.landscape: Int`, `Scene.paintLandmark(city: City, n: Int)`.

- [x] `Scene.landscape` is `state.landscape`, except for a `LANDMARK` with a horizon under 36 rows, which is `state.fallback`. Everything that paints reads it instead of `state.landscape`.
- [x] Bring the brushes, without what the 31 cities do not use.
- [x] The adapter: four new materials; landmarks lit at night; snow on roofs, trees and hills; tinted hills never turn white without snow; “sky” cells give back the sky and let the sun through.
- [x] Placing: slender landmarks between the name and the temperature; wide ones shrink to stay below it; on narrow widgets, on the left. No boats on ice.
- [x] `cities` draws the 31 under five skies at the size of the app and in the widgets. Look at all of them and fix what is hidden or hard to read.

### Task 4: Choosing it

**Files:** Modify `weather/Weather.kt`, `ui/settings/LandscapePicker.kt`, `ui/settings/SettingsState.kt`, `ui/SettingsActivity.kt`, `res/values/strings.xml`, `res/values-es/strings.xml`, `res/values-de/strings.xml`.

**Produces:** `Weather.automaticLandscape` returns `LANDMARK` for a city; `SettingsActions.onOpenSkymere()`; texts `landscape_own` and `city_scenes_credit`.

- [x] `snapshot` always sets `state.city` and `state.fallback`, also with a landscape picked by hand.
- [x] The picker shows the city under “Auto” with `landscape_own`, and below it the credit, which opens `https://github.com/biplov13b/Skymere`.
- [x] `./gradlew assembleDebug lintDebug` passes.

### Task 5: README and the final check

- [x] README: what the fork adds, the cities, the ice, the tool `cities`, the package `cityart`, and the license of that part.
- [x] `landscapes` and `skies` before and after are the same image, except for ice.
- [x] On a phone: Paris and a normal place, the picker, the day playing.
- [x] On the phone: the three widget sizes on the home screen.
- [x] `./gradlew assembleRelease` passes, and the license is inside the APK.

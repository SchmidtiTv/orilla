# Weather

> **This is a fork of [Nonit0/orilla](https://github.com/Nonit0/orilla)**, rewritten in Kotlin and Jetpack Compose. The idea, the pixel art and most of what the app does come from there; [what this fork adds](#what-this-fork-adds) is listed below. It is also available [with the original name and icon](https://github.com/SchmidtiTv/orilla/releases/tag/v2.3-original).

![Twelve views of the widget: dawn, day, sunset, night, rain, fog, snow and storm](vista.png)

An Android widget that shows the weather in pixel art: a landscape that changes with the time of day, the sky and the phase of the moon. Data from Open-Meteo, with no API key and no AI.

There are five landscapes: lake, coast, city, meadow and desert. Each place gets the one that suits it, and you can change it by hand.

![The five landscapes by day, at sunset, at night, in the rain and in the snow](parajes.png)

The widget comes in three sizes and shows the phone's time.

![The three widget sizes: 2×2 and 4×4 with the city, 4×2 with the desert](widgets.png)

Tapping it opens the app, with the day hour by hour and advice on what to wear.

<p>
<img src="app.png" width="24%" alt="The app in Cádiz at sunset, with the lake">
<img src="app-ciudad.png" width="24%" alt="The app in Madrid, with the city">
<img src="app-desierto.png" width="24%" alt="The app in Merzouga, with the desert">
<img src="app-prado.png" width="24%" alt="The app in Madrid with the meadow, picked by hand">
</p>

## What this fork adds

Compared with version 2.3 of the original:

**In the scenes**

- **31 cities have a scene of their own**, with their landmarks: Agra, Ahmedabad, Amritsar, Bangalore, Barcelona, Cairo, Chennai, Delhi, Dubai, Hong Kong, Hyderabad, Istanbul, Jaipur, Kandy, Kawaguchiko (Mount Fuji), Kochi, Kolkata, London, Lucknow, Mumbai, New York, Paris, Pune, Rio de Janeiro, Rome, San Francisco, Singapore, Sydney, Tokyo, Udaipur and Varanasi. They come from [Skymere](https://github.com/biplov13b/Skymere) and are painted in the light and weather of this app. You can still pick another landscape by hand.
- **The water freezes** when it snows at 0 °C or less, on the lake and in the cities by a river or a lake. The sea does not.

**In the app**

- **The day plays smoothly.** It advances in steps of 5 minutes instead of 20, and the landscape, the light and the colors blend from one step into the next.
- **The sun and the moon cross the sky** while the day plays, rising and setting at the horizon behind the clouds and the landscape.
- **Live rain and snow.** They fall continuously, rain at 60 frames a second, and start, stop and slant with the wind little by little.
- **Places sorted by dragging**, with a handle in the settings. A screen reader offers to move them up or down instead.
- **German**, besides English and Spanish.
- **Rain in inches** in the rain card and the map, if you use miles.
- **Upstream alert.** A small button says how many commits of the original are not here yet, and opens them on GitHub. It can be turned off.

**In the widget**

- **The clock in the pixel font**, from Android 17 on.
- **Smoother rain**, with 16 frames instead of 4.

**Look**

- **A new name and icon**, with a monochrome version for themed icons. The other edition keeps the original ones.
- **The house by the lake**, redrawn with a front gable.

**Under the hood**

- All the code is in Kotlin, with English names, and the screens are in Jetpack Compose.
- It builds with Gradle, and the development version installs next to the regular one.
- The texts are in Android resources, ready to be translated.
- New versions come from the releases of this repo.

The features of the original up to 2.3 are ported by hand, among them the 24-hour or 12-hour clock, the alerts, renaming places, sharing the weather, the rain and cloud cards and the rain map. The only one left out is the “First” button in the list of places, because here they are dragged.

## Install

Download `orilla.apk` from [Releases](https://github.com/SchmidtiTv/orilla/releases/latest). It needs Android 8 or later. If you prefer the name and the icon of the original, take it from [Orilla 2.3](https://github.com/SchmidtiTv/orilla/releases/tag/v2.3-original) instead; Android treats both as the same app, so one replaces the other.

- The first time, Android asks for permission to install apps from the browser.
- If you have the app from Nonit0, uninstall it first: it is signed with another key.
- Play Protect may offer to scan it, because it is not on Google Play. Accept the scan and continue.
- The app has no ads and no accounts. Approximate location is optional, and the app only asks for it when you tap “Use my location”.

In the widget, the landscape opens the app, each bar shows its hour and the triangle plays the whole day. Until you choose a city, it shows Madrid. There are three sizes, 2×2, 4×2 and 4×4, and all three can be resized. The 2×2 one has no bars. The time in the widget is the phone's.

Temperatures are in °C or °F and wind is in km/h or mph depending on the phone's country; you can change this in “Places and settings”. There you can also choose a 24-hour or 12-hour clock; until you do, it is the one your phone uses.

Cars and people pass through the city, a goat grazes in the meadow and camels cross the desert. Each place gets its landscape based on whether there is sea or mountains nearby, how many people live there and how much it rains; you can pick another one by hand in “Places and settings”. A place in or near one of the 31 cities gets the scene of that city, except in very small widgets, where it could not be recognized.

The place you add with “Use my location” goes with you: when you open the app after moving more than 6 km (about 4 miles), it switches to the new place and its landscape.

You can save up to eight places. In the app, swipe the landscape to go from one to another; after the last one there is a “+” to add another. Each widget can show a different one. Swiping to another place in the app also changes the widget you opened it from, or the only one there is. Tap the name of the city to see them all together; there you can rename them (“Home”, “Work”) and drag them by the handle on the right to change their order.

If a storm, snow, rain or strong wind is coming in the next twelve hours, or if the air is bad, the app says so above the hours of the day. “Share the weather” sends it as text to the app you choose.

The rain and cloud cards show what goes with the hour you are looking at: sun up to 33 % of clouds, partly cloudy up to 66 % and cloudy from there; at night, the moon with its phase instead of the sun. Further down, the rain map covers the 200 × 200 km around the place for the next twelve hours, in millimeters (or inches) or in percent; it is downloaded when you tap its button.

The app and the widget follow the phone's language: English, Spanish or German, and English for any other language. On phones set to Catalan, Galician, Basque or Asturian, they are in Spanish.

## Update

When you open the app and there is a new version, a window appears with a button to update. You can leave it for later or skip that version. Android asks you to confirm the installation and, the first time, to let the app install others. On Android 12 or later it can also install new versions by itself: turn it on in “Places and settings” with “Install them automatically”, and allow it to install apps once. Play Protect may ask to scan a version the first time it sees it; if you decline, the app does not insist and leaves the button there. To find out whether there is a new version it asks GitHub, at most once an hour and only when you open it, or once a day if it installs them by itself; it does not send any of your data. With “Check on open: off” it only asks when you tap “Check for a new version”.

For the upstream alert, it asks GitHub at most once an hour, when you open the app; “Upstream alert: off” in “Places and settings” turns it off.

## Privacy

The app has no server of its own, no accounts, no ads and no statistics. The places and the settings are only stored on the phone. This is what goes out to the internet, always over HTTPS:

- To [Open-Meteo](https://open-meteo.com/en/terms): the coordinates of each place, rounded to two decimals (about 1 km), for the forecast and the air. The first time it also uses them for the height of the land around it and the rain of the last year, and sends the name of the place to find out how many people live there. When you load the rain map, it sends a grid of 49 points (7×7, about 200 × 200 km around the place, also rounded to two decimals) for the forecast of the next 12 hours and, the first time for each place, for the height of the land; from then on, it does so again when you open that place and its map is more than 20 minutes old. When you search for a city, it sends what you type. The name you give to a place never leaves the phone.
- To Android's map service (on most phones, Google's): your approximate location, only if you tap “Use my location” or if that place moves with you, to find out what the place is called.
- To GitHub: the question of whether there is a new version, and its download; and the question of whether the original project has changes to port, unless you turn that alert off.

As with any connection, those services see the IP address of the phone.

## Build

- `./gradlew installDebug` installs the development version on the connected phone, with its own ID, next to the regular one.
- `./build.sh` creates and signs `build/orilla.apk` and, with the original name and icon, `build/original/orilla.apk` (it uses the SDK from `ANDROID_HOME`, `local.properties` or `~/Android/Sdk`).
- The code is in `src/dev/nonit0/orilla`, organized by package: `scene` (the lake, what all landscapes share and the small drawings), `landscape` (the other four landscapes, one per file), `cityart` (the scenes of the cities), `weather` (downloads and reads the data), `places` (the saved places), `widget`, `update` (the half-hourly job and new versions) and `ui` (the screens, in Compose: `home`, the main one; `settings`; and `parts`, the shared buttons and frames).
- The texts are in `res/values/strings.xml` (English), `res/values-es/strings.xml` (Spanish) and `res/values-de/strings.xml` (German); the build copies the Spanish ones for Catalan, Galician, Basque and Asturian. Library versions are in `gradle/libs.versions.toml`.
- `scene`, `landscape` and `cityart` do not depend on Android. `./gradlew landscapes` draws all the landscapes in `build/landscapes.png`; `skies` draws every sky, `cities` checks and draws the cities with a scene of their own, `rainMap` a made-up rain map and `sprites` the small drawings, all without an emulator. `./gradlew assets` redraws the icon and the previews in the widget picker.
- To publish: raise `versionCode` and `versionName`, and create a `vX.Y` release with the file `orilla.apk`. The app reads the number from the tag. The edition with the original name and icon (what changes in it is in `original/res`) goes in another release, `vX.Y-original`, with `build/original/orilla.apk` and without marking it as the latest; publish both, because each edition updates from its own.
- After porting changes from the original project, set `PORTED` in `update/Upstream.kt` to its last ported commit, or the app will keep saying that they are missing.
- `clave.jks` and `clave.pass` do not go in the repo. Without them the installed app cannot be updated, so keep them safe.

## License

[MIT](LICENSE): you can use, change and share the code, also in another project, as long as you keep the notice with the name of Nonit0. The font is Soft Type and goes separately, under the OFL license (`LICENCIA-FUENTE.txt`).

The scenes of the cities, in `src/dev/nonit0/orilla/cityart`, are not under MIT: they are adapted from [Skymere](https://github.com/biplov13b/Skymere), by biplov13b, and stay under the Apache License 2.0 (`res/raw/skymere_license.txt`).

The alerts, renaming the places, sharing the weather and several checks when updating come from the ideas of [Javi-Quevedo](https://github.com/Javi-Quevedo) in [PR #1](https://github.com/Nonit0/orilla/pull/1) of the original project. The rain and cloud cards, the rain map and the speed improvements of 2.3 are also theirs ([#5](https://github.com/Nonit0/orilla/pull/5), [#6](https://github.com/Nonit0/orilla/pull/6) and [#7](https://github.com/Nonit0/orilla/pull/7)).

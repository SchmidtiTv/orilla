# City scenes and frozen water

Status: waiting for approval. Items marked **(call)** were decided while writing this and have not been discussed.

## Intent

Today every place gets one of five landscapes, so Paris, Tokyo and Jaipur can look the same. Well-known cities should have a scene of their own, as in [Skymere](https://github.com/biplov13b/Skymere), but in our light, weather and colors. When it snows and freezes, still water should turn to ice.

## Goals

- 31 cities with their own scene, in the app and in the widgets.
- It works by itself for places that are already saved, and a landscape picked by hand is respected.
- Ice on the lake and on the cities with fresh water.
- Skymere is credited and its license is respected.

## Not in this version

- Towns built from local landmarks and houses. They need the country and the climate of each place, and come later as a project of their own.
- Cars, people or animals in the city scenes.
- Ice that stays after the snow stops.
- Skymere's four scenes per city.

## It would be a failure if

- the temperature, the name or the hours became harder to read;
- a landscape picked by hand changed by itself;
- anything under the chatcn license ended up in this repo.

## Approaches

1. **Port Skymere's city art (picked).** It paints cell by cell with a material and a brightness, like our `Scene.put`, so an adapter is enough. All 31 cities at once, at the price of adapting code written in another style.
2. **Draw our own landmarks.** They would match our style exactly, but each one has to be designed, and there would only be a few for a long time.

A test with the first approach drew all 31 cities by day, and Tokyo, Paris and Jaipur in every light and widget size. A frame took 0.6 to 0.7 ms on a Mac, against 0.5 ms for our coast.

## The cities

Skymere has the center of each city and how far its scene reaches (10 to 25 km, in `data/Place.kt`). We take both, and pick the closest city within reach.

| Water | Cities |
|---|---|
| Fresh, can freeze (19) | Agra, Ahmedabad, Amritsar, Bangalore, Cairo, Delhi, Hyderabad, Jaipur, Kandy, Kawaguchiko, Kolkata, London, Lucknow, Paris, Pune, Rome, Tokyo, Udaipur, Varanasi |
| Sea, never freezes (12) | Barcelona, Chennai, Dubai, Hong Kong, Istanbul, Kochi, Mumbai, New York, Rio de Janeiro, San Francisco, Singapore, Sydney |

Tokyo counts as fresh water, for the river, because that is how it was tested. **(call)**

## Choosing the scene

- The city is worked out from the saved coordinates each time. Nothing new is saved or downloaded, and it does not depend on the language or on the name given to the place.
- Picked by hand: that landscape. Otherwise: the city's scene if there is one, and if not, the automatic landscape as now.
- The picker keeps its six options. For these cities, “Auto” shows the city's scene in its thumbnail, and the text above says that the city has a scene of its own. A seventh option would do the same as “Auto”. **(call)**
- New texts in English, Spanish and German.

## Drawing

- A new package, `cityart`, without Android dependencies, holds the drawings and the adapter. It brings only what the 31 cities use: from `Brush`, `CityArt`, `WorldArt`, `IndiaArt`, and the helpers they need from `LocalArt` and `ArtMap`. That is about 1,500 lines at most.
- The city scene is a new value of `Landscape`, after the five, and `Scene.State` also says which city it is. With a value of its own, what depends on the other landscapes (traffic, goats, rain without ripples) stays out. It does not count in `COUNT`, so it is not offered as a landscape for other places.
- The sky, the sun, the clouds, the water and its reflections, the rain, the snow, the fog, the temperature and the bars are ours.
- Four new materials, each with its 6 tones: red, pink, gold and green stone.
- `Sheet.look` has to include the city and whether the water is frozen, so that the app blends between them.

What the test showed has to be fixed:

- **Temperature:** the main landmark must not be hidden by it. Skylines and hills may pass behind. Landmarks move left or shrink, city by city where needed; Mount Fuji, the Burj Khalifa and the palace in Jaipur are known cases.
- **2×2 widget:** the landmark goes on the left. Where there is too little height to recognize it (about 80 rows; the drawings decide the exact limit), the widget shows the normal landscape.
- **Night:** landmarks are lit, clearly brighter than the buildings around them.
- **Snow:** it settles on roofs, trees and hills.
- **Jaipur:** no loose bright dots on the hills.

## Ice

- The water freezes when the sky is snow and it is 0 °C or colder at the hour that is showing. It has to be decided in Celsius, before converting: `State.degrees` is in the unit the user chose.
- It applies to our lake and the cities with fresh water. Our coast and the cities by the sea keep open water.
- It looks as in the last test: still and pale, with patches of snow and a faint reflection. The cracks are a little stronger by day.
- On our lake the rowboat is pulled up on the shore. In the city scenes, boats are left out while it is frozen. **(call)**
- In the app it fades in and out like any other change of weather. In the widget it changes with the hour.

## License

- By Skymere's notices, the city art is under Apache 2.0. `LakeArt.kt`, the `scene` package and the shaders come from chatcn, which is not open source: nothing is copied from them.
- Every file that comes from Skymere says so at the top, and that it was changed.
- The Apache license and Skymere's notice for its own code go in the repo and inside the app. **(call)**
- The README credits Skymere, lists the city scenes and the ice under “What this fork adds”, and says that this part is Apache 2.0 and not MIT. The settings get a line of credit that opens Skymere's page. **(call)**

## Checking it

- `./gradlew cities`, like `landscapes`, draws every city under every sky and in every widget size. All 31 are looked at.
- The same tool stops with an error if a city is not found at its own coordinates, if a place outside its reach gets its scene, or if the freezing rule fails at 0 °C, 1 °C, 32 °F or by the sea. The project has no automated tests, and this does not add a test library. **(call)**
- `./gradlew landscapes` and `skies` before and after: the five landscapes only change where there is ice.
- On an emulator or a phone: a city and a normal place, the picker, playing the day through snow, and the three widgets.

## Left to the builder

File layout within `cityart`, the exact colors and positions, and the limit for the smallest widget.

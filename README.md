# Orilla

![Doce vistas del widget: amanecer, día, atardecer, noche, lluvia, niebla, nieve y tormenta](vista.png)

Widget de Android con el tiempo en pixel art: un paisaje que cambia según la hora, el cielo y la fase de la luna. Datos de Open-Meteo, sin clave ni IA.

Hay cinco paisajes: lago, costa, ciudad, prado y desierto. Cada sitio coge el suyo, y se puede cambiar a mano.

![Los cinco paisajes de día, al atardecer, de noche, con lluvia y con nieve](parajes.png)

El widget va en tres tamaños y lleva la hora del móvil.

![Los tres tamaños del widget: 2×2 y 4×4 con la ciudad, 4×2 con el desierto](widgets.png)

Al tocarlo se abre la app, con el día por horas y un consejo de abrigo.

<p>
<img src="app.png" width="24%" alt="La app en Cádiz al atardecer, con el lago">
<img src="app-ciudad.png" width="24%" alt="La app en Madrid, con la ciudad">
<img src="app-desierto.png" width="24%" alt="La app en Merzouga, con el desierto">
<img src="app-prado.png" width="24%" alt="La app en Madrid con el prado, elegido a mano">
</p>

## Instalar

Descarga `orilla.apk` desde [Releases](https://github.com/Nonit0/orilla/releases/latest). Hace falta Android 8 o posterior.

- La primera vez, Android pide permiso para instalar apps desde el navegador.
- Play Protect puede ofrecer analizarla, porque no está en Google Play. Acepta el análisis y sigue.
- La app no lleva anuncios ni cuentas. La ubicación aproximada es opcional y solo se pide al pulsar «Usar mi ubicación».

En el widget, el paisaje abre la app, cada barra enseña su hora y el triángulo recorre el día entero. Sin elegir ciudad sale Madrid. Hay tres tamaños, 2×2, 4×2 y 4×4, y los tres se pueden estirar. El de 2×2 va sin barras. La hora del widget es la del móvil, en 12 o 24 horas según lo tengas puesto.

Las temperaturas salen en °C o en °F y el viento en km/h o en mph según el país del móvil; se cambia en «Sitios y ajustes».

En la ciudad pasan coches y gente, en el prado pasta una cabra y por el desierto cruzan camellos. Cada sitio coge el suyo según tenga cerca mar o montañas, cuánta gente viva y lo que llueva; en «Sitios y ajustes» se puede poner otro a mano.

El sitio que añades con «Usar mi ubicación» va contigo: al abrir la app, si te has movido más de 6 km, cambia al lugar nuevo y a su paisaje.

Puedes guardar hasta ocho sitios. En la app se pasa de uno a otro deslizando el paisaje; pasado el último sale un «+» para añadir otro. Cada widget puede enseñar uno distinto. Al deslizar a otro sitio en la app cambia el widget desde el que se abrió, o el único que haya. Al tocar el nombre de la ciudad se ven todos juntos.

La app y el widget salen en el idioma del móvil: castellano o, con cualquier otro, inglés. Con el móvil en catalán, gallego, euskera o asturiano salen en castellano.

## Actualizar

Al abrir la app, si hay versión nueva sale una ventana con un botón para actualizar. Se puede dejar para luego o callar esa versión. Android pide confirmar la instalación y, la primera vez, dejar que Orilla instale apps. Con Android 12 o posterior también puede instalarla sola: se activa en Ajustes, «Instalarlas solas», y hay que permitir una vez que Orilla instale apps. Play Protect puede pedir analizarla la primera vez que ve una versión; si se rechaza, la app no insiste y deja el botón. Para saber si hay versión nueva pregunta a GitHub, como mucho una vez por hora y solo al abrirla, o una vez al día si se instala sola; no manda ningún dato tuyo. Quien tenga la 1.5 debe instalar la 1.5.1 a mano.

## Compilar

- `./gradlew installDebug` instala la versión de desarrollo en el móvil conectado, con su propio identificador, al lado de la normal.
- `./build.sh` genera `build/orilla.apk` firmado (usa el SDK de `ANDROID_HOME`, de `local.properties` o de `~/Android/Sdk`).
- El código está en `src/dev/nonit0/orilla`, por paquetes: `scene` (el lago, lo común a todos y los dibujos pequeños), `landscape` (los otros cuatro paisajes, uno por archivo), `weather` (baja y lee los datos), `places` (los sitios guardados), `widget`, `update` (el trabajo de cada media hora y las versiones nuevas) y `ui` (las pantallas).
- `scene` y `landscape` no dependen de Android. `./gradlew landscapes` saca todos los paisajes en `build/landscapes.png`; `skies`, todos los cielos, y `sprites`, los dibujos pequeños, sin emulador. `./gradlew assets` rehace el icono y las vistas previas del selector de widgets.
- Para publicar: subir `versionCode` y `versionName`, y crear un release `vX.Y` con el archivo `orilla.apk`. La app lee el número de la etiqueta.
- `clave.jks` y `clave.pass` no van al repo. Sin ellas no se puede actualizar la app instalada: hay que guardarlas.
- La letra es Soft Type, con licencia OFL (`LICENCIA-FUENTE.txt`).

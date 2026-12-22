# Voley Pizarra

App Android sencilla (Java puro, sin dependencias) con tres herramientas:

- **Marcador**: partido al mejor de 3 o 5 sets, sets a 25 (decisivo a 15)
  con diferencia de 2, nombres y colores de equipo editables, deshacer,
  vibración opcional y persistencia del partido en curso.
- **Pizarra de jugadas** (vertical): campo completo 18×9 m de abajo
  hacia arriba, con red horizontal en el centro y líneas de 3 m,
  6 contra 6 jugadores con banquillo en franja lateral,
  botones abajo y ayuda «?» con cómo usar cada función,
  balón, flechas rectas y trazo libre (color y grosor), iconos de saque,
  recepción, colocación, golpeo y bloqueo desde el menú que se abre al
  tocar un jugador, deshacer/rehacer, jugadas
  guardadas con nombre y exportación a PNG (galería o compartir).
- **Técnica**: fichas de las acciones del voley paso a paso, cada paso con
  su ilustración anime original (en `res/drawable-nodpi/`, sin conexión).

## Versión web

La misma app en el navegador, sin instalar el APK, en
<https://elthamare.github.io/Voley-Pizarra/web/> (GitHub Pages desde la
raíz de la rama `main`). HTML/CSS/JS sin dependencias en `web/`
(`index.html`, `styles.css`, `app.js`, `logic.js`, `icons.js`,
`technique-data.js`), con manifest y service worker para instalarla
como PWA y usarla sin conexión. Las ilustraciones de Técnica se
referencian desde `../res/drawable-nodpi/`, sin duplicarlas.

Equivale a la 1.7: marcador (con botón «−», vibración y pantalla
encendida donde el navegador lo permite), pizarra vertical con menú de
acciones al tocar un jugador y pulsación larga para moverlo, y las diez
fichas de Técnica. Los datos (partido en curso y jugadas guardadas) se
guardan en el `localStorage` de cada navegador, independientes de los
del APK.

Para probarla en local hay que servir la raíz del proyecto (para que
`../res/...` resuelva), por ejemplo:

```bash
python3 -m http.server 8000
# abrir http://localhost:8000/web/
```

Tests de la lógica web (Node, sin dependencias):

```bash
node web/test/logic.test.js
```

## Novedades de la 1.7

Nuevo gesto de acciones en la pizarra:

- Desaparecen los botones de acción (saque, recepción, colocación,
  golpeo, bloqueo) de la barra inferior. En modo Mover, un toque
  corto en un jugador abre un menú flotante sobre él con las cinco
  acciones (pictograma y nombre); al elegir una, el menú se cierra
  y el icono aparece a su lado, en hueco libre con las reglas de
  siempre. Cada jugador puede tener varias acciones: los iconos
  quedan sueltos y no siguen al jugador. El menú se voltea y se
  desplaza para quedar siempre entero dentro de la pantalla,
  también con jugadores en esquinas, junto a la red, en la línea
  de fondo o en el banquillo. Tocar otro jugador mueve el menú a
  ese jugador; tocar fuera, tocar el mismo jugador o pulsar atrás
  lo cierra. Solo en modo Mover: con Flecha, Trazo o Borrar, tocar
  un jugador hace lo de esa herramienta.
- Mover un jugador pasa a ser con pulsación larga corta (280 ms,
  solo para jugadores): al cumplirse vibra un instante (según el
  ajuste de vibración del marcador) y el jugador se resalta, y a
  partir de ahí se arrastra como hasta ahora (mitad propia,
  banquillo, iconos apartados al soltar, deshacer). Si el dedo se
  mueve antes de cumplirse, el gesto se cancela: ni menú ni
  movimiento. El balón y los iconos ya colocados se siguen
  moviendo con arrastre directo. En el banquillo, mismo gesto:
  toque para el menú y pulsación larga para sacarlos.
- La barra inferior queda en tres filas más holgadas (modos y «?»
  fijo; color, grosor y deshacer/rehacer; limpiar, posiciones
  iniciales, guardar, jugadas y exportar), todo abajo y sin
  títulos. La ayuda «?» se actualiza con el gesto nuevo.
- La lógica pura del gesto y de la posición del menú está en
  `BoardGesture`, con tests en `test/BoardGestureTest.java`.
  Previsualización con el menú abierto (también en la esquina del
  banquillo) en `pizarra-menu-preview.png`
  (`test/MenuPreview.java`). Jugadas guardadas y estado de la 1.6
  compatibles sin migración; marcador y Técnica intactos.

## Novedades de la 1.6

La pizarra de jugadas pasa a modo vertical:

- Campo orientado de abajo hacia arriba: el equipo que antes estaba
  a la izquierda queda en la mitad de abajo y el de la derecha en la
  de arriba, con la red horizontal en el centro. Las coordenadas
  internas y el formato de jugadas guardadas no cambian (rotación
  solo de dibujo y de entrada táctil, en `BoardLayout`), así que las
  jugadas y el estado de la 1.5 se cargan sin migración y se ven
  igual pero en vertical. La exportación PNG también es vertical.
- Banquillo en franja vertical estrecha a la derecha del campo, a
  todo su alto, con su etiqueta en vertical. Aparcar y desaparcar
  es un arrastre lateral directo desde cualquiera de las dos
  mitades, sin cruzar la contraria; la ficha sigue al dedo a la
  misma altura al entrar y salir de la franja.
- Todos los menús y botones abajo, en tres filas compactas
  deslizables de lado (modos e iconos; color, grosor y
  deshacer/rehacer; limpiar, posiciones iniciales, guardar, jugadas
  y exportar), sin textos de título en la pantalla para dejar el
  máximo alto al campo.
- Botón de ayuda «?» fijo a la derecha de la primera fila: abre un
  diálogo con scroll que explica cada función y botón (mover y
  banquillo, flecha, trazo, color y grosor, iconos de acción,
  borrar, deshacer/rehacer, limpiar, posiciones iniciales,
  guardar/cargar/borrar jugadas y exportar/compartir).
- Todo lo de la 1.5 sigue igual en vertical: mitad propia sin
  invadir, flechas y trazos siempre encima, iconos pictograma sin
  superposiciones y jugadores grandes. Marcador y Técnica no
  cambian.
- Previsualización del diseño en `pizarra-vertical-preview.png`,
  dibujada con AWT desde la misma transformación `BoardLayout` y
  la geometría de iconos `IconArt` (`test/BoardPreview.java`).

## Novedades de la 1.5

Pizarra de jugadas:

- Cada equipo queda en su mitad: la ficha completa no cruza la red
  al arrastrarla (se pega a ella y desliza en vertical). El
  banquillo lateral sigue admitiendo jugadores de ambos equipos con
  un arrastre directo: la ficha espera en el borde (red o entrada
  del banquillo) mientras el dedo atraviesa la mitad contraria y
  entra en cuanto el dedo llega a una zona permitida, sin invadir
  nunca la mitad contraria ni quedarse atascada en las esquinas.
  Las jugadas guardadas con jugadores en la mitad contraria se
  sanean al cargarlas llevándolos al borde de su mitad (el
  banquillo se respeta).
- Las flechas rectas y los trazos a mano alzada se dibujan siempre
  encima de todo lo demás (campo, iconos, jugadores y balón),
  también el trazo en curso y en la exportación PNG.
- Iconos de acción nuevos: no hay una simbología oficial de
  acciones para pizarras, así que los símbolos anteriores se
  sustituyen por pictogramas dibujados con Canvas (saque: balón en
  arco punteado desde la línea de fondo; recepción: plataforma de
  antebrazos; colocación: cestita de manos sobre la cabeza;
  golpeo: mano que remata con flecha hacia abajo; bloqueo: manos
  sobre la red), con la letra S/R/C/G/B como distintivo pequeño en
  una esquina. Los botones de la barra muestran el mismo
  pictograma junto a su etiqueta. La geometría es pura
  (`IconArt`) y la lámina `iconos-preview.png` la dibuja con AWT
  desde el mismo código (`test/IconPreview.java`).
- Jugadores ligeramente más grandes (radio 0,42 -> 0,50 m, +19 %)
  para moverlos mejor, con la zona de toque y los límites
  ajustados; el balón crece lo mínimo (0,34 -> 0,36 m).

Marcador:

- Botón pequeño «−» junto a la puntuación de cada equipo para
  restar un punto del set en curso si hay un despiste. No suma al
  tocarlo, no baja de 0 y queda deshabilitado a 0 o con el partido
  terminado. Restar nunca reabre sets cerrados ni toca su
  historial, y tampoco cierra un set aunque deje el objetivo con
  diferencia de 2 (el cierre solo se comprueba al sumar). La resta
  queda en el historial de acciones, así que Deshacer la revierte,
  y se guarda con el partido (las cadenas antiguas solo con sumas
  se siguen leyendo). Vibración doble muy breve al restar, distinta
  de la de sumar, si está activada.

## Novedades de la 1.4

El apartado Técnica crece de 6 a 10 fichas: se añaden plancha, saque
flotante en salto, recepción alta (de dedos) y dejada (finta), con el
mismo formato de 6 pasos ilustrados anime originales por ficha (24
paneles nuevos en `res/drawable-nodpi/tecnica_*.jpg`, 60 en total).
Orden de la lista: saque, saque flotante en salto, saque en salto,
recepción, recepción alta, colocación, remate, dejada, bloqueo y
plancha.

## Novedades de la 1.3

Las ilustraciones de palitos del apartado Técnica se sustituyen por
ilustraciones anime originales (personaje propio con uniforme naranja y
negro), una por paso: 36 paneles en `res/drawable-nodpi/tecnica_*.jpg`.
La lista y la cabecera de cada ficha usan el panel del contacto. Los
textos de los pasos no cambian. Se retiran `TechniqueArt` y
`TechniqueView`.

## Novedades de la 1.2

Nuevo apartado **Técnica**, al mismo nivel que Marcador y Pizarra, con
6 fichas: saque, saque en salto, recepción, colocación, remate y bloqueo.
Cada ficha lleva cabecera ilustrada, 6 pasos numerados (ilustración +
título + explicación breve) y una clave o error típico al final. Las
ilustraciones son figuras de palitos vectoriales dibujadas con Canvas a
partir de poses definidas por articulaciones (`TechniqueArt`), con balón,
red o línea cuando aplica y flechas de movimiento/trayectoria; respetan
el tema claro/oscuro.

## Novedades de la 1.1

Los iconos de acción ya no pueden superponerse con jugadores, el balón
ni entre ellos. Al tocar cerca de un jugador, el icono se coloca
automáticamente en un hueco libre pegado a él (hacia el lado tocado);
lejos de jugadores se coloca donde se toca, desplazándose al hueco
libre más cercano si caería encima de algo. Lo mismo al arrastrar un
icono. Si se suelta un jugador (también en el banquillo) o el balón
encima de un icono, el icono se mueve a un hueco libre al lado y, si
no hay hueco, se elimina. Cada acción sigue siendo un solo paso de
deshacer/rehacer, y las jugadas guardadas con la 1.0 se recolocan con
la misma regla al cargarlas.

Paquete `com.ithmn.voleypizarra`, minSdk 26, targetSdk 34.
Único permiso: `VIBRATE`.

## Recompilar

Requisitos: JDK 17 y Android SDK con `platforms;android-34` y
`build-tools;34.0.0` en `~/workspace/android-sdk`
(o define `ANDROID_SDK_ROOT`).

```bash
./build.sh        # genera voley-pizarra.apk firmado en debug
```

El script usa `aapt2`, `javac`, `d8`, `zipalign` y `apksigner`
(sin Gradle). La clave de firma debug se genera en `debug.keystore` (raíz del
proyecto) la primera vez y se reutiliza en cada compilación; si se
borra, se crea otra y Android pedirá desinstalar la versión anterior
antes de instalar la nueva.

## Tests (JVM, sin Android)

```bash
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/Match.java test/MatchTest.java
java -cp /tmp/vp-test MatchTest
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/IconPlacement.java test/IconPlacementTest.java
java -cp /tmp/vp-test IconPlacementTest
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/IconPlacement.java src/com/ithmn/voleypizarra/PlayerBounds.java test/PlayerBoundsTest.java
java -cp /tmp/vp-test PlayerBoundsTest
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/IconArt.java test/IconPreview.java
java -Djava.awt.headless=true -cp /tmp/vp-test IconPreview iconos-preview.png
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/IconPlacement.java src/com/ithmn/voleypizarra/PlayerBounds.java src/com/ithmn/voleypizarra/BoardLayout.java test/BoardLayoutTest.java
java -cp /tmp/vp-test BoardLayoutTest
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/IconPlacement.java src/com/ithmn/voleypizarra/PlayerBounds.java src/com/ithmn/voleypizarra/BoardLayout.java src/com/ithmn/voleypizarra/IconArt.java test/IconPreview.java test/BoardPreview.java
java -Djava.awt.headless=true -cp /tmp/vp-test BoardPreview pizarra-vertical-preview.png
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/BoardGesture.java test/BoardGestureTest.java
java -cp /tmp/vp-test BoardGestureTest
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/IconPlacement.java src/com/ithmn/voleypizarra/PlayerBounds.java src/com/ithmn/voleypizarra/BoardLayout.java src/com/ithmn/voleypizarra/BoardGesture.java src/com/ithmn/voleypizarra/IconArt.java test/IconPreview.java test/MenuPreview.java
java -Djava.awt.headless=true -cp /tmp/vp-test MenuPreview pizarra-menu-preview.png
javac -encoding UTF-8 -d /tmp/vp-test src/com/ithmn/voleypizarra/TechniqueData.java test/TechniqueDataTest.java
java -cp /tmp/vp-test TechniqueDataTest
```

## Instalar en el móvil

Copia `voley-pizarra.apk` al teléfono (o ábrelo desde el chat/archivos),
toca el archivo y acepta permitir la instalación desde esa app cuando
Android lo pida. Al ser una firma debug fuera de Play Store, puede
aparecer un aviso de Play Protect: elige «Instalar de todas formas».

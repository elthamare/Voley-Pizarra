/*
 * Voley Pizarra — lógica pura de la versión web.
 *
 * Puerto fiel de las clases Java sin dependencias de Android:
 *   src/com/ithmn/voleypizarra/{Match,PlayerBounds,IconPlacement,
 *                               BoardLayout,BoardGesture,BoardState}.java
 *
 * Funciona en el navegador (global `VoleyLogic`) y en Node
 * (`module.exports`). Los colores son strings CSS (p. ej. '#rrggbb')
 * en vez de enteros de Android.
 *
 * Coordenadas de campo en metros: campo x 0..18, y 0..9, red en
 * x=9; banquillo x 18.7..21.3. Jugadores 0-5 equipo A (izquierda,
 * mitad de abajo en la vista vertical), 6-11 equipo B.
 */
(function (global) {
  'use strict';

  // Radios de las fichas (metros), como en IconPlacement.java.
  var PLAYER_R = 0.5;
  var BALL_R = 0.36;
  var ICON_R = 0.46;

  function clamp(v, lo, hi) {
    return Math.max(lo, Math.min(hi, v));
  }

  // ----------------------------------------------------------------
  // Match: puntuación de un partido (puerto de Match.java)
  //
  // Partido al mejor de 3 o de 5 sets. Sets a 25 con diferencia
  // mínima de 2 y sin techo; el set decisivo (3.º o 5.º) a 15 con
  // diferencia de 2. El estado se deriva reproduciendo la secuencia
  // de acciones (sumar o restar un punto), así deshacer es quitar
  // la última acción, también si fue una resta.
  // ----------------------------------------------------------------
  class Match {
    // Valores devueltos por addPoint().
    static NONE = 0;
    static SET_WON = 1;
    static MATCH_WON = 2;

    /**
     * @param {number} format 3 o 5 (cualquier otro valor cuenta como 3)
     * @param {string} nameA nombre del equipo A
     * @param {string} nameB nombre del equipo B
     * @param {string} colorA color CSS del equipo A, p. ej. '#1565c0'
     * @param {string} colorB color CSS del equipo B
     */
    constructor(format, nameA, nameB, colorA, colorB) {
      this.format = (format === 5) ? 5 : 3;
      this.names = [nameA, nameB];
      this.colors = [colorA, colorB];
      // Acciones: 0/1 = punto para A/B; 2/3 = resta un punto a A/B.
      this.actions = [];

      // Estado derivado (se recalcula en _recompute()).
      this.closedSets = []; // arrays [puntosA, puntosB]
      this.currentA = 0;
      this.currentB = 0;
      this.setsA = 0;
      this.setsB = 0;
      this.finished = false;
      this.winner = -1;

      this._recompute();
    }

    setsToWin() {
      return Math.floor(this.format / 2) + 1;
    }

    /** Puntos objetivo del set en curso (25, o 15 en el decisivo). */
    currentTarget() {
      var setIndex = this.closedSets.length; // 0-based
      return (setIndex === this.format - 1) ? 15 : 25;
    }

    currentSetNumber() {
      return Math.min(this.closedSets.length + 1, this.format);
    }

    /**
     * Añade un punto al equipo (0 o 1).
     * @returns {number} 0 nada, 1 set ganado, 2 partido ganado
     */
    addPoint(team) {
      if (this.finished) return Match.NONE;
      this.actions.push(team);
      this._recompute();
      if (this.finished) return Match.MATCH_WON;
      // Si el último punto cerró un set, el marcador actual está a
      // 0-0 y hay un set cerrado.
      if (this.currentA === 0 && this.currentB === 0 &&
          this.closedSets.length > 0) return Match.SET_WON;
      return Match.NONE;
    }

    /**
     * Resta un punto del set en curso a ese equipo, para corregir un
     * despiste. No reabre sets cerrados ni toca su historial: si el
     * equipo está a 0 en el set actual (incluido justo tras cerrarse
     * un set) o el partido ya terminó, no hace nada y devuelve
     * false. Restar tampoco cierra un set aunque deje diferencia de
     * 2 con el objetivo alcanzado (p. ej. 25-24 -> 25-23): el cierre
     * solo se comprueba al sumar. La resta queda en el historial de
     * acciones, así que deshacer la revierte como cualquier punto.
     */
    subtractPoint(team) {
      if (!this.canSubtract(team)) return false;
      this.actions.push(team + 2);
      this._recompute();
      return true;
    }

    canSubtract(team) {
      if (this.finished) return false;
      return (team === 0 ? this.currentA : this.currentB) > 0;
    }

    /** Revierte la última acción, aunque hubiera cerrado set o partido. */
    undo() {
      if (this.actions.length === 0) return false;
      this.actions.pop();
      this._recompute();
      return true;
    }

    canUndo() {
      return this.actions.length > 0;
    }

    _recompute() {
      this.closedSets = [];
      this.currentA = 0;
      this.currentB = 0;
      this.setsA = 0;
      this.setsB = 0;
      this.finished = false;
      this.winner = -1;
      for (var i = 0; i < this.actions.length; i++) {
        var action = this.actions[i];
        if (this.finished) break;
        if (action >= 2) {
          // Resta sobre el set en curso; nunca bajo cero y sin
          // comprobar cierre de set (solo se cierra al sumar).
          if (action === 2) this.currentA = Math.max(0, this.currentA - 1);
          else this.currentB = Math.max(0, this.currentB - 1);
          continue;
        }
        if (action === 0) this.currentA++; else this.currentB++;
        var target = (this.closedSets.length === this.format - 1) ? 15 : 25;
        var hi = Math.max(this.currentA, this.currentB);
        var diff = Math.abs(this.currentA - this.currentB);
        if (hi >= target && diff >= 2) {
          this.closedSets.push([this.currentA, this.currentB]);
          if (this.currentA > this.currentB) this.setsA++; else this.setsB++;
          this.currentA = 0;
          this.currentB = 0;
          if (this.setsA >= this.setsToWin() ||
              this.setsB >= this.setsToWin()) {
            this.finished = true;
            this.winner = (this.setsA > this.setsB) ? 0 : 1;
          }
        }
      }
    }

    /**
     * Serializa las acciones como cadena de dígitos '0'..'3'
     * (0/1 sumar a A/B, 2/3 restar a A/B). Las cadenas guardadas por
     * versiones anteriores solo traen '0'/'1' y se leen igual.
     */
    pointsToString() {
      return this.actions.join('');
    }

    loadPoints(s) {
      this.actions = [];
      if (s != null) {
        s = String(s);
        for (var i = 0; i < s.length; i++) {
          var c = s.charCodeAt(i) - 48; // '0'
          if (c >= 0 && c <= 3) this.actions.push(c);
        }
      }
      this._recompute();
    }
  }

  // ----------------------------------------------------------------
  // PlayerBounds: límites de movimiento (puerto de PlayerBounds.java)
  //
  // Cada equipo queda en su mitad: la ficha completa (borde
  // incluido) no cruza la línea de red (x=9). Equipo izquierdo (A):
  // centro x <= 9 - radio. Equipo derecho (B): centro x >= 9 +
  // radio. Se mantienen los límites generales del centro
  // (x -0.3..21.4, y -0.5..9.5), así que se puede salir por detrás
  // de la línea de fondo propia (zona de saque) y por los laterales.
  //
  // Excepción: el banquillo lateral (x 18.7..21.3) admite jugadores
  // de ambos equipos. Al arrastrar, la ficha no atraviesa la mitad
  // contraria: si el dedo entra en ella, la ficha se queda pegada
  // al borde por el que venía (la red si venía de su mitad, la
  // entrada del banquillo si venía del banquillo) deslizándose en
  // vertical, y en cuanto el dedo llega a una zona permitida (su
  // mitad o el banquillo) la ficha entra en ella.
  // ----------------------------------------------------------------
  var PlayerBounds = (function () {
    var NET_X = 9;
    // Límites generales del centro.
    var MIN_X = -0.3, MAX_X = 21.4;
    var MIN_Y = -0.5, MAX_Y = 9.5;
    // Banquillo dibujado: x 18.7..21.3, y 0..9. Se admite el centro
    // desde que la ficha toca el banquillo (18.7 - radio).
    var BENCH_X0 = 18.7;
    var BENCH_CENTER_MIN_X = BENCH_X0 - PLAYER_R; // 18.2

    /** ¿Está ese centro en la zona del banquillo? */
    function isBench(x, y) {
      return x >= BENCH_CENTER_MIN_X;
    }

    /** ¿Puede estar ahí un jugador de ese equipo? left = equipo A. */
    function isAllowed(left, x, y) {
      if (x < MIN_X || x > MAX_X || y < MIN_Y || y > MAX_Y) return false;
      if (isBench(x, y)) return true;
      return left ? x <= NET_X - PLAYER_R
                  : x >= NET_X + PLAYER_R;
    }

    /**
     * Posición resultante de arrastrar un jugador hacia (dx, dy)
     * viniendo de (px, py). Devuelve [x, y] siempre dentro de la
     * zona permitida de su equipo (o el banquillo).
     */
    function clampDrag(left, dx, dy, px, py) {
      var x = clamp(dx, MIN_X, MAX_X);
      var y = clamp(dy, MIN_Y, MAX_Y);
      if (left) {
        var ownEdge = NET_X - PLAYER_R;
        if (x > ownEdge && x < BENCH_CENTER_MIN_X) {
          // Mitad contraria: pegado al borde por el que venía. Si
          // venía de una posición ya ilegal (datos viejos sin
          // sanear), se pega al borde más cercano.
          if (px >= BENCH_CENTER_MIN_X) {
            x = BENCH_CENTER_MIN_X;
          } else if (px <= ownEdge) {
            x = ownEdge;
          } else {
            x = (x - ownEdge < BENCH_CENTER_MIN_X - x)
                ? ownEdge : BENCH_CENTER_MIN_X;
          }
        }
      } else {
        var rightEdge = NET_X + PLAYER_R;
        if (x < rightEdge) x = rightEdge;
      }
      return [x, y];
    }

    /**
     * Sanea posiciones guardadas por versiones anteriores: quien
     * esté en la mitad contraria pasa al borde de su mitad junto a
     * la red, con la misma y; quien esté en el banquillo se queda.
     * También recorta a los límites generales. Muta el array de
     * jugadores [x, y] (0-5 equipo izquierdo, 6-11 derecho) y lo
     * devuelve.
     */
    function sanitize(players) {
      for (var i = 0; i < players.length; i++) {
        var left = i < 6;
        var x = clamp(players[i][0], MIN_X, MAX_X);
        var y = clamp(players[i][1], MIN_Y, MAX_Y);
        if (!isBench(x, y)) {
          if (left) x = Math.min(x, NET_X - PLAYER_R);
          else x = Math.max(x, NET_X + PLAYER_R);
        }
        players[i][0] = x;
        players[i][1] = y;
      }
      return players;
    }

    return {
      NET_X: NET_X,
      MIN_X: MIN_X, MAX_X: MAX_X,
      MIN_Y: MIN_Y, MAX_Y: MAX_Y,
      BENCH_X0: BENCH_X0,
      BENCH_CENTER_MIN_X: BENCH_CENTER_MIN_X,
      isBench: isBench,
      isAllowed: isAllowed,
      clampDrag: clampDrag,
      sanitize: sanitize
    };
  })();

  // ----------------------------------------------------------------
  // IconPlacement: iconos sin superposiciones
  // (puerto de IconPlacement.java)
  //
  // Un obstáculo es [x, y, radio]. Un hueco es válido si el centro
  // del icono queda dentro del área de la pizarra y no se solapa
  // con ningún obstáculo (jugadores, balón u otros iconos),
  // dejando una pequeña separación visual.
  // ----------------------------------------------------------------
  var IconPlacement = (function () {
    var GAP = 0.05;
    // Límites del centro de un icono (campo + banquillo).
    var MIN_X = -0.3, MAX_X = 21.4;
    var MIN_Y = -0.5, MAX_Y = 9.5;
    // Distancia máxima razonable a la que se busca un hueco.
    var MAX_SEARCH = 2.6;
    var EPS = 0.001;

    function clampX(x) { return clamp(x, MIN_X, MAX_X); }
    function clampY(y) { return clamp(y, MIN_Y, MAX_Y); }

    function dist(x1, y1, x2, y2) {
      return Math.hypot(x1 - x2, y1 - y2);
    }

    /** ¿Se solaparía un icono en (x,y) con ese obstáculo [x,y,r]? */
    function overlaps(x, y, obstacle) {
      return dist(x, y, obstacle[0], obstacle[1]) <
             ICON_R + obstacle[2] + GAP - EPS;
    }

    /** ¿Cabe un icono en (x,y) sin solaparse con nada y dentro del área? */
    function isFree(x, y, obstacles) {
      if (x < MIN_X - EPS || x > MAX_X + EPS ||
          y < MIN_Y - EPS || y > MAX_Y + EPS) {
        return false;
      }
      for (var i = 0; i < obstacles.length; i++) {
        if (overlaps(x, y, obstacles[i])) return false;
      }
      return true;
    }

    /** Búsqueda en anillos crecientes alrededor de un centro. */
    function searchAround(cx, cy, obstacles, anchorX, anchorY, maxAnchorDist) {
      for (var r = 0.14; r <= MAX_SEARCH; r += 0.14) {
        var steps = Math.min(72, Math.max(16, Math.floor(2 * Math.PI * r / 0.14)));
        for (var i = 0; i < steps; i++) {
          var ang = 2 * Math.PI * i / steps + r; // desfase entre anillos
          var x = cx + r * Math.cos(ang);
          var y = cy + r * Math.sin(ang);
          if (maxAnchorDist >= 0 &&
              dist(x, y, anchorX, anchorY) > maxAnchorDist) continue;
          if (isFree(x, y, obstacles)) return [x, y];
        }
      }
      return null;
    }

    /**
     * Hueco libre en el punto deseado o el más cercano a él.
     * Devuelve [x, y] o null si no hay ninguno a distancia razonable.
     */
    function findSpot(x, y, obstacles) {
      var dx = clampX(x);
      var dy = clampY(y);
      if (isFree(dx, dy, obstacles)) return [dx, dy];
      return searchAround(dx, dy, obstacles, 0, 0, -1);
    }

    /**
     * Hueco libre pegado a un ancla (jugador o balón),
     * preferentemente hacia el lado del punto preferido (px, py:
     * donde se tocó o donde estaba el icono). Si el anillo pegado
     * está lleno, prueba anillos algo más alejados y, por último,
     * el hueco libre más cercano al ancla.
     * Devuelve [x, y] o null si no hay hueco razonable.
     */
    function findSpotBeside(ax, ay, ar, px, py, obstacles) {
      var base = Math.atan2(py - ay, px - ax);
      if (dist(px, py, ax, ay) < 0.05) {
        // Toque justo encima: mirar hacia el centro de la pizarra.
        base = Math.atan2(4.5 - ay, 10.5 - ax);
      }
      var ring = ar + ICON_R + GAP;
      for (var extra = 0; extra < 3; extra++) {
        var r = ring + extra * 0.24;
        for (var step = 0; step <= 12; step++) {
          var signs = (step === 0 || step === 12) ? 1 : 2;
          for (var sign = 0; sign < signs; sign++) {
            var ang = base + (sign === 0 ? 1 : -1) * step * Math.PI / 12;
            var x = ax + r * Math.cos(ang);
            var y = ay + r * Math.sin(ang);
            if (isFree(x, y, obstacles)) return [x, y];
          }
        }
      }
      var sx = clampX(ax + ring * Math.cos(base));
      var sy = clampY(ay + ring * Math.sin(base));
      return searchAround(sx, sy, obstacles, ax, ay, MAX_SEARCH);
    }

    /**
     * Recoloca (o elimina) los iconos que queden bajo un ancla
     * recién soltada (jugador o balón). Muta las posiciones de
     * `icons` (arrays [x, y]) y devuelve los índices que
     * sobreviven, en orden.
     *
     * @param fixed obstáculos fijos [x, y, r] (jugadores y balón,
     *              incluido el ancla)
     */
    function resolveOverlapping(ax, ay, ar, icons, fixed) {
      var kept = [];
      var anchor = [ax, ay, ar];
      for (var i = 0; i < icons.length; i++) {
        var icon = icons[i];
        if (!overlaps(icon[0], icon[1], anchor)) {
          kept.push(i);
          continue;
        }
        var obstacles = fixed.slice();
        for (var j = 0; j < icons.length; j++) {
          if (j === i) continue;
          // Los ya eliminados no cuentan como obstáculo.
          if (j < i && kept.indexOf(j) === -1) continue;
          obstacles.push([icons[j][0], icons[j][1], ICON_R]);
        }
        var spot = findSpotBeside(ax, ay, ar, icon[0], icon[1], obstacles);
        if (spot != null) {
          icon[0] = spot[0];
          icon[1] = spot[1];
          kept.push(i);
        }
        // Sin hueco: el icono se elimina (no entra en kept).
      }
      return kept;
    }

    /**
     * Deja una lista de iconos sin superposiciones con los
     * obstáculos fijos ni entre ellos (para cargar jugadas antiguas
     * o tras restablecer posiciones). Recoloca cada icono
     * conflictivo junto al obstáculo que lo tapa o en el hueco
     * libre más cercano, y elimina el que no tenga hueco. Muta las
     * posiciones de `icons` (arrays [x, y]) y devuelve los índices
     * que sobreviven, en orden.
     */
    function sanitize(icons, fixed) {
      var kept = [];
      for (var i = 0; i < icons.length; i++) {
        var icon = icons[i];
        var obstacles = fixed.slice();
        for (var k = 0; k < kept.length; k++) {
          var j = kept[k];
          obstacles.push([icons[j][0], icons[j][1], ICON_R]);
        }
        if (isFree(clampX(icon[0]), clampY(icon[1]), obstacles)) {
          icon[0] = clampX(icon[0]);
          icon[1] = clampY(icon[1]);
          kept.push(i);
          continue;
        }
        // Ancla: el obstáculo fijo que lo tapa, si lo hay.
        var spot = null;
        for (var m = 0; m < fixed.length; m++) {
          var o = fixed[m];
          if (overlaps(icon[0], icon[1], o)) {
            spot = findSpotBeside(o[0], o[1], o[2], icon[0], icon[1], obstacles);
            break;
          }
        }
        if (spot == null) spot = findSpot(icon[0], icon[1], obstacles);
        if (spot != null) {
          icon[0] = spot[0];
          icon[1] = spot[1];
          kept.push(i);
        }
      }
      return kept;
    }

    return {
      GAP: GAP,
      MIN_X: MIN_X, MAX_X: MAX_X,
      MIN_Y: MIN_Y, MAX_Y: MAX_Y,
      clampX: clampX,
      clampY: clampY,
      overlaps: overlaps,
      isFree: isFree,
      findSpot: findSpot,
      findSpotBeside: findSpotBeside,
      resolveOverlapping: resolveOverlapping,
      sanitize: sanitize
    };
  })();

  // ----------------------------------------------------------------
  // BoardLayout: interno <-> vista vertical (puerto de
  // BoardLayout.java)
  //
  // Las coordenadas internas no cambian (campo x 0..18, y 0..9, red
  // en x=9, banquillo x 18.7..21.3). Solo cambia cómo se dibuja:
  //
  // - Vista (u hacia la derecha, v hacia abajo, en metros): el
  //   largo del campo va en vertical, de abajo hacia arriba. El
  //   equipo de la izquierda (x<9) queda en la mitad de abajo y el
  //   de la derecha (x>9) en la de arriba; la red es la línea
  //   horizontal v=9. En la pista: u = y, v = 18 - x.
  // - Banquillo: franja vertical estrecha a la derecha del campo, a
  //   todo su alto (u 10..11.6, v 0..18). Su interior se mapea con
  //   x comprimida (18.7..21.3 -> 10..11.6) e y estirada
  //   (0..9 -> v 0..18), de modo que al arrastrar un jugador a la
  //   franja la ficha sigue al dedo a la misma altura.
  // ----------------------------------------------------------------
  var BoardLayout = (function () {
    // Mundo visual (metros): pista u 0..9, v 0..18; franja del
    // banquillo a la derecha; márgenes para salir tras los fondos
    // y por los laterales.
    var WORLD_U0 = -0.7, WORLD_U1 = 11.9;
    var WORLD_V0 = -0.8, WORLD_V1 = 18.8;

    var COURT_U0 = 0, COURT_U1 = 9;
    var COURT_V0 = 0, COURT_V1 = 18;
    var NET_V = 9;

    // Franja del banquillo dibujada.
    var BENCH_U0 = 10.0, BENCH_U1 = 11.6;
    var BENCH_V0 = 0, BENCH_V1 = 18;

    // Banquillo interno: x 18.7..21.3, y 0..9. El centro se admite
    // desde 18.2 (PlayerBounds.BENCH_CENTER_MIN_X).
    var BENCH_X0 = PlayerBounds.BENCH_X0; // 18.7
    var BENCH_X1 = 21.3;
    // u a partir de la cual el dedo está en la franja del banquillo.
    var BENCH_ENTER_U =
        BENCH_U0 + (PlayerBounds.BENCH_CENTER_MIN_X - BENCH_X0) *
                   (BENCH_U1 - BENCH_U0) / (BENCH_X1 - BENCH_X0);

    /** ¿Ese punto interno se dibuja en la franja del banquillo? */
    function isBenchInternal(x, y) {
      return x >= PlayerBounds.BENCH_CENTER_MIN_X;
    }

    /** ¿Ese punto visual está en la franja del banquillo? */
    function isBenchVisual(u, v) {
      return u >= BENCH_ENTER_U;
    }

    /** Interno (x, y) -> visual [u, v]. */
    function toVisual(x, y) {
      if (isBenchInternal(x, y)) {
        var u = BENCH_U0 + (x - BENCH_X0) *
                (BENCH_U1 - BENCH_U0) / (BENCH_X1 - BENCH_X0);
        var v = BENCH_V0 + y * (BENCH_V1 - BENCH_V0) / 9;
        return [u, v];
      }
      return [y, 18 - x];
    }

    /** Visual (u, v) -> interno [x, y], sin recortar a los límites. */
    function toInternal(u, v) {
      if (isBenchVisual(u, v)) {
        var x = BENCH_X0 + (u - BENCH_U0) *
                (BENCH_X1 - BENCH_X0) / (BENCH_U1 - BENCH_U0);
        var y = (v - BENCH_V0) * 9 / (BENCH_V1 - BENCH_V0);
        return [x, y];
      }
      return [18 - v, u];
    }

    return {
      WORLD_U0: WORLD_U0, WORLD_U1: WORLD_U1,
      WORLD_V0: WORLD_V0, WORLD_V1: WORLD_V1,
      COURT_U0: COURT_U0, COURT_U1: COURT_U1,
      COURT_V0: COURT_V0, COURT_V1: COURT_V1,
      NET_V: NET_V,
      BENCH_U0: BENCH_U0, BENCH_U1: BENCH_U1,
      BENCH_V0: BENCH_V0, BENCH_V1: BENCH_V1,
      BENCH_ENTER_U: BENCH_ENTER_U,
      isBenchInternal: isBenchInternal,
      isBenchVisual: isBenchVisual,
      toVisual: toVisual,
      toInternal: toInternal
    };
  })();

  // ----------------------------------------------------------------
  // BoardGesture: gesto sobre un jugador y posición del menú de
  // acciones (puerto de BoardGesture.java)
  //
  // - Toque corto sobre un jugador: abre el menú de acciones junto
  //   a él. Pulsación larga corta (280 ms): entra en arrastre para
  //   moverlo. Si el dedo se desplaza más que el umbral de
  //   tolerancia antes de cumplirse la pulsación larga, el gesto se
  //   cancela: ni menú ni movimiento al soltar.
  // - El menú flotante se coloca preferentemente encima del
  //   jugador; si no cabe, debajo, y siempre entero dentro de la
  //   vista.
  // ----------------------------------------------------------------
  var LONG_PRESS_MS = 280;

  class BoardGesture {
    /** Pulsación larga corta para empezar a mover un jugador. */
    static LONG_PRESS_MS = LONG_PRESS_MS;

    /** @param {number} slopPx desplazamiento máximo del dedo sin cancelar. */
    constructor(slopPx) {
      this.slopPx = slopPx;
      this._phase = 'idle'; // 'idle' | 'pending' | 'dragging' | 'cancelled'
      this._downTime = 0;
    }

    isPending() { return this._phase === 'pending'; }
    isDragging() { return this._phase === 'dragging'; }

    /** El dedo baja sobre un jugador: empieza la espera. */
    down(now) {
      this._phase = 'pending';
      this._downTime = now;
    }

    /**
     * El dedo se ha desplazado `dist` px desde donde bajó. Devuelve
     * true si el gesto acaba de cancelarse por moverse antes de la
     * pulsación larga.
     */
    move(dist) {
      if (this._phase === 'pending' && dist > this.slopPx) {
        this._phase = 'cancelled';
        return true;
      }
      return false;
    }

    /**
     * Vence el temporizador de pulsación larga. Devuelve true si se
     * entra en arrastre (el dedo sigue quieto sobre el jugador).
     */
    timer(now) {
      if (this._phase === 'pending' && now - this._downTime >= LONG_PRESS_MS) {
        this._phase = 'dragging';
        return true;
      }
      return false;
    }

    /**
     * El dedo se levanta: 'tap' si fue un toque corto sin moverse,
     * 'drag_end' si se estaba arrastrando, 'none' si el gesto se
     * había cancelado o no había gesto. Si el dedo se levanta
     * pasado el umbral sin que el temporizador hubiera entrado aún,
     * no cuenta como toque (era una pulsación larga).
     */
    up(now) {
      var before = this._phase;
      this._phase = 'idle';
      if (before === 'pending') {
        return now - this._downTime < LONG_PRESS_MS ? 'tap' : 'none';
      }
      if (before === 'dragging') return 'drag_end';
      return 'none';
    }

    /** Cancelación del sistema o cambio de modo. */
    cancel() {
      this._phase = 'idle';
    }

    /**
     * Posición (esquina superior izquierda, en píxeles) del menú
     * flotante junto a un jugador, siempre entero dentro de la
     * vista. Preferencia: encima del jugador; si no cabe, debajo;
     * si no cabe en ninguno de los dos lados, el lado con más sitio
     * y recorte a los márgenes. En horizontal se centra sobre el
     * jugador y se recorta a los márgenes (banquillo a la derecha,
     * esquinas).
     *
     * @returns {[number, number, number]} [x, y, encima ? 1 : 0]
     */
    static menuPosition(ax, ay, ar, menuW, menuH, viewW, viewH, margin, gap) {
      var x = clamp(ax - menuW / 2, margin,
                    Math.max(margin, viewW - margin - menuW));
      var yAbove = ay - ar - gap - menuH;
      var yBelow = ay + ar + gap;
      var above, y;
      if (yAbove >= margin) {
        above = true;
        y = yAbove;
      } else if (yBelow + menuH <= viewH - margin) {
        above = false;
        y = yBelow;
      } else {
        // No cabe entero ni encima ni debajo: lado con más sitio.
        above = ay > viewH / 2;
        y = clamp(above ? yAbove : yBelow, margin,
                  Math.max(margin, viewH - margin - menuH));
      }
      return [x, y, above ? 1 : 0];
    }
  }

  // ----------------------------------------------------------------
  // BoardState: estado de la pizarra (puerto de BoardState.java)
  //
  // players: 12 arrays [x, y] (0-5 equipo A, 6-11 equipo B).
  // ball: [x, y].
  // drawings: [{arrow, color, width, pts: [[x, y], ...]}]
  //   arrow true = flecha recta, false = trazo libre;
  //   color = string CSS; width en metros aprox.
  // icons: [{type, x, y}]
  //   type: 0 saque, 1 recepción, 2 colocación, 3 golpeo, 4 bloqueo.
  // ----------------------------------------------------------------

  // Color CSS a partir de un entero ARGB de Android (jugadas
  // guardadas por la app) o de un string ya válido.
  function cssColor(value, fallback) {
    if (typeof value === 'string' && value) return value;
    if (typeof value === 'number' && isFinite(value)) {
      var rgb = value & 0xffffff;
      var hex = rgb.toString(16);
      while (hex.length < 6) hex = '0' + hex;
      return '#' + hex;
    }
    return fallback;
  }

  function isNum(v) {
    return typeof v === 'number' && isFinite(v);
  }

  class BoardState {
    constructor() {
      this.players = [];
      for (var i = 0; i < 12; i++) this.players.push([0, 0]);
      this.ball = [0, 0];
      this.drawings = [];
      this.icons = [];
      this.resetPositions();
    }

    /** Posiciones iniciales de jugadores y balón (no toca dibujos ni iconos). */
    resetPositions() {
      // Zonas 1..6 del equipo A (izquierda, mirando a la red).
      var a = [
        [1.6, 7.0], [7.8, 7.0], [7.8, 4.5],
        [7.8, 2.0], [1.6, 2.0], [1.6, 4.5]
      ];
      for (var i = 0; i < 6; i++) {
        this.players[i][0] = a[i][0];
        this.players[i][1] = a[i][1];
        this.players[i + 6][0] = 18 - a[i][0];
        this.players[i + 6][1] = 9 - a[i][1];
      }
      this.ball[0] = 8.1;
      this.ball[1] = 4.5;
    }

    /** Objeto serializable (mismo formato que el JSON de Android). */
    toJSON() {
      return {
        players: this.players.map(function (p) { return [p[0], p[1]]; }),
        ball: [this.ball[0], this.ball[1]],
        drawings: this.drawings.map(function (d) {
          return {
            arrow: !!d.arrow,
            color: d.color,
            width: d.width,
            pts: d.pts.map(function (p) { return [p[0], p[1]]; })
          };
        }),
        icons: this.icons.map(function (ic) {
          return { type: ic.type, x: ic.x, y: ic.y };
        })
      };
    }

    /**
     * Estado desde un objeto o una cadena JSON. Datos ausentes o
     * corruptos dejan el estado inicial; los jugadores se sanean
     * (nadie invade la mitad contraria; el banquillo vale), como al
     * cargar jugadas guardadas por versiones anteriores.
     */
    static fromJSON(obj) {
      var s = new BoardState();
      if (obj == null || obj === '') return s;
      var o = obj;
      if (typeof obj === 'string') {
        try {
          o = JSON.parse(obj);
        } catch (e) {
          return s; // estado corrupto: se devuelve el inicial
        }
      }
      if (!o || typeof o !== 'object') return s;

      if (Array.isArray(o.players)) {
        var n = Math.min(12, o.players.length);
        for (var i = 0; i < n; i++) {
          var p = o.players[i];
          if (Array.isArray(p) && isNum(p[0]) && isNum(p[1])) {
            s.players[i][0] = p[0];
            s.players[i][1] = p[1];
          }
        }
      }
      if (Array.isArray(o.ball) && isNum(o.ball[0]) && isNum(o.ball[1])) {
        s.ball[0] = o.ball[0];
        s.ball[1] = o.ball[1];
      }
      if (Array.isArray(o.drawings)) {
        o.drawings.forEach(function (jo) {
          if (!jo || typeof jo !== 'object') return;
          var pts = [];
          if (Array.isArray(jo.pts)) {
            jo.pts.forEach(function (p) {
              if (Array.isArray(p) && isNum(p[0]) && isNum(p[1])) {
                pts.push([p[0], p[1]]);
              }
            });
          }
          if (pts.length >= 2) {
            s.drawings.push({
              arrow: !!jo.arrow,
              color: cssColor(jo.color, '#000000'),
              width: isNum(jo.width) ? jo.width : 0.09,
              pts: pts
            });
          }
        });
      }
      if (Array.isArray(o.icons)) {
        o.icons.forEach(function (jo) {
          if (!jo || typeof jo !== 'object') return;
          s.icons.push({
            type: isNum(jo.type) ? Math.trunc(jo.type) : 0,
            x: isNum(jo.x) ? jo.x : 9,
            y: isNum(jo.y) ? jo.y : 4.5
          });
        });
      }
      PlayerBounds.sanitize(s.players);
      return s;
    }
  }

  var api = {
    Match: Match,
    PLAYER_R: PLAYER_R,
    BALL_R: BALL_R,
    ICON_R: ICON_R,
    PlayerBounds: PlayerBounds,
    IconPlacement: IconPlacement,
    BoardLayout: BoardLayout,
    BoardGesture: BoardGesture,
    LONG_PRESS_MS: LONG_PRESS_MS,
    BoardState: BoardState
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  global.VoleyLogic = api;
})(typeof window !== 'undefined' ? window : globalThis);

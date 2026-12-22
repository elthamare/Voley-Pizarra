/*
 * Tests de web/logic.js (puerto de los tests Java de test/).
 *
 * Ejecutar desde la raíz del proyecto:
 *   node web/test/logic.test.js
 */
'use strict';

const assert = require('assert');
const L = require('../logic.js');

const {
  Match, PLAYER_R, BALL_R, ICON_R,
  PlayerBounds, IconPlacement, BoardLayout, BoardGesture, BoardState
} = L;

let checks = 0;
function ok(cond, label) {
  checks++;
  assert.ok(cond, label);
}
function eq(actual, expected, label) {
  checks++;
  assert.strictEqual(actual, expected,
    `${label} (esperado ${expected}, obtenido ${actual})`);
}
function near(actual, expected, label, tol = 0.001) {
  checks++;
  assert.ok(Math.abs(actual - expected) < tol,
    `${label} (esperado ~${expected}, obtenido ${actual})`);
}
function deepEq(actual, expected, label) {
  checks++;
  assert.deepStrictEqual(actual, expected, label);
}
function dist(x1, y1, x2, y2) { return Math.hypot(x1 - x2, y1 - y2); }

// ------------------------------------------------------------------
// Constantes y exportación
// ------------------------------------------------------------------
eq(PLAYER_R, 0.5, 'PLAYER_R = 0.5');
eq(BALL_R, 0.36, 'BALL_R = 0.36');
eq(ICON_R, 0.46, 'ICON_R = 0.46');
eq(BoardGesture.LONG_PRESS_MS, 280, 'LONG_PRESS_MS = 280');
eq(globalThis.VoleyLogic, L, 'global VoleyLogic en Node');

// ------------------------------------------------------------------
// Match: marcador
// ------------------------------------------------------------------
function points(m, team, n) {
  for (let i = 0; i < n; i++) m.addPoint(team);
}
/** Lleva el set actual a a-b alternando para no cerrar antes de tiempo. */
function toScore(m, a, b) {
  let ca = m.currentA, cb = m.currentB;
  while (ca < a || cb < b) {
    if (ca < a && (cb >= b || ca <= cb)) { m.addPoint(0); ca++; }
    else { m.addPoint(1); cb++; }
  }
}

{
  // Constructor: nombres y colores CSS, formato normalizado.
  const m0 = new Match(5, 'Local', 'Visitante', '#1565c0', '#c62828');
  eq(m0.format, 5, 'formato 5');
  deepEq(m0.names, ['Local', 'Visitante'], 'nombres');
  deepEq(m0.colors, ['#1565c0', '#c62828'], 'colores CSS');
  eq(m0.setsToWin(), 3, 'a 5 se gana con 3 sets');
  eq(new Match(3, 'A', 'B', '#000', '#fff').setsToWin(), 2,
    'a 3 se gana con 2 sets');
  eq(new Match(4, 'A', 'B', '#000', '#fff').format, 3,
    'formato no válido cuenta como 3');
  eq(m0.currentTarget(), 25, 'primer set a 25');
  eq(m0.currentSetNumber(), 1, 'primer set es el 1');
  ok(!m0.finished && m0.winner === -1 && !m0.canUndo(),
    'estado inicial sin terminar ni deshacer');

  // 25-24 no cierra; 26-24 sí (25 con diferencia de 2).
  const m = new Match(3, 'A', 'B', '#1565c0', '#c62828');
  toScore(m, 24, 24);
  eq(m.closedSets.length, 0, '24-24 no cierra');
  let r = m.addPoint(0); // 25-24
  ok(r === 0 && m.closedSets.length === 0, '25-24 no cierra');
  r = m.addPoint(0); // 26-24
  ok(r === 1 && m.setsA === 1, '26-24 cierra set');
  deepEq(m.closedSets[0], [26, 24], 'set cerrado 26-24');
  ok(m.currentA === 0 && m.currentB === 0, 'set nuevo a 0-0');

  // Deshacer tras cierre de set.
  ok(m.undo() && m.setsA === 0 && m.currentA === 25 && m.currentB === 24,
    'undo tras cierre');

  // Partido al mejor de 3: 2-0 termina, sin tercer set.
  const m2 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m2, 25, 10);
  ok(m2.setsA === 1 && !m2.finished, 'set1 25-10');
  toScore(m2, 24, 12);
  r = m2.addPoint(0); // 25-12, segundo set y partido
  eq(r, 2, 'punto que gana el partido devuelve 2');
  ok(m2.finished && m2.winner === 0, '2-0 gana partido a 3');
  eq(m2.addPoint(1), 0, 'no suma tras fin');
  ok(m2.currentA === 0 && m2.currentB === 0, 'marcador no cambia tras fin');
  ok(m2.undo() && !m2.finished && m2.currentA === 24,
    'undo reabre partido');

  // Decisivo a 15 en formato a 3.
  const m3 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m3, 25, 20);
  toScore(m3, 20, 25);
  eq(m3.currentTarget(), 15, '1-1, decisivo a 15');
  eq(m3.currentSetNumber(), 3, 'decisivo es el set 3');
  toScore(m3, 14, 14);
  r = m3.addPoint(1); // 14-15
  ok(r === 0 && !m3.finished, '14-15 no cierra decisivo');
  r = m3.addPoint(1); // 14-16
  ok(r === 2 && m3.winner === 1, '16-14 cierra decisivo y partido');
  deepEq(m3.closedSets[2], [14, 16], 'decisivo cerrado 14-16');

  // Formato a 5: cuarto set sigue a 25, quinto a 15.
  const m4 = new Match(5, 'A', 'B', '#000', '#fff');
  toScore(m4, 25, 20);
  toScore(m4, 25, 20);
  toScore(m4, 20, 25);
  ok(!m4.finished && m4.currentTarget() === 25, '2-1 en a5 no termina');
  toScore(m4, 20, 25);
  ok(m4.currentTarget() === 15 && m4.currentSetNumber() === 5,
    '2-2 quinto a 15');
  toScore(m4, 15, 13);
  ok(m4.finished && m4.winner === 0, '3-2 gana partido a 5');

  // Sin techo: 30-28.
  const m5 = new Match(5, 'A', 'B', '#000', '#fff');
  toScore(m5, 28, 28);
  m5.addPoint(0);
  eq(m5.closedSets.length, 0, '29-28 no cierra');
  m5.addPoint(0);
  eq(m5.setsA, 1, '30-28 cierra');

  // Serialización de puntos.
  const m6 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m6, 25, 18);
  points(m6, 1, 3);
  const m7 = new Match(3, 'A', 'B', '#000', '#fff');
  m7.loadPoints(m6.pointsToString());
  ok(m7.setsA === 1 && m7.currentB === 3 &&
     m7.actions.length === m6.actions.length,
    'serializar/recargar puntos');
  deepEq(m7.closedSets, [[25, 18]], 'set recargado 25-18');

  // Restar puntos: ajuste del set en curso y deshacer la resta.
  const m8 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m8, 10, 7);
  ok(m8.canSubtract(0) && m8.canSubtract(1), 'se puede restar a ambos');
  ok(m8.subtractPoint(0) && m8.currentA === 9 && m8.currentB === 7,
    'restar con puntos >0');
  ok(m8.undo() && m8.currentA === 10 && m8.currentB === 7,
    'deshacer tras restar restaura el punto');
  ok(m8.undo() && m8.currentA === 9 && m8.currentB === 7,
    'deshacer de nuevo quita el último punto sumado');

  const m9 = new Match(3, 'A', 'B', '#000', '#fff');
  ok(!m9.subtractPoint(0) && !m9.canSubtract(0) &&
     m9.currentA === 0 && !m9.canUndo(), 'restar en 0 no hace nada');
  toScore(m9, 3, 0);
  ok(!m9.subtractPoint(1) && m9.currentA === 3 && m9.currentB === 0,
    'restar al equipo a 0 no hace nada');

  // Restar no reabre sets cerrados ni toca el historial.
  const m10 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m10, 25, 20);
  ok(!m10.subtractPoint(0) && !m10.subtractPoint(1) && m10.setsA === 1,
    'tras cerrar set, restar a 0-0 no reabre');
  deepEq(m10.closedSets[0], [25, 20], 'historial intacto tras intentar restar');
  toScore(m10, 5, 3);
  ok(m10.subtractPoint(1) && m10.currentB === 2 && m10.setsA === 1 &&
     m10.closedSets[0][1] === 20,
    'restar en el set nuevo no toca el cerrado');

  // Restar no cierra un set aunque deje objetivo + diferencia.
  const m11 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m11, 25, 24);
  ok(m11.subtractPoint(1) && m11.currentA === 25 && m11.currentB === 23 &&
     m11.closedSets.length === 0, '25-24 restar a B no cierra el set');
  ok(m11.addPoint(0) === 1, 'sumar después sí cierra');
  deepEq(m11.closedSets[0], [26, 23], 'cierre 26-23 tras la resta');

  // Partido terminado: no se resta; deshacer sigue reabriendo.
  const m12 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m12, 25, 10);
  toScore(m12, 25, 12);
  ok(m12.finished && !m12.subtractPoint(0) && !m12.subtractPoint(1) &&
     !m12.canSubtract(0) && !m12.canSubtract(1),
    'partido terminado no resta');
  ok(m12.undo() && !m12.finished && m12.currentA === 24,
    'deshacer tras fin sigue reabriendo');
  ok(m12.subtractPoint(0) && m12.currentA === 23, 'y ya se puede restar');

  // La resta se serializa y se recarga (y lo viejo '0'/'1' vale).
  const m13 = new Match(3, 'A', 'B', '#000', '#fff');
  toScore(m13, 8, 6);
  m13.subtractPoint(0);
  m13.subtractPoint(1);
  const m14 = new Match(3, 'A', 'B', '#000', '#fff');
  m14.loadPoints(m13.pointsToString());
  ok(m14.currentA === 7 && m14.currentB === 5 &&
     m14.actions.length === m13.actions.length,
    'serializar/recargar con restas');
  ok(m14.undo() && m14.currentB === 6,
    'deshacer tras recargar revierte la resta');
  const m15 = new Match(3, 'A', 'B', '#000', '#fff');
  m15.loadPoints('010011');
  ok(m15.currentA === 3 && m15.currentB === 3,
    "cadena antigua solo con sumas se lee igual");
  m15.loadPoints(null);
  ok(m15.currentA === 0 && m15.currentB === 0 && !m15.canUndo(),
    'loadPoints(null) deja el partido a cero');
}

// ------------------------------------------------------------------
// PlayerBounds: mitad, banquillo y sanitize
// ------------------------------------------------------------------
{
  const leftEdge = 9 - PLAYER_R;   // 8.5
  const rightEdge = 9 + PLAYER_R;  // 9.5
  const benchMin = PlayerBounds.BENCH_CENTER_MIN_X; // 18.2
  near(benchMin, 18.2, 'entrada del banquillo en 18.2');

  // Izquierda no cruza la red: se pega a ella y desliza en vertical.
  let p = PlayerBounds.clampDrag(true, 12, 3, 5, 4.5);
  ok(Math.abs(p[0] - leftEdge) < 0.001 && Math.abs(p[1] - 3) < 0.001,
    'izquierda no invade: x en el borde de la red');
  p = PlayerBounds.clampDrag(true, 9.4, 8, leftEdge, 3);
  ok(Math.abs(p[0] - leftEdge) < 0.001 && Math.abs(p[1] - 8) < 0.001,
    'izquierda pegada a la red desliza en vertical');
  ok(PlayerBounds.isAllowed(true, leftEdge, 4.5) &&
     !PlayerBounds.isAllowed(true, leftEdge + 0.1, 4.5),
    'izquierda en su mitad se mueve libre');

  // Derecha no cruza la red.
  p = PlayerBounds.clampDrag(false, 4, 6, 13, 4.5);
  ok(Math.abs(p[0] - rightEdge) < 0.001 && Math.abs(p[1] - 6) < 0.001,
    'derecha no invade: x en el borde de la red');
  ok(PlayerBounds.isAllowed(false, rightEdge, 4.5) &&
     !PlayerBounds.isAllowed(false, rightEdge - 0.1, 4.5),
    'derecha en su mitad se mueve libre');

  // Detrás de la línea de fondo propia y laterales.
  p = PlayerBounds.clampDrag(true, -2, -3, 2, 2);
  ok(Math.abs(p[0] - PlayerBounds.MIN_X) < 0.001 &&
     Math.abs(p[1] - PlayerBounds.MIN_Y) < 0.001,
    'izquierda puede salir por su fondo/lateral');
  p = PlayerBounds.clampDrag(false, 18.4, 10, 16, 4);
  ok(Math.abs(p[0] - 18.4) < 0.001 &&
     Math.abs(p[1] - PlayerBounds.MAX_Y) < 0.001,
    'derecha puede salir tras su fondo (hacia el banquillo)');
  ok(!PlayerBounds.isAllowed(true, -0.4, 4.5) &&
     !PlayerBounds.isAllowed(false, 21.5, 4.5) &&
     !PlayerBounds.isAllowed(true, 4, 9.6),
    'fuera de los límites generales no vale');

  // Banquillo para ambos: arrastre directo del izquierdo.
  ok(PlayerBounds.isBench(20, 2) && !PlayerBounds.isBench(18, 2),
    'isBench distingue el banquillo');
  p = PlayerBounds.clampDrag(true, 20, 2, leftEdge, 2);
  ok(Math.abs(p[0] - 20) < 0.001 && Math.abs(p[1] - 2) < 0.001 &&
     PlayerBounds.isAllowed(true, 20, 2),
    'izquierda entra al banquillo con arrastre directo');
  p = PlayerBounds.clampDrag(true, 21.4, 9.5, 20, 2);
  ok(Math.abs(p[0] - 21.4) < 0.001 && Math.abs(p[1] - 9.5) < 0.001,
    'izquierda se mueve por el banquillo y su esquina');
  p = PlayerBounds.clampDrag(false, 20, 7, 16, 7);
  ok(Math.abs(p[0] - 20) < 0.001 && Math.abs(p[1] - 7) < 0.001,
    'derecha entra al banquillo');

  // Salir del banquillo: no queda en la mitad contraria.
  p = PlayerBounds.clampDrag(true, 12, 2, 20, 2);
  ok(Math.abs(p[0] - benchMin) < 0.001 && Math.abs(p[1] - 2) < 0.001,
    'izquierda saliendo del banquillo espera en su entrada');
  p = PlayerBounds.clampDrag(true, 12, 8, benchMin, 2);
  ok(Math.abs(p[0] - benchMin) < 0.001 && Math.abs(p[1] - 8) < 0.001,
    'en la entrada del banquillo desliza en vertical (sin atasco)');
  p = PlayerBounds.clampDrag(true, 6, 8, benchMin, 8);
  ok(Math.abs(p[0] - 6) < 0.001 && Math.abs(p[1] - 8) < 0.001,
    'izquierda vuelve a su mitad con arrastre directo');
  p = PlayerBounds.clampDrag(true, 18.0, 4.5, 20, 4.5);
  near(p[0], benchMin, 'hueco campo-banquillo: se queda en la entrada');

  // Recorrido simulado: ningún paso intermedio invade.
  let neverInvades = true;
  let pos = [4, 4.5];
  for (let fx = 4; fx <= 20.5; fx += 0.25) {
    pos = PlayerBounds.clampDrag(true, fx, 4.5, pos[0], pos[1]);
    neverInvades = neverInvades && PlayerBounds.isAllowed(true, pos[0], pos[1]);
  }
  ok(neverInvades && pos[0] >= benchMin,
    'recorrido mitad->banquillo nunca invade y acaba aparcado');
  for (let fx = 20.5; fx >= 4; fx -= 0.25) {
    pos = PlayerBounds.clampDrag(true, fx, 4.5, pos[0], pos[1]);
    neverInvades = neverInvades && PlayerBounds.isAllowed(true, pos[0], pos[1]);
  }
  ok(neverInvades && Math.abs(pos[0] - 4) < 0.001,
    'recorrido banquillo->mitad nunca invade y acaba en su mitad');

  // Saneado de jugadas guardadas antiguas.
  const players = [];
  for (let i = 0; i < 12; i++) players.push([i < 6 ? 4 : 14, 4.5]);
  players[0] = [12, 3];    // izquierdo invadiendo
  players[1] = [20, 2];    // izquierdo en el banquillo
  players[2] = [8.6, 7];   // izquierdo cruzando la red
  players[6] = [5, 6];     // derecho invadiendo
  players[7] = [20.5, 8];  // derecho en el banquillo
  players[8] = [-1, 12];   // derecho fuera de límites
  PlayerBounds.sanitize(players);
  ok(Math.abs(players[0][0] - leftEdge) < 0.001 && players[0][1] === 3,
    'saneado: izquierdo invasor al borde de su mitad, misma y');
  deepEq(players[1], [20, 2], 'saneado: izquierdo en el banquillo se queda');
  ok(Math.abs(players[2][0] - leftEdge) < 0.001 && players[2][1] === 7,
    'saneado: izquierdo cruzando la red retrocede a su borde');
  ok(Math.abs(players[6][0] - rightEdge) < 0.001 && players[6][1] === 6,
    'saneado: derecho invasor al borde de su mitad, misma y');
  deepEq(players[7], [20.5, 8], 'saneado: derecho en el banquillo se queda');
  ok(Math.abs(players[8][0] - rightEdge) < 0.001 &&
     Math.abs(players[8][1] - PlayerBounds.MAX_Y) < 0.001,
    'saneado: fuera de límites se recorta y va a su mitad');
  ok(players.every((pl, i) => PlayerBounds.isAllowed(i < 6, pl[0], pl[1])),
    'saneado: los 12 quedan en zona permitida');
}

// ------------------------------------------------------------------
// IconPlacement: colocación sin solape y resolveOverlapping
// ------------------------------------------------------------------
{
  const GAP = IconPlacement.GAP;
  const minPlayerIcon = PLAYER_R + ICON_R + GAP;
  const minIconIcon = 2 * ICON_R + GAP;
  const player = (x, y) => [x, y, PLAYER_R];
  const ball = (x, y) => [x, y, BALL_R];
  const icon = (x, y) => [x, y, ICON_R];
  function crowded(cx, cy) {
    const obs = [];
    for (let x = cx - 3; x <= cx + 3; x += 0.75) {
      for (let y = cy - 3; y <= cy + 3; y += 0.75) obs.push(player(x, y));
    }
    return obs;
  }

  // Icono tocado encima de un jugador: hueco pegado, hacia el lado tocado.
  const obs = [player(5, 4.5), ball(9, 4.5)];
  ok(!IconPlacement.isFree(5, 4.5, obs), 'sobre el jugador no cabe');
  ok(IconPlacement.isFree(3, 7, obs), 'lejos de todo sí cabe');
  ok(!IconPlacement.isFree(-1, 4.5, obs), 'fuera del área no cabe');
  let spot = IconPlacement.findSpotBeside(5, 4.5, PLAYER_R, 5.2, 4.5, obs);
  ok(spot !== null, 'icono sobre jugador encuentra hueco');
  near(dist(spot[0], spot[1], 5, 4.5), minPlayerIcon,
    'hueco pegado al jugador', 0.01);
  ok(spot[0] > 5, 'hueco hacia el lado tocado (derecha)');
  ok(IconPlacement.isFree(spot[0], spot[1], obs), 'hueco sin solapar');

  // Toque justo en el centro del jugador también se resuelve.
  const spotC = IconPlacement.findSpotBeside(5, 4.5, PLAYER_R, 5, 4.5, obs);
  ok(spotC !== null && IconPlacement.isFree(spotC[0], spotC[1], obs),
    'toque en el centro del jugador se recoloca');

  // Dos iconos no se solapan: el segundo en el mismo sitio se desplaza.
  const obs2 = [player(2, 2), icon(7, 4.5)];
  const spot2 = IconPlacement.findSpot(7, 4.5, obs2);
  ok(spot2 !== null && dist(spot2[0], spot2[1], 7, 4.5) >= minIconIcon - 0.01 &&
     IconPlacement.isFree(spot2[0], spot2[1], obs2),
    'segundo icono en el mismo sitio se desplaza');

  // Junto a un jugador con el primer hueco ocupado: usa el siguiente.
  const obs2b = [player(5, 4.5), icon(5 + minPlayerIcon, 4.5)];
  const spot2b = IconPlacement.findSpotBeside(5, 4.5, PLAYER_R, 5.3, 4.5, obs2b);
  ok(spot2b !== null && IconPlacement.isFree(spot2b[0], spot2b[1], obs2b) &&
     dist(spot2b[0], spot2b[1], 5, 4.5) < minPlayerIcon + 0.5,
    'hueco preferido ocupado: usa otro junto al jugador');

  // Jugador soltado encima de un icono: el icono se recoloca al lado.
  const icons = [[6, 4.5], [12, 2]];
  const fixed = [player(6, 4.5), ball(9, 4.5)];
  const kept = IconPlacement.resolveOverlapping(6, 4.5, PLAYER_R, icons, fixed);
  deepEq(kept, [0, 1], 'jugador sobre icono: ambos sobreviven');
  const d0 = dist(icons[0][0], icons[0][1], 6, 4.5);
  ok(d0 >= minPlayerIcon - 0.01 && d0 < minPlayerIcon + 0.5,
    'jugador sobre icono: recolocado al lado sin solapar');
  deepEq(icons[1], [12, 2], 'icono no afectado no se mueve');

  // Varios iconos bajo el mismo jugador: todos recolocados sin solaparse.
  const icons3 = [[6, 4.5], [6.2, 4.4], [5.8, 4.6]];
  const kept3 = IconPlacement.resolveOverlapping(6, 4.5, PLAYER_R, icons3, fixed);
  deepEq(kept3, [0, 1, 2], 'tres iconos bajo un jugador: sobreviven los tres');
  icons3.forEach((ic, i) => {
    const o = [player(6, 4.5), ball(9, 4.5)];
    icons3.forEach((other, j) => { if (j !== i) o.push(icon(other[0], other[1])); });
    ok(IconPlacement.isFree(ic[0], ic[1], o),
      `icono ${i} recolocado sin solaparse`);
  });

  // Balón soltado encima de un icono: igual.
  const iconsB = [[9, 4.5]];
  const keptB = IconPlacement.resolveOverlapping(9, 4.5, BALL_R, iconsB,
    [player(2, 2), ball(9, 4.5)]);
  ok(keptB.length === 1 &&
     dist(iconsB[0][0], iconsB[0][1], 9, 4.5) >= BALL_R + ICON_R + GAP - 0.01,
    'balón sobre icono: recolocado al lado');

  // Sin hueco libre alrededor, el icono se elimina.
  const icons4 = [[9, 4.5]];
  const kept4 = IconPlacement.resolveOverlapping(9, 4.5, PLAYER_R, icons4,
    crowded(9, 4.5));
  deepEq(kept4, [], 'sin hueco libre: icono eliminado');
  eq(IconPlacement.findSpotBeside(9, 4.5, PLAYER_R, 9.2, 4.5, crowded(9, 4.5)),
    null, 'sin hueco libre: findSpotBeside devuelve null');
  eq(IconPlacement.findSpot(9, 4.5, crowded(9, 4.5)), null,
    'sin hueco libre: findSpot devuelve null');

  // Icono lejos de jugadores: se coloca donde se toca si cabe.
  deepEq(IconPlacement.findSpot(3, 7, [player(8, 2), ball(9, 4.5)]), [3, 7],
    'icono lejos se coloca donde se toca');

  // Encima del balón: se desplaza al hueco cercano.
  const spot5b = IconPlacement.findSpot(9, 4.5, [ball(9, 4.5)]);
  ok(spot5b !== null &&
     dist(spot5b[0], spot5b[1], 9, 4.5) >= BALL_R + ICON_R + GAP - 0.01,
    'icono sobre el balón se desplaza sin solapar');

  // Jugador en el banquillo (borde derecho): el hueco queda dentro del área.
  const obsBench = [player(21.0, 4.5)];
  const spotBench = IconPlacement.findSpotBeside(21.0, 4.5, PLAYER_R,
    21.2, 4.5, obsBench);
  ok(spotBench !== null && spotBench[0] <= IconPlacement.MAX_X &&
     IconPlacement.isFree(spotBench[0], spotBench[1], obsBench),
    'jugador en banquillo: hueco dentro del área');

  // Jugada antigua con iconos superpuestos: sanitize los recoloca.
  const old = [[5, 4.5], [5, 4.5], [12, 2]];
  const keptOld = IconPlacement.sanitize(old, [player(5, 4.5), ball(9, 4.5)]);
  deepEq(keptOld, [0, 1, 2], 'sanitize: sobreviven los tres iconos');
  old.forEach((ic, i) => {
    const o = [player(5, 4.5), ball(9, 4.5)];
    old.forEach((other, j) => { if (j !== i) o.push(icon(other[0], other[1])); });
    ok(IconPlacement.isFree(ic[0], ic[1], o),
      `sanitize: icono ${i} sin solapar`);
  });
  deepEq(old[2], [12, 2], 'sanitize no mueve el icono correcto');
}

// ------------------------------------------------------------------
// BoardLayout: ida y vuelta pista y banquillo
// ------------------------------------------------------------------
{
  // Constantes del mundo visual y la franja.
  eq(BoardLayout.WORLD_U0, -0.7, 'WORLD_U0');
  eq(BoardLayout.WORLD_U1, 11.9, 'WORLD_U1');
  eq(BoardLayout.WORLD_V0, -0.8, 'WORLD_V0');
  eq(BoardLayout.WORLD_V1, 18.8, 'WORLD_V1');
  eq(BoardLayout.BENCH_U0, 10.0, 'BENCH_U0');
  eq(BoardLayout.BENCH_U1, 11.6, 'BENCH_U1');
  eq(BoardLayout.BENCH_V0, 0, 'BENCH_V0');
  eq(BoardLayout.BENCH_V1, 18, 'BENCH_V1');
  near(BoardLayout.BENCH_ENTER_U, 10 + (18.2 - 18.7) * 1.6 / 2.6,
    'BENCH_ENTER_U coherente con la entrada interna');

  // Equipo antes a la izquierda (x<9) -> mitad de abajo (v>9).
  let uv = BoardLayout.toVisual(1.6, 7.0); // zona 1 equipo A
  ok(Math.abs(uv[0] - 7.0) < 0.001 && Math.abs(uv[1] - 16.4) < 0.001,
    'equipo A abajo a la derecha (zona 1)');
  uv = BoardLayout.toVisual(7.8, 2.0); // zona 4 equipo A
  ok(Math.abs(uv[0] - 2.0) < 0.001 && Math.abs(uv[1] - 10.2) < 0.001,
    'equipo A junto a la red, a la izquierda (zona 4)');

  // Equipo antes a la derecha (x>9) -> mitad de arriba (v<9).
  uv = BoardLayout.toVisual(16.4, 2.0); // zona 1 equipo B
  ok(Math.abs(uv[0] - 2.0) < 0.001 && Math.abs(uv[1] - 1.6) < 0.001,
    'equipo B arriba (zona 1 en su esquina)');
  uv = BoardLayout.toVisual(10.2, 7.0); // zona 4 equipo B
  ok(Math.abs(uv[0] - 7.0) < 0.001 && Math.abs(uv[1] - 7.8) < 0.001,
    'equipo B junto a la red (zona 4)');

  // Red horizontal en el centro; líneas de 3 m a v=6 y v=12.
  near(BoardLayout.toVisual(9, 4.5)[1], 9, 'red en v=9');
  near(BoardLayout.toVisual(12, 4.5)[1], 6, 'línea de 3 m de arriba en v=6');
  near(BoardLayout.toVisual(6, 4.5)[1], 12, 'línea de 3 m de abajo en v=12');

  // Ida y vuelta exacta en la pista.
  const court = [[0, 0], [18, 9], [4.5, 4.5], [8.5, 9.5],
                 [9.5, -0.5], [-0.3, 2], [18, 4.5]];
  court.forEach(([x, y]) => {
    const v = BoardLayout.toVisual(x, y);
    const back = BoardLayout.toInternal(v[0], v[1]);
    ok(Math.abs(back[0] - x) < 0.001 && Math.abs(back[1] - y) < 0.001,
      `ida y vuelta en pista (${x}, ${y})`);
  });

  // Banquillo interno -> franja derecha a todo el alto.
  uv = BoardLayout.toVisual(18.7, 0);
  ok(Math.abs(uv[0] - BoardLayout.BENCH_U0) < 0.001 && Math.abs(uv[1]) < 0.001,
    'banquillo: esquina interna a la franja (arriba)');
  uv = BoardLayout.toVisual(21.3, 9);
  ok(Math.abs(uv[0] - BoardLayout.BENCH_U1) < 0.001 &&
     Math.abs(uv[1] - 18) < 0.001,
    'banquillo: esquina interna a la franja (abajo)');
  uv = BoardLayout.toVisual(20, 4.5);
  ok(uv[0] > BoardLayout.BENCH_U0 && uv[0] < BoardLayout.BENCH_U1 &&
     Math.abs(uv[1] - 9) < 0.001,
    'banquillo: centro de la franja a media altura');
  ok(BoardLayout.isBenchInternal(20, 4.5) &&
     !BoardLayout.isBenchInternal(18, 4.5),
    'isBenchInternal distingue el banquillo');

  // Ida y vuelta exacta en el banquillo.
  const bench = [[18.2, 0], [20, 4.5], [21.3, 9], [19, 7.5]];
  bench.forEach(([x, y]) => {
    const v = BoardLayout.toVisual(x, y);
    const back = BoardLayout.toInternal(v[0], v[1]);
    ok(Math.abs(back[0] - x) < 0.001 && Math.abs(back[1] - y) < 0.001,
      `ida y vuelta en banquillo (${x}, ${y})`);
  });

  // El dedo en la franja es banquillo para ambos equipos, a su altura.
  let xy = BoardLayout.toInternal(10.8, 3); // franja, arriba
  ok(PlayerBounds.isAllowed(true, xy[0], xy[1]) &&
     PlayerBounds.isAllowed(false, xy[0], xy[1]) &&
     Math.abs(BoardLayout.toVisual(xy[0], xy[1])[1] - 3) < 0.001,
    'dedo en la franja arriba: banquillo permitido a ambos');
  xy = BoardLayout.toInternal(10.8, 15); // franja, abajo
  ok(PlayerBounds.isBench(xy[0], xy[1]) &&
     Math.abs(BoardLayout.toVisual(xy[0], xy[1])[1] - 15) < 0.001,
    'dedo en la franja abajo: banquillo a la altura del dedo');
  ok(!BoardLayout.isBenchVisual(9.4, 9) &&
     BoardLayout.isBenchVisual(BoardLayout.BENCH_ENTER_U, 9),
    'dedo en la pista no es banquillo');

  // Mundo visual vertical.
  const worldW = BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0;
  const worldH = BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0;
  ok(worldH > worldW && Math.abs(worldW - 12.6) < 0.001 &&
     Math.abs(worldH - 19.6) < 0.001,
    'mundo visual vertical (más alto que ancho)');
}

// ------------------------------------------------------------------
// BoardGesture: tap, pulsación larga, cancelación y menuPosition
// ------------------------------------------------------------------
{
  const g = new BoardGesture(33);

  g.down(1000);
  ok(g.isPending() && !g.isDragging(), 'al bajar queda pendiente');
  eq(g.up(1150), 'tap', 'toque corto sin moverse = tap');
  ok(!g.isPending() && !g.isDragging(), 'al soltar vuelve a reposo');

  g.down(1000);
  eq(g.timer(1200), false, 'temporizador antes de tiempo no arrastra');
  eq(g.up(1250), 'tap', 'y al soltar sigue siendo tap');

  g.down(1000);
  eq(g.timer(1000 + BoardGesture.LONG_PRESS_MS), true,
    'pulsación larga entra en arrastre');
  ok(g.isDragging() && !g.isPending(), 'arrastrando tras la pulsación larga');
  eq(g.move(400), false, 'arrastrando se puede mover lejos sin cancelar');
  eq(g.up(2000), 'drag_end', 'soltar tras arrastrar = drag_end');

  g.down(1000);
  eq(g.move(80), true, 'moverse antes de la pulsación larga cancela');
  ok(!g.isPending() && !g.isDragging(), 'cancelado no está pendiente');
  eq(g.timer(2000), false, 'cancelado: el temporizador ya no arrastra');
  eq(g.up(2100), 'none', 'cancelado: al soltar ni menú ni arrastre');

  g.down(1000);
  eq(g.move(20), false, 'moverse dentro de la tolerancia no cancela');
  eq(g.up(1100), 'tap', 'y el toque sigue valiendo');

  g.down(1000);
  eq(g.up(1000 + BoardGesture.LONG_PRESS_MS + 50), 'none',
    'soltar pasado el umbral sin temporizador no es toque');

  g.down(1000);
  g.timer(1000 + BoardGesture.LONG_PRESS_MS);
  g.cancel();
  ok(!g.isPending() && !g.isDragging() && g.up(2000) === 'none',
    'cancelación del sistema deja el gesto en reposo');

  eq(g.up(3000), 'none', 'soltar sin gesto = none');
  ok(BoardGesture.LONG_PRESS_MS >= 250 && BoardGesture.LONG_PRESS_MS <= 300,
    'pulsación larga corta (250-300 ms)');

  // Posición del menú: vista tipo Pixel 1080x1980, menú 540x660.
  const VW = 1080, VH = 1980, MW = 540, MH = 660;
  const MARGIN = 22, GAP = 22, R = 43;
  const inside = (pos, vw = VW, vh = VH) =>
    pos[0] >= MARGIN - 0.01 && pos[1] >= MARGIN - 0.01 &&
    pos[0] + MW <= vw - MARGIN + 0.01 &&
    pos[1] + MH <= vh - MARGIN + 0.01;

  let pos = BoardGesture.menuPosition(540, 1400, R, MW, MH, VW, VH, MARGIN, GAP);
  ok(pos[2] === 1 && inside(pos) && Math.abs(pos[0] + MW / 2 - 540) < 1,
    'jugador abajo: menú encima y centrado');
  near(pos[1], 1400 - R - GAP - MH, 'menú encima pegado al jugador');

  pos = BoardGesture.menuPosition(540, 300, R, MW, MH, VW, VH, MARGIN, GAP);
  ok(pos[2] === 0 && inside(pos), 'jugador arriba: menú debajo');
  near(pos[1], 300 + R + GAP, 'menú debajo pegado al jugador');

  pos = BoardGesture.menuPosition(540, 990, R, MW, MH, VW, VH, MARGIN, GAP);
  ok(pos[2] === 1 && inside(pos),
    'jugador junto a la red (centro): menú encima y dentro');

  const anchors = [
    [60, 60], [1020, 60], [60, 1920], [1020, 1920], // esquinas
    [60, 990], [1020, 990],                          // laterales
    [540, 40], [540, 1940],                          // fondos
    [990, 200], [990, 990], [990, 1800],             // banquillo
    [540, 990], [200, 500], [880, 1500]
  ];
  anchors.forEach(([ax, ay]) => {
    const p = BoardGesture.menuPosition(ax, ay, R, MW, MH, VW, VH, MARGIN, GAP);
    ok(inside(p), `menú entero dentro con jugador en (${ax}, ${ay})`);
  });

  pos = BoardGesture.menuPosition(990, 990, R, MW, MH, VW, VH, MARGIN, GAP);
  ok(pos[0] + MW <= VW - MARGIN + 0.01 && pos[0] < 990 - MW / 2,
    'banquillo: menú desplazado a la izquierda, sin salirse');

  pos = BoardGesture.menuPosition(60, 1400, R, MW, MH, VW, VH, MARGIN, GAP);
  ok(Math.abs(pos[0] - MARGIN) < 0.01 && inside(pos),
    'esquina izquierda: menú pegado al margen izquierdo');

  pos = BoardGesture.menuPosition(1020, 1400, R, MW, MH, VW, VH, MARGIN, GAP);
  ok(Math.abs(pos[0] + MW - (VW - MARGIN)) < 0.01 && inside(pos),
    'esquina derecha: menú pegado al margen derecho');

  // Vista pequeña donde el menú no cabe entero ni encima ni debajo.
  pos = BoardGesture.menuPosition(300, 400, R, MW, MH, 600, 800, MARGIN, GAP);
  ok(inside(pos, 600, 800), 'vista pequeña: menú recortado a los márgenes');
}

// ------------------------------------------------------------------
// BoardState: posiciones, serialización y saneado al cargar
// ------------------------------------------------------------------
{
  const s = new BoardState();
  eq(s.players.length, 12, '12 jugadores');
  deepEq(s.players[0], [1.6, 7.0], 'zona 1 equipo A');
  deepEq(s.players[6], [16.4, 2.0], 'zona 1 equipo B (espejo)');
  deepEq(s.ball, [8.1, 4.5], 'balón inicial');
  deepEq(s.drawings, [], 'sin dibujos al empezar');
  deepEq(s.icons, [], 'sin iconos al empezar');
  ok(s.players.every((p, i) => PlayerBounds.isAllowed(i < 6, p[0], p[1])),
    'posiciones iniciales permitidas');

  // resetPositions no toca dibujos ni iconos.
  s.players[0] = [20, 2];
  s.ball = [9, 9];
  s.drawings.push({ arrow: true, color: '#ff0000', width: 0.09,
                    pts: [[1, 1], [2, 2]] });
  s.icons.push({ type: 3, x: 5, y: 4.5 });
  s.resetPositions();
  deepEq(s.players[0], [1.6, 7.0], 'resetPositions restaura jugadores');
  deepEq(s.ball, [8.1, 4.5], 'resetPositions restaura el balón');
  eq(s.drawings.length, 1, 'resetPositions no borra dibujos');
  eq(s.icons.length, 1, 'resetPositions no borra iconos');

  // toJSON: objeto serializable con colores CSS; ida y vuelta.
  const obj = s.toJSON();
  const reparsed = JSON.parse(JSON.stringify(obj));
  deepEq(reparsed, obj, 'toJSON es serializable tal cual');
  eq(obj.drawings[0].color, '#ff0000', 'color del dibujo como string CSS');
  const s2 = BoardState.fromJSON(obj);
  deepEq(s2.players, s.players, 'ida y vuelta: jugadores');
  deepEq(s2.ball, s.ball, 'ida y vuelta: balón');
  deepEq(s2.drawings, s.drawings, 'ida y vuelta: dibujos');
  deepEq(s2.icons, s.icons, 'ida y vuelta: iconos');
  const s3 = BoardState.fromJSON(JSON.stringify(obj));
  deepEq(s3.toJSON(), obj, 'fromJSON acepta cadena JSON');

  // Al cargar se sanean los jugadores que invaden; el banquillo vale.
  const old = s.toJSON();
  old.players[0] = [12, 3];   // izquierdo invadiendo
  old.players[1] = [20, 2];   // izquierdo en el banquillo
  old.players[6] = [5, 6];    // derecho invadiendo
  const s4 = BoardState.fromJSON(old);
  deepEq(s4.players[0], [8.5, 3], 'fromJSON sanea al invasor izquierdo');
  deepEq(s4.players[1], [20, 2], 'fromJSON respeta el banquillo');
  deepEq(s4.players[6], [9.5, 6], 'fromJSON sanea al invasor derecho');

  // Color entero de Android (jugada guardada por la app) -> CSS.
  const android = s.toJSON();
  android.drawings = [{ arrow: false, color: 0xFF1565C0, width: 0.12,
                        pts: [[0, 0], [1, 1], [2, 0]] }];
  eq(BoardState.fromJSON(android).drawings[0].color, '#1565c0',
    'color ARGB de Android se convierte a CSS');

  // Dibujos con menos de 2 puntos se descartan; valores por defecto.
  const partial = BoardState.fromJSON({
    drawings: [
      { arrow: true, color: '#00ff00', width: 0.09, pts: [[1, 1]] },
      { pts: [[0, 0], [3, 3]] }
    ],
    icons: [{ type: 2, x: 7, y: 4 }, {}]
  });
  eq(partial.drawings.length, 1, 'dibujo de un punto descartado');
  deepEq(partial.drawings[0],
    { arrow: false, color: '#000000', width: 0.09, pts: [[0, 0], [3, 3]] },
    'dibujo sin campos usa valores por defecto');
  deepEq(partial.icons[1], { type: 0, x: 9, y: 4.5 },
    'icono sin campos usa valores por defecto');

  // Datos ausentes o corruptos: estado inicial.
  [null, '', '{}', 'no es json', 42].forEach((bad) => {
    const st = BoardState.fromJSON(bad);
    deepEq(st.players[0], [1.6, 7.0],
      `fromJSON(${JSON.stringify(bad)}) devuelve el estado inicial`);
  });
}

console.log(`OK — ${checks} comprobaciones superadas`);

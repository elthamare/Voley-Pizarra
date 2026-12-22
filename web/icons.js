'use strict';
/*
 * Pictogramas de acción de la pizarra, portados de
 * src/com/ithmn/voleypizarra/IconArt.java (geometría normalizada:
 * centro 0,0, radio del icono 1, y hacia abajo) y de su CanvasSink
 * en BoardView.java (extremos redondos, trazo mínimo 1px, punteado
 * [0.16r, 0.13r], letra en negrita centrada).
 *
 * No existe una simbología oficial de acciones para pizarras de
 * voley (las letras S/R/C/G/B son abreviaturas de scouting), así
 * que cada icono es un dibujo reconocible —balón, manos, red— con
 * la letra como distintivo pequeño en la esquina inferior derecha.
 *
 * Uso en navegador:
 *   VoleyIcons.drawIcon(ctx, type, cx, cy, r);  // type 0..4
 *   var canvas = VoleyIcons.iconCanvas(type, 48); // para botones HTML
 * En Node se exporta con module.exports y no se toca `document`
 * hasta que se llama a iconCanvas().
 */
(function (global) {
  var ACTION_NAMES = ['Saque', 'Recepción', 'Colocación', 'Golpeo', 'Bloqueo'];
  // IconArt.COLORS: ámbar, turquesa, morado, rojo, gris azulado.
  var ACTION_COLORS = ['#F9A825', '#00838F', '#6A1B9A', '#C62828', '#37474F'];
  var ACTION_LETTERS = ['S', 'R', 'C', 'G', 'B'];

  var DARK = '#263238';
  var WHITE = '#FFFFFF';
  var ORANGE_DARK = '#E65100'; // el ámbar solo no contrasta con blanco
  var GRID = '#90A4AE';

  function normalizeType(type) {
    var t = Math.trunc(Number(type));
    if (!isFinite(t)) return 0;
    return Math.min(4, Math.max(0, t));
  }

  /*
   * Dibuja el icono completo (círculo blanco, borde de color,
   * pictograma y letra en la esquina) centrado en (cx, cy) con
   * radio r, en un contexto Canvas 2D. No altera el estado del
   * contexto al salir (save/restore).
   */
  function drawIcon(ctx, type, cx, cy, r) {
    type = normalizeType(type);
    var color = ACTION_COLORS[type];

    // --- Sink equivalente al de BoardView, en coordenadas normalizadas ---
    function X(v) { return cx + v * r; }
    function Y(v) { return cy + v * r; }

    function strokeSetup(strokeColor, w, dashed) {
      ctx.strokeStyle = strokeColor;
      ctx.lineWidth = Math.max(1, w * r);
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.setLineDash(dashed ? [r * 0.16, r * 0.13] : []);
    }

    function circle(x, y, rad, fill, stroke, strokeW) {
      if (fill) {
        ctx.beginPath();
        ctx.arc(X(x), Y(y), rad * r, 0, Math.PI * 2);
        ctx.fillStyle = fill;
        ctx.fill();
      }
      if (stroke) {
        ctx.beginPath();
        ctx.arc(X(x), Y(y), rad * r, 0, Math.PI * 2);
        strokeSetup(stroke, strokeW, false);
        ctx.stroke();
      }
    }

    function line(x1, y1, x2, y2, lineColor, w) {
      ctx.beginPath();
      ctx.moveTo(X(x1), Y(y1));
      ctx.lineTo(X(x2), Y(y2));
      strokeSetup(lineColor, w, false);
      ctx.stroke();
    }

    function quad(x1, y1, qcx, qcy, x2, y2, quadColor, w, dashed) {
      ctx.beginPath();
      ctx.moveTo(X(x1), Y(y1));
      ctx.quadraticCurveTo(X(qcx), Y(qcy), X(x2), Y(y2));
      strokeSetup(quadColor, w, dashed);
      ctx.stroke();
      ctx.setLineDash([]);
    }

    function polygon(xs, ys, fill) {
      ctx.beginPath();
      ctx.moveTo(X(xs[0]), Y(ys[0]));
      for (var i = 1; i < xs.length; i++) ctx.lineTo(X(xs[i]), Y(ys[i]));
      ctx.closePath();
      ctx.fillStyle = fill;
      ctx.fill();
    }

    function roundRect(x, y, w, h, rad, fill, stroke, strokeW) {
      var rx = X(x), ry = Y(y), rw = w * r, rh = h * r, rr = rad * r;
      function path() {
        ctx.beginPath();
        if (typeof ctx.roundRect === 'function') {
          ctx.roundRect(rx, ry, rw, rh, rr);
        } else { // navegadores antiguos sin ctx.roundRect
          ctx.moveTo(rx + rr, ry);
          ctx.lineTo(rx + rw - rr, ry);
          ctx.arcTo(rx + rw, ry, rx + rw, ry + rr, rr);
          ctx.lineTo(rx + rw, ry + rh - rr);
          ctx.arcTo(rx + rw, ry + rh, rx + rw - rr, ry + rh, rr);
          ctx.lineTo(rx + rr, ry + rh);
          ctx.arcTo(rx, ry + rh, rx, ry + rh - rr, rr);
          ctx.lineTo(rx, ry + rr);
          ctx.arcTo(rx, ry, rx + rr, ry, rr);
          ctx.closePath();
        }
      }
      if (fill) {
        path();
        ctx.fillStyle = fill;
        ctx.fill();
      }
      if (stroke) {
        path();
        strokeSetup(stroke, strokeW, false);
        ctx.stroke();
      }
    }

    function text(s, x, y, size, textColor) {
      ctx.fillStyle = textColor;
      ctx.font = 'bold ' + (size * r) + 'px sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(s, X(x), Y(y));
    }

    // --- Pictogramas (misma geometría que IconArt.java) ---

    /** Balón blanco con costuras de color. */
    function ball(x, y, rad, seam) {
      circle(x, y, rad, WHITE, DARK, 0.08);
      quad(x - rad * 0.92, y - rad * 0.35, x, y + rad * 0.45,
        x + rad * 0.92, y - rad * 0.35, seam, 0.09, false);
      quad(x - rad * 0.35, y - rad * 0.92, x + rad * 0.45, y,
        x - rad * 0.35, y + rad * 0.92, seam, 0.09, false);
    }

    /** Saque: balón que sale en arco punteado desde la línea de fondo. */
    function saque() {
      line(-0.74, 0.74, -0.30, 0.74, DARK, 0.09); // línea de fondo
      quad(-0.66, 0.62, -0.58, -0.30, 0.10, -0.40,
        ORANGE_DARK, 0.09, true); // trayectoria
      polygon([0.24, -0.02, 0.04], [-0.42, -0.52, -0.18], ORANGE_DARK); // punta
      ball(0.40, -0.38, 0.32, ORANGE_DARK);
    }

    /** Recepción: plataforma de antebrazos con el balón encima. */
    function recepcion() {
      ball(0, -0.50, 0.33, color);
      // Antebrazos en V abierta, manos juntas en el centro.
      line(-0.76, -0.04, -0.04, 0.36, DARK, 0.20);
      line(0.76, -0.04, 0.04, 0.36, DARK, 0.20);
      // Mangas de color en los extremos.
      line(-0.76, -0.04, -0.54, 0.08, color, 0.22);
      line(0.76, -0.04, 0.54, 0.08, color, 0.22);
      circle(0, 0.38, 0.15, WHITE, DARK, 0.07); // manos unidas
    }

    /** Colocación: cestita de manos sobre la cabeza, balón encima. */
    function colocacion() {
      ball(0, -0.50, 0.34, color);
      // Manos abiertas bajo el balón, dedos hacia arriba.
      [-1, 1].forEach(function (sign) {
        quad(sign * 0.58, -0.04, sign * 0.48, 0.34,
          sign * 0.12, 0.30, DARK, 0.17, false); // palma
        line(sign * 0.58, -0.04, sign * 0.66, -0.30, DARK, 0.10);
        line(sign * 0.50, 0.04, sign * 0.52, -0.26, DARK, 0.10);
        line(sign * 0.41, 0.10, sign * 0.38, -0.18, DARK, 0.10);
      });
      circle(0, 0.54, 0.22, WHITE, DARK, 0.08); // cabeza
    }

    /** Golpeo: mano que remata el balón hacia abajo, con impacto. */
    function golpeo() {
      // Líneas de impacto a la izquierda del balón.
      line(-0.68, -0.68, -0.52, -0.52, color, 0.09);
      line(-0.80, -0.28, -0.64, -0.28, color, 0.09);
      line(-0.68, 0.10, -0.52, -0.04, color, 0.09);
      ball(-0.24, -0.24, 0.37, color);
      // Brazo desde arriba a la derecha y mano sobre el balón.
      line(0.62, -0.68, 0.06, -0.46, DARK, 0.18);
      line(0.62, -0.68, 0.42, -0.59, color, 0.20); // manga
      circle(0.02, -0.44, 0.15, WHITE, DARK, 0.07); // mano
      // Flecha del golpe, diagonal hacia abajo.
      line(-0.14, 0.14, 0.14, 0.44, color, 0.15);
      polygon([0.34, -0.06, 0.36], [0.66, 0.56, 0.30], color);
    }

    /** Bloqueo: dos manos abiertas sobre la red, formando muro. */
    function bloqueo() {
      // Red: banda superior y malla.
      [-0.66, -0.44, -0.22, 0, 0.22, 0.44, 0.66].forEach(function (x) {
        line(x, 0.20, x, 0.76, GRID, 0.05);
      });
      line(-0.78, 0.39, 0.78, 0.39, GRID, 0.05);
      line(-0.78, 0.58, 0.78, 0.58, GRID, 0.05);
      line(-0.78, 0.76, 0.78, 0.76, GRID, 0.05);
      line(-0.78, 0.20, 0.78, 0.20, color, 0.14); // banda
      // Manos sobre la red.
      [-1, 1].forEach(function (sign) {
        var handCx = sign * 0.40;
        line(handCx, 0.04, handCx, 0.20, DARK, 0.16); // muñeca
        roundRect(handCx - 0.21, -0.44, 0.42, 0.50, 0.10,
          WHITE, DARK, 0.08); // palma
        // Dedos extendidos hacia arriba.
        line(handCx - 0.14, -0.42, handCx - 0.17, -0.74, DARK, 0.10);
        line(handCx, -0.44, handCx, -0.78, DARK, 0.10);
        line(handCx + 0.14, -0.42, handCx + 0.17, -0.74, DARK, 0.10);
        // Pulgar hacia el centro.
        line(handCx - sign * 0.20, -0.18, handCx - sign * 0.34, -0.38, DARK, 0.09);
      });
    }

    ctx.save();
    try {
      circle(0, 0, 0.96, WHITE, color, 0.13);
      switch (type) {
        case 0: saque(); break;
        case 1: recepcion(); break;
        case 2: colocacion(); break;
        case 3: golpeo(); break;
        default: bloqueo(); break;
      }
      // Distintivo con la letra en la esquina inferior derecha
      // (en el saque, naranja oscuro: el ámbar no contrasta con blanco).
      circle(0.68, 0.68, 0.30, type === 0 ? ORANGE_DARK : color, WHITE, 0.06);
      text(ACTION_LETTERS[type], 0.68, 0.68, 0.42, WHITE);
    } finally {
      ctx.restore();
    }
  }

  /*
   * Canvas offscreen (size x size) con el icono, listo para
   * insertar en botones HTML. El radio deja sitio al borde del
   * círculo y al distintivo de la letra sin recortarlos.
   */
  function iconCanvas(type, size) {
    var canvas = document.createElement('canvas');
    canvas.width = size;
    canvas.height = size;
    var ctx = canvas.getContext('2d');
    drawIcon(ctx, type, size / 2, size / 2, size * 0.485);
    return canvas;
  }

  var VoleyIcons = {
    ACTION_NAMES: ACTION_NAMES,
    ACTION_COLORS: ACTION_COLORS,
    ACTION_LETTERS: ACTION_LETTERS,
    drawIcon: drawIcon,
    iconCanvas: iconCanvas
  };

  global.VoleyIcons = VoleyIcons;
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = VoleyIcons;
  }
})(typeof globalThis !== 'undefined' ? globalThis : this);

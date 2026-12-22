'use strict';
/* Voley Pizarra web: marcador, pizarra y técnica.
   Equivalente a la app Android v1.7, sin dependencias. */
(function () {
  var L = window.VoleyLogic;
  var $ = function (id) { return document.getElementById(id); };

  function lsGet(key, fallback) {
    try {
      var v = localStorage.getItem(key);
      return v == null ? fallback : JSON.parse(v);
    } catch (e) { return fallback; }
  }
  function lsSet(key, value) {
    try { localStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* sin almacenamiento */ }
  }
  function onColor(hex) {
    var n = parseInt(hex.slice(1), 16);
    var lum = (0.299 * (n >> 16 & 255) + 0.587 * (n >> 8 & 255) + 0.114 * (n & 255)) / 255;
    return lum > 0.6 ? '#212121' : '#ffffff';
  }

  var toastTimer = null;
  function toast(msg) {
    var t = $('toast');
    t.textContent = msg;
    t.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { t.hidden = true; }, 2600);
  }

  /* Diálogo genérico: showDialog(título, cuerpo, [{label, primary, danger, value}])
     cuerpo: string o nodo. Devuelve Promise con el value elegido o null. */
  function showDialog(title, body, buttons) {
    return new Promise(function (resolve) {
      var dlg = $('dialog');
      $('dialog-title').textContent = title;
      var bodyEl = $('dialog-body');
      bodyEl.textContent = '';
      if (typeof body === 'string') bodyEl.textContent = body;
      else if (body) bodyEl.appendChild(body);
      var btns = $('dialog-buttons');
      btns.textContent = '';
      var done = false;
      function finish(value) {
        if (done) return;
        done = true;
        dlg.removeEventListener('close', onClose);
        if (dlg.open) dlg.close();
        resolve(value);
      }
      function onClose() { finish(null); }
      dlg.addEventListener('close', onClose);
      (buttons || [{ label: 'Cerrar', value: null }]).forEach(function (b) {
        var btn = document.createElement('button');
        btn.type = 'button';
        btn.textContent = b.label;
        if (b.primary) btn.className = 'primary';
        if (b.danger) btn.className = 'danger';
        btn.addEventListener('click', function () { finish(b.value); });
        btns.appendChild(btn);
      });
      dlg.showModal();
      var input = bodyEl.querySelector('input');
      if (input) { input.focus(); input.select(); }
    });
  }

  /* ================= Marcador ================= */
  var PALETTE = ['#1565c0', '#c62828', '#2e7d32', '#ef6c00', '#6a1b9a',
    '#ad1457', '#00838f', '#f9a825', '#37474f', '#4e342e'];
  var PALETTE_NAMES = ['Azul', 'Rojo', 'Verde', 'Naranja', 'Morado',
    'Rosa', 'Turquesa', 'Amarillo', 'Gris', 'Marrón'];

  var match = null;
  var vibration = true;
  var configFormat = 3;
  var configColors = [PALETTE[0], PALETTE[1]];
  var wakeLock = null;

  function loadMatch() {
    var saved = lsGet('vp.match', null);
    vibration = !saved || saved.vibration !== false;
    if (saved && saved.exists) {
      match = new L.Match(saved.format || 3,
        saved.nameA || 'Equipo A', saved.nameB || 'Equipo B',
        saved.colorA || PALETTE[0], saved.colorB || PALETTE[1]);
      match.loadPoints(saved.points || '');
    } else {
      match = null;
    }
  }
  function saveMatch() {
    var data = { vibration: vibration, exists: !!match };
    if (match) {
      data.format = match.format;
      data.nameA = match.names[0];
      data.nameB = match.names[1];
      data.colorA = match.colors[0];
      data.colorB = match.colors[1];
      data.points = match.pointsToString();
    }
    lsSet('vp.match', data);
  }
  function vibrate(pattern) {
    if (vibration && navigator.vibrate) navigator.vibrate(pattern);
  }
  function requestWakeLock() {
    if (!('wakeLock' in navigator) || wakeLock) return;
    navigator.wakeLock.request('screen').then(function (lock) {
      wakeLock = lock;
      lock.addEventListener('release', function () { wakeLock = null; });
    }).catch(function () { /* no disponible */ });
  }
  function releaseWakeLock() {
    if (wakeLock) { wakeLock.release().catch(function () {}); wakeLock = null; }
  }
  document.addEventListener('visibilitychange', function () {
    if (document.visibilityState === 'visible' && currentView === 'score') requestWakeLock();
  });

  function buildConfig() {
    var wrap = $('config-teams');
    wrap.textContent = '';
    ['A', 'B'].forEach(function (letter, t) {
      var label = document.createElement('p');
      label.className = 'label';
      label.textContent = 'Equipo ' + letter;
      wrap.appendChild(label);
      var input = document.createElement('input');
      input.type = 'text';
      input.className = 'team-name';
      input.id = 'config-name-' + t;
      input.maxLength = 30;
      input.autocomplete = 'off';
      wrap.appendChild(input);
      var palette = document.createElement('div');
      palette.className = 'palette';
      PALETTE.forEach(function (color, i) {
        var s = document.createElement('button');
        s.type = 'button';
        s.className = 'swatch';
        s.style.background = color;
        s.style.color = onColor(color);
        s.title = PALETTE_NAMES[i];
        s.setAttribute('aria-label', PALETTE_NAMES[i]);
        s.dataset.team = t;
        s.dataset.color = color;
        s.addEventListener('click', function () {
          configColors[t] = color;
          refreshSwatches();
        });
        palette.appendChild(s);
      });
      wrap.appendChild(palette);
    });
    $('fmt-3').addEventListener('click', function () { configFormat = 3; refreshFormat(); });
    $('fmt-5').addEventListener('click', function () { configFormat = 5; refreshFormat(); });
    $('score-config').addEventListener('submit', function (e) {
      e.preventDefault();
      var a = $('config-name-0').value.trim() || 'Equipo A';
      var b = $('config-name-1').value.trim() || 'Equipo B';
      vibration = $('config-vibration').checked;
      match = new L.Match(configFormat, a, b, configColors[0], configColors[1]);
      saveMatch();
      showScoreMatch();
    });
    $('config-back').addEventListener('click', showScoreMatch);
  }
  function refreshFormat() {
    $('fmt-3').classList.toggle('selected', configFormat === 3);
    $('fmt-5').classList.toggle('selected', configFormat === 5);
  }
  function refreshSwatches() {
    document.querySelectorAll('.swatch').forEach(function (s) {
      var sel = configColors[+s.dataset.team] === s.dataset.color;
      s.classList.toggle('selected', sel);
      s.textContent = sel ? '✓' : '';
    });
  }
  function showScoreConfig() {
    configFormat = match ? match.format : 3;
    configColors = match ? [match.colors[0], match.colors[1]] : [PALETTE[0], PALETTE[1]];
    $('config-name-0').value = match ? match.names[0] : 'Equipo A';
    $('config-name-1').value = match ? match.names[1] : 'Equipo B';
    $('config-vibration').checked = vibration;
    $('config-back').hidden = !match;
    refreshFormat();
    refreshSwatches();
    $('score-config').hidden = false;
    $('score-match').hidden = true;
  }
  function showScoreMatch() {
    $('score-config').hidden = true;
    $('score-match').hidden = false;
    refreshScore();
  }
  function setsSummary() {
    return match.closedSets.map(function (s) { return s[0] + '-' + s[1]; }).join('  ·  ');
  }
  function refreshScore() {
    if (!match) return;
    $('score-header').textContent = match.finished
      ? '🏆 ' + match.names[match.winner] + ' gana ' + match.setsA + ' - ' + match.setsB
      : 'Set ' + match.currentSetNumber() + ' de ' + match.format +
        '  ·  a ' + match.currentTarget() + ' puntos';
    var hist = setsSummary();
    $('score-history').textContent = hist ? 'Sets: ' + hist : 'Sin sets cerrados todavía';
    for (var t = 0; t < 2; t++) {
      var panel = $('panel-' + t);
      panel.style.background = match.colors[t];
      panel.style.color = onColor(match.colors[t]);
      panel.classList.toggle('dark-text', onColor(match.colors[t]) === '#212121');
      panel.classList.toggle('loser', match.finished && match.winner !== t);
      panel.querySelector('.panel-name').textContent = match.names[t];
      var pts = t === 0 ? match.currentA : match.currentB;
      if (match.finished && match.closedSets.length) {
        pts = match.closedSets[match.closedSets.length - 1][t];
      }
      panel.querySelector('.panel-points').textContent = pts;
      var won = t === 0 ? match.setsA : match.setsB;
      var dots = 'Sets ';
      for (var i = 0; i < match.setsToWin(); i++) dots += i < won ? '●' : '○';
      panel.querySelector('.panel-sets').textContent = dots + '  ' + won;
      var minus = panel.querySelector('.minus');
      minus.disabled = !match.canSubtract(t);
      minus.setAttribute('aria-label', 'Restar un punto a ' + match.names[t]);
      panel.setAttribute('aria-label', 'Sumar un punto a ' + match.names[t]);
    }
    $('score-undo').disabled = !match.canUndo();
    $('score-vibration').textContent = vibration ? '🔔 Vibración' : '🔕 Vibración';
  }
  function onPoint(team) {
    if (match.finished) { toast('El partido ya ha terminado'); return; }
    var result = match.addPoint(team);
    saveMatch();
    refreshScore();
    if (result === 2) {
      vibrate([120, 80, 120, 80, 250]);
      var last = match.closedSets[match.closedSets.length - 1];
      showDialog('🏆 ¡' + match.names[match.winner] + ' gana el partido!',
        'Sets: ' + match.setsA + ' - ' + match.setsB +
        '\nÚltimo set: ' + last[0] + ' - ' + last[1] + '\n\n' + setsSummary(),
        [{ label: 'Ver marcador', value: 'view' },
         { label: 'Partido nuevo', value: 'new', primary: true }])
        .then(function (v) { if (v === 'new') showScoreConfig(); });
    } else if (result === 1) {
      vibrate([120, 80, 200]);
      var lastSet = match.closedSets[match.closedSets.length - 1];
      var setWinner = lastSet[0] > lastSet[1] ? 0 : 1;
      showDialog('Set para ' + match.names[setWinner],
        lastSet[0] + ' - ' + lastSet[1] + '\nSets: ' + match.setsA + ' - ' + match.setsB,
        [{ label: 'Seguir', value: 'ok', primary: true }]);
    } else {
      vibrate(40);
    }
  }
  function initScore() {
    buildConfig();
    loadMatch();
    [0, 1].forEach(function (t) {
      var panel = $('panel-' + t);
      panel.addEventListener('click', function () { onPoint(t); });
      panel.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onPoint(t); }
      });
      panel.querySelector('.minus').addEventListener('click', function (e) {
        e.stopPropagation();
        if (match.subtractPoint(t)) {
          saveMatch();
          refreshScore();
          vibrate([25, 40, 25]);
        }
      });
    });
    $('score-undo').addEventListener('click', function () {
      if (match.undo()) { saveMatch(); refreshScore(); }
    });
    $('score-vibration').addEventListener('click', function () {
      vibration = !vibration;
      saveMatch();
      refreshScore();
      if (vibration) vibrate(40);
    });
    $('score-new').addEventListener('click', function () {
      showDialog('¿Partido nuevo?', 'Se perderá el marcador actual.',
        [{ label: 'Cancelar', value: null },
         { label: 'Sí, nuevo', value: 'new', primary: true }])
        .then(function (v) { if (v === 'new') showScoreConfig(); });
    });
  }
  function enterScore() {
    requestWakeLock();
    if (match) showScoreMatch(); else showScoreConfig();
  }

  /* ================= Pizarra ================= */
  var MODE_MOVE = 0, MODE_ARROW = 1, MODE_FREE = 2, MODE_ERASE = 4;
  var DRAW_COLORS = ['#212121', '#c62828', '#1565c0', '#2e7d32', '#f9a825', '#ffffff'];
  var DRAW_COLOR_NAMES = ['Negro', 'Rojo', 'Azul', 'Verde', 'Amarillo', 'Blanco'];
  var WIDTHS = [0.05, 0.09, 0.16];
  var WIDTH_NAMES = ['Fino', 'Medio', 'Grueso'];
  var Layout = L.BoardLayout;

  var board = {
    state: null,
    mode: MODE_MOVE,
    drawColor: DRAW_COLORS[0],
    drawWidth: WIDTHS[1],
    teamColors: ['#1565c0', '#c62828'],
    undoStack: [],
    redoStack: [],
    menuPlayer: -1,
    highlightPlayer: -1,
    tempDrawing: null,
    dragKind: -1, dragIndex: -1,
    dragOffU: 0, dragOffV: 0, dragStartX: 0, dragStartY: 0,
    dragMoved: false, snapshotPending: false,
    swallow: false, downPx: 0, downPy: 0,
    gesture: null, longPressTimer: null, pointerId: null
  };
  var canvas, ctx, boardW = 0, boardH = 0;

  function boardScale(w, h) {
    return Math.min(w / (Layout.WORLD_U1 - Layout.WORLD_U0),
      h / (Layout.WORLD_V1 - Layout.WORLD_V0));
  }
  function pu(u, w, h) {
    var s = boardScale(w, h);
    return (w - s * (Layout.WORLD_U1 - Layout.WORLD_U0)) / 2 + (u - Layout.WORLD_U0) * s;
  }
  function pv(v, w, h) {
    var s = boardScale(w, h);
    return (h - s * (Layout.WORLD_V1 - Layout.WORLD_V0)) / 2 + (v - Layout.WORLD_V0) * s;
  }
  function sx(x, y, w, h) { return pu(Layout.toVisual(x, y)[0], w, h); }
  function sy(x, y, w, h) { return pv(Layout.toVisual(x, y)[1], w, h); }
  function visualAt(px, py) {
    var s = boardScale(boardW, boardH);
    return [Layout.WORLD_U0 + (px - (boardW - s * (Layout.WORLD_U1 - Layout.WORLD_U0)) / 2) / s,
            Layout.WORLD_V0 + (py - (boardH - s * (Layout.WORLD_V1 - Layout.WORLD_V0)) / 2) / s];
  }
  function dist(x1, y1, x2, y2) { return Math.hypot(x1 - x2, y1 - y2); }
  function clamp(v, lo, hi) { return Math.max(lo, Math.min(hi, v)); }

  function drawScene(c, w, h, exporting) {
    var s = boardScale(w, h);
    var st = board.state;
    c.fillStyle = '#2e7d32';
    c.fillRect(0, 0, w, h);
    c.fillStyle = '#f0b26b';
    c.fillRect(pu(0, w, h), pv(0, w, h), pu(9, w, h) - pu(0, w, h), pv(18, w, h) - pv(0, w, h));
    c.fillStyle = '#e89b4e';
    c.fillRect(pu(0, w, h), pv(6, w, h), pu(9, w, h) - pu(0, w, h), pv(12, w, h) - pv(6, w, h));

    // Banquillo
    var bx = pu(Layout.BENCH_U0, w, h), by = pv(Layout.BENCH_V0, w, h);
    var bw = pu(Layout.BENCH_U1, w, h) - bx, bh = pv(Layout.BENCH_V1, w, h) - by;
    c.fillStyle = '#455a64';
    roundRectPath(c, bx, by, bw, bh, s * 0.25);
    c.fill();
    c.strokeStyle = '#ffffff';
    c.lineWidth = s * 0.05;
    c.setLineDash([s * 0.25, s * 0.18]);
    roundRectPath(c, bx, by, bw, bh, s * 0.25);
    c.stroke();
    c.setLineDash([]);
    c.fillStyle = '#ffffff';
    c.font = 'bold ' + (s * 0.42) + 'px system-ui, sans-serif';
    c.textAlign = 'center';
    c.textBaseline = 'middle';
    c.save();
    c.translate(bx + bw / 2, by + bh / 2);
    c.rotate(-Math.PI / 2);
    c.fillText('BANQUILLO', 0, 0);
    c.restore();

    // Líneas
    c.strokeStyle = '#ffffff';
    c.lineWidth = s * 0.07;
    c.strokeRect(pu(0, w, h), pv(0, w, h), pu(9, w, h) - pu(0, w, h), pv(18, w, h) - pv(0, w, h));
    c.lineWidth = s * 0.06;
    [6, 12].forEach(function (v) {
      line(c, pu(0, w, h), pv(v, w, h), pu(9, w, h), pv(v, w, h));
      c.setLineDash([s * 0.2, s * 0.15]);
      line(c, pu(-0.5, w, h), pv(v, w, h), pu(0, w, h), pv(v, w, h));
      line(c, pu(9, w, h), pv(v, w, h), pu(9.5, w, h), pv(v, w, h));
      c.setLineDash([]);
    });

    // Red
    c.fillStyle = 'rgba(236,239,241,0.78)';
    c.fillRect(pu(-0.35, w, h), pv(8.93, w, h),
      pu(9.35, w, h) - pu(-0.35, w, h), pv(9.07, w, h) - pv(8.93, w, h));
    c.strokeStyle = '#37474f';
    c.lineWidth = s * 0.035;
    for (var u = -0.2; u <= 9.2; u += 0.45) {
      line(c, pu(u, w, h), pv(8.93, w, h), pu(u, w, h), pv(9.07, w, h));
    }
    c.fillStyle = '#263238';
    circle(c, pu(-0.45, w, h), pv(9, w, h), s * 0.14);
    circle(c, pu(9.45, w, h), pv(9, w, h), s * 0.14);

    // Iconos
    st.icons.forEach(function (ic) {
      var cx = sx(ic.x, ic.y, w, h), cy = sy(ic.x, ic.y, w, h), r = s * L.ICON_R;
      c.fillStyle = 'rgba(0,0,0,0.27)';
      circle(c, cx + s * 0.04, cy + s * 0.06, r);
      window.VoleyIcons.drawIcon(c, ic.type, cx, cy, r);
    });

    // Jugadores
    for (var i = 0; i < 12; i++) {
      var px = sx(st.players[i][0], st.players[i][1], w, h);
      var py = sy(st.players[i][0], st.players[i][1], w, h);
      var r = s * L.PLAYER_R;
      c.fillStyle = 'rgba(0,0,0,0.27)';
      circle(c, px + s * 0.05, py + s * 0.07, r);
      c.fillStyle = board.teamColors[i < 6 ? 0 : 1];
      circle(c, px, py, r);
      c.strokeStyle = '#ffffff';
      c.lineWidth = s * 0.06;
      c.beginPath(); c.arc(px, py, r - s * 0.03, 0, Math.PI * 2); c.stroke();
      c.fillStyle = onColor(board.teamColors[i < 6 ? 0 : 1]);
      c.font = 'bold ' + (s * 0.58) + 'px system-ui, sans-serif';
      c.textAlign = 'center';
      c.textBaseline = 'middle';
      c.fillText(String(i % 6 + 1), px, py + s * 0.02);
      if (!exporting && (i === board.highlightPlayer || i === board.menuPlayer)) {
        c.strokeStyle = '#ffd54f';
        c.lineWidth = s * (i === board.highlightPlayer ? 0.11 : 0.07);
        c.beginPath(); c.arc(px, py, r + s * 0.09, 0, Math.PI * 2); c.stroke();
      }
    }

    // Balón
    var ballX = sx(st.ball[0], st.ball[1], w, h);
    var ballY = sy(st.ball[0], st.ball[1], w, h);
    var br = s * L.BALL_R;
    c.fillStyle = 'rgba(0,0,0,0.27)';
    circle(c, ballX + s * 0.04, ballY + s * 0.06, br);
    c.fillStyle = '#ffffff';
    circle(c, ballX, ballY, br);
    c.lineWidth = s * 0.045;
    c.strokeStyle = '#37474f';
    c.beginPath(); c.arc(ballX, ballY, br, 0, Math.PI * 2); c.stroke();
    c.strokeStyle = '#f9a825';
    c.beginPath();
    c.moveTo(ballX - br, ballY - br * 0.3);
    c.quadraticCurveTo(ballX, ballY + br * 0.5, ballX + br, ballY - br * 0.3);
    c.stroke();
    c.strokeStyle = '#42a5f5';
    c.beginPath();
    c.moveTo(ballX - br * 0.3, ballY - br);
    c.quadraticCurveTo(ballX + br * 0.5, ballY, ballX - br * 0.3, ballY + br);
    c.stroke();

    // Dibujos siempre encima
    st.drawings.forEach(function (d) { drawDrawing(c, d, w, h, s); });
    if (board.tempDrawing) drawDrawing(c, board.tempDrawing, w, h, s);
  }
  function circle(c, x, y, r) {
    c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.fill();
  }
  function line(c, x1, y1, x2, y2) {
    c.beginPath(); c.moveTo(x1, y1); c.lineTo(x2, y2); c.stroke();
  }
  function roundRectPath(c, x, y, w, h, r) {
    c.beginPath();
    c.moveTo(x + r, y);
    c.arcTo(x + w, y, x + w, y + h, r);
    c.arcTo(x + w, y + h, x, y + h, r);
    c.arcTo(x, y + h, x, y, r);
    c.arcTo(x, y, x + w, y, r);
    c.closePath();
  }
  function drawDrawing(c, d, w, h, s) {
    if (d.pts.length < 2) return;
    c.strokeStyle = d.color;
    c.lineWidth = Math.max(2, d.width * s);
    c.lineCap = 'round';
    c.lineJoin = 'round';
    c.beginPath();
    c.moveTo(sx(d.pts[0][0], d.pts[0][1], w, h), sy(d.pts[0][0], d.pts[0][1], w, h));
    for (var i = 1; i < d.pts.length; i++) {
      c.lineTo(sx(d.pts[i][0], d.pts[i][1], w, h), sy(d.pts[i][0], d.pts[i][1], w, h));
    }
    c.stroke();
    if (d.arrow) {
      var a = d.pts[d.pts.length - 2], b = d.pts[d.pts.length - 1];
      var va = Layout.toVisual(a[0], a[1]), vb = Layout.toVisual(b[0], b[1]);
      var ang = Math.atan2(vb[1] - va[1], vb[0] - va[0]);
      var head = Math.max(0.35, d.width * 4);
      var bx = sx(b[0], b[1], w, h), by = sy(b[0], b[1], w, h);
      c.fillStyle = d.color;
      c.beginPath();
      c.moveTo(bx, by);
      c.lineTo(bx - head * s * Math.cos(ang - 0.45), by - head * s * Math.sin(ang - 0.45));
      c.lineTo(bx - head * s * Math.cos(ang + 0.45), by - head * s * Math.sin(ang + 0.45));
      c.closePath();
      c.fill();
    }
  }
  function redrawBoard() {
    if (boardW > 0 && boardH > 0) drawScene(ctx, boardW, boardH, false);
  }
  function resizeBoard() {
    var wrap = $('board-wrap');
    var rect = wrap.getBoundingClientRect();
    var dpr = Math.min(window.devicePixelRatio || 1, 3);
    boardW = Math.max(1, Math.round(rect.width));
    boardH = Math.max(1, Math.round(rect.height));
    canvas.width = Math.round(boardW * dpr);
    canvas.height = Math.round(boardH * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    redrawBoard();
    if (board.menuPlayer >= 0) positionActionMenu();
  }

  /* --- Estado, deshacer, persistencia --- */
  function saveBoardCurrent() {
    lsSet('vp.board.current', board.state.toJSON());
  }
  function notifyBoardChanged() {
    saveBoardCurrent();
    refreshUndoRedo();
  }
  function pushUndo() {
    board.undoStack.push(JSON.stringify(board.state.toJSON()));
    if (board.undoStack.length > 60) board.undoStack.shift();
    board.redoStack.length = 0;
  }
  function refreshUndoRedo() {
    var u = $('board-undo'), r = $('board-redo');
    if (u) u.disabled = !board.undoStack.length;
    if (r) r.disabled = !board.redoStack.length;
  }
  function fixedObstacles() {
    var obs = board.state.players.map(function (p) { return [p[0], p[1], L.PLAYER_R]; });
    obs.push([board.state.ball[0], board.state.ball[1], L.BALL_R]);
    return obs;
  }
  function iconPositions() {
    return board.state.icons.map(function (ic) { return [ic.x, ic.y]; });
  }
  function applyIconPositions(positions, kept) {
    board.state.icons = kept.map(function (i) {
      var ic = board.state.icons[i];
      ic.x = positions[i][0]; ic.y = positions[i][1];
      return ic;
    });
  }
  function sanitizeIcons() {
    if (!board.state.icons.length) return;
    var positions = iconPositions();
    var kept = L.IconPlacement.sanitize(positions, fixedObstacles());
    applyIconPositions(positions, kept);
  }
  function placementFor(x, y, excludeIcon) {
    var obstacles = fixedObstacles();
    board.state.icons.forEach(function (ic, i) {
      if (i !== excludeIcon) obstacles.push([ic.x, ic.y, L.ICON_R]);
    });
    var nearest = -1, best = 1.45;
    board.state.players.forEach(function (p, i) {
      var d = dist(x, y, p[0], p[1]);
      if (d < best) { best = d; nearest = i; }
    });
    if (nearest >= 0) {
      var p = board.state.players[nearest];
      return L.IconPlacement.findSpotBeside(p[0], p[1], L.PLAYER_R, x, y, obstacles);
    }
    return L.IconPlacement.findSpot(x, y, obstacles);
  }
  function resolveIconsUnder(ax, ay, ar) {
    if (!board.state.icons.length) return 0;
    var positions = iconPositions();
    var kept = L.IconPlacement.resolveOverlapping(ax, ay, ar, positions, fixedObstacles());
    var removed = board.state.icons.length - kept.length;
    applyIconPositions(positions, kept);
    return removed;
  }
  function loadBoardState(state, undoable) {
    dismissActionMenu();
    if (undoable) pushUndo();
    board.state = state;
    L.PlayerBounds.sanitize(board.state.players);
    sanitizeIcons();
    redrawBoard();
    notifyBoardChanged();
  }
  function boardUndo() {
    dismissActionMenu();
    if (!board.undoStack.length) return;
    board.redoStack.push(JSON.stringify(board.state.toJSON()));
    board.state = L.BoardState.fromJSON(board.undoStack.pop());
    redrawBoard();
    notifyBoardChanged();
  }
  function boardRedo() {
    dismissActionMenu();
    if (!board.redoStack.length) return;
    board.undoStack.push(JSON.stringify(board.state.toJSON()));
    board.state = L.BoardState.fromJSON(board.redoStack.pop());
    redrawBoard();
    notifyBoardChanged();
  }

  /* --- Menú de acciones --- */
  function buildActionMenu() {
    var menu = $('action-menu');
    menu.textContent = '';
    window.VoleyIcons.ACTION_NAMES.forEach(function (name, type) {
      var b = document.createElement('button');
      b.type = 'button';
      b.setAttribute('role', 'menuitem');
      b.appendChild(window.VoleyIcons.iconCanvas(type, 32));
      var span = document.createElement('span');
      span.textContent = name;
      b.appendChild(span);
      b.addEventListener('click', function () {
        var player = board.menuPlayer;
        dismissActionMenu();
        if (player >= 0) placeActionForPlayer(type, player);
      });
      menu.appendChild(b);
    });
  }
  function positionActionMenu() {
    var i = board.menuPlayer;
    if (i < 0) return;
    var menu = $('action-menu');
    menu.hidden = false;
    var p = board.state.players[i];
    var pos = L.BoardGesture.menuPosition(
      sx(p[0], p[1], boardW, boardH), sy(p[0], p[1], boardW, boardH),
      boardScale(boardW, boardH) * L.PLAYER_R,
      menu.offsetWidth || 184, menu.offsetHeight || 248,
      boardW, boardH, 8, 8);
    menu.style.left = pos[0] + 'px';
    menu.style.top = pos[1] + 'px';
  }
  function showActionMenu(playerIndex) {
    board.menuPlayer = playerIndex;
    positionActionMenu();
    redrawBoard();
  }
  function dismissActionMenu() {
    if (board.menuPlayer < 0) return;
    board.menuPlayer = -1;
    $('action-menu').hidden = true;
    redrawBoard();
  }
  function placeActionForPlayer(type, playerIndex) {
    var p = board.state.players[playerIndex];
    var spot = placementFor(p[0], p[1], -1);
    if (!spot) { toast('No hay hueco libre para el icono'); return; }
    pushUndo();
    board.state.icons.push({ type: type, x: spot[0], y: spot[1] });
    redrawBoard();
    notifyBoardChanged();
  }

  /* --- Entrada táctil / ratón --- */
  function visualDist(u, v, x, y) {
    var p = Layout.toVisual(x, y);
    return dist(u, v, p[0], p[1]);
  }
  function dragPos() {
    if (board.dragKind === 0) return board.state.players[board.dragIndex];
    if (board.dragKind === 1) return board.state.ball;
    var ic = board.state.icons[board.dragIndex];
    return [ic.x, ic.y];
  }
  function setDragPos(x, y) {
    if (board.dragKind === 0) {
      board.state.players[board.dragIndex][0] = x;
      board.state.players[board.dragIndex][1] = y;
    } else if (board.dragKind === 1) {
      board.state.ball[0] = x; board.state.ball[1] = y;
    } else if (board.dragKind === 2) {
      board.state.icons[board.dragIndex].x = x;
      board.state.icons[board.dragIndex].y = y;
    }
  }
  function onLongPressTimer() {
    if (board.mode !== MODE_MOVE || board.dragKind !== 0) return;
    if (!board.gesture.timer(performance.now())) return;
    dismissActionMenu();
    pushUndo();
    board.snapshotPending = true;
    board.highlightPlayer = board.dragIndex;
    if (vibration && navigator.vibrate) navigator.vibrate(30);
    redrawBoard();
  }
  function boardPointerDown(e) {
    if (board.pointerId !== null) return;
    board.pointerId = e.pointerId;
    canvas.setPointerCapture(e.pointerId);
    var rect = canvas.getBoundingClientRect();
    var px = e.clientX - rect.left, py = e.clientY - rect.top;
    var uv = visualAt(px, py);
    var xy = Layout.toInternal(uv[0], uv[1]);
    board.dragMoved = false;
    board.snapshotPending = false;
    board.swallow = false;
    if (board.mode === MODE_MOVE) {
      var best = 0.88;
      board.dragKind = -1;
      board.state.icons.forEach(function (ic, i) {
        var d = visualDist(uv[0], uv[1], ic.x, ic.y);
        if (d < best) { best = d; board.dragKind = 2; board.dragIndex = i; }
      });
      var db = visualDist(uv[0], uv[1], board.state.ball[0], board.state.ball[1]);
      if (db < best) { best = db; board.dragKind = 1; board.dragIndex = -1; }
      board.state.players.forEach(function (p, i) {
        var d = visualDist(uv[0], uv[1], p[0], p[1]);
        if (d < best) { best = d; board.dragKind = 0; board.dragIndex = i; }
      });
      if (board.dragKind === 0) {
        var pos = dragPos();
        var posUv = Layout.toVisual(pos[0], pos[1]);
        board.dragOffU = posUv[0] - uv[0];
        board.dragOffV = posUv[1] - uv[1];
        board.dragStartX = pos[0]; board.dragStartY = pos[1];
        board.downPx = px; board.downPy = py;
        board.gesture.down(performance.now());
        clearTimeout(board.longPressTimer);
        board.longPressTimer = setTimeout(onLongPressTimer, L.BoardGesture.LONG_PRESS_MS);
        return;
      }
      if (board.menuPlayer >= 0) {
        dismissActionMenu();
        board.swallow = true;
        board.dragKind = -1;
        return;
      }
      if (board.dragKind >= 0) {
        var pos2 = dragPos();
        var posUv2 = Layout.toVisual(pos2[0], pos2[1]);
        board.dragOffU = posUv2[0] - uv[0];
        board.dragOffV = posUv2[1] - uv[1];
        board.dragStartX = pos2[0]; board.dragStartY = pos2[1];
        pushUndo();
        board.snapshotPending = true;
      }
    } else if (board.mode === MODE_ARROW || board.mode === MODE_FREE) {
      board.tempDrawing = {
        arrow: board.mode === MODE_ARROW,
        color: board.drawColor,
        width: board.drawWidth,
        pts: [[xy[0], xy[1]]]
      };
      if (board.mode === MODE_ARROW) board.tempDrawing.pts.push([xy[0], xy[1]]);
    } else if (board.mode === MODE_ERASE) {
      eraseAt(uv[0], uv[1]);
    }
  }
  function boardPointerMove(e) {
    if (e.pointerId !== board.pointerId) return;
    var rect = canvas.getBoundingClientRect();
    var px = e.clientX - rect.left, py = e.clientY - rect.top;
    var uv = visualAt(px, py);
    var xy = Layout.toInternal(uv[0], uv[1]);
    if (board.swallow) return;
    if (board.mode === MODE_MOVE && board.dragKind === 0 && board.gesture.isPending()) {
      if (board.gesture.move(dist(px, py, board.downPx, board.downPy))) {
        clearTimeout(board.longPressTimer);
      }
      return;
    }
    if (board.mode === MODE_MOVE && board.dragKind >= 0 &&
        (board.dragKind !== 0 || board.gesture.isDragging())) {
      var desiredU = uv[0] + board.dragOffU;
      var desiredV = uv[1] + board.dragOffV;
      var desired = Layout.toInternal(desiredU, desiredV);
      var nx = clamp(desired[0], -0.3, 21.4);
      var ny = clamp(desired[1], -0.5, 9.5);
      if (board.dragKind === 0) {
        var prev = board.state.players[board.dragIndex];
        if (board.dragIndex < 6 && L.PlayerBounds.isBench(prev[0], prev[1]) &&
            nx > 9 - L.PLAYER_R && nx < L.PlayerBounds.BENCH_CENTER_MIN_X) {
          prev[0] = L.PlayerBounds.BENCH_CENTER_MIN_X;
          prev[1] = clamp(desiredV, 0, 18) / 2;
        } else {
          var pos = L.PlayerBounds.clampDrag(board.dragIndex < 6, nx, ny, prev[0], prev[1]);
          prev[0] = pos[0]; prev[1] = pos[1];
        }
      } else if (board.dragKind === 1) {
        board.state.ball[0] = nx; board.state.ball[1] = ny;
      } else {
        board.state.icons[board.dragIndex].x = nx;
        board.state.icons[board.dragIndex].y = ny;
      }
      var cur = dragPos();
      if (dist(cur[0], cur[1], board.dragStartX, board.dragStartY) > 0.02) {
        board.dragMoved = true;
      }
      redrawBoard();
      return;
    }
    if (board.tempDrawing) {
      if (board.tempDrawing.arrow) {
        board.tempDrawing.pts[1] = [xy[0], xy[1]];
      } else {
        var last = board.tempDrawing.pts[board.tempDrawing.pts.length - 1];
        if (dist(xy[0], xy[1], last[0], last[1]) > 0.08) {
          board.tempDrawing.pts.push([xy[0], xy[1]]);
        }
      }
      redrawBoard();
    }
  }
  function finishDrag(cancelled) {
    if (cancelled) {
      setDragPos(board.dragStartX, board.dragStartY);
      if (board.snapshotPending && board.undoStack.length) board.undoStack.pop();
      redrawBoard();
    } else if (!board.dragMoved && board.snapshotPending && board.undoStack.length) {
      board.undoStack.pop();
    } else if (board.dragMoved) {
      if (board.dragKind === 2) {
        var ic = board.state.icons[board.dragIndex];
        var spot = placementFor(ic.x, ic.y, board.dragIndex);
        if (spot) { ic.x = spot[0]; ic.y = spot[1]; }
        else {
          ic.x = board.dragStartX; ic.y = board.dragStartY;
          toast('No hay hueco libre: el icono vuelve a su sitio');
        }
      } else {
        var pos = dragPos();
        var removed = resolveIconsUnder(pos[0], pos[1],
          board.dragKind === 0 ? L.PLAYER_R : L.BALL_R);
        if (removed > 0) {
          toast(removed === 1 ? 'Icono eliminado: no había hueco libre'
            : removed + ' iconos eliminados: no había hueco libre');
        }
      }
      redrawBoard();
      notifyBoardChanged();
    }
    refreshUndoRedo();
  }
  function boardPointerUp(e, cancelled) {
    if (e.pointerId !== board.pointerId) return;
    board.pointerId = null;
    clearTimeout(board.longPressTimer);
    if (board.swallow) {
      board.swallow = false;
      board.dragKind = -1;
      return;
    }
    if (board.mode === MODE_MOVE && board.dragKind === 0) {
      var wasDragging = board.gesture.isDragging();
      var result = cancelled ? 'none' : board.gesture.up(performance.now());
      if (cancelled) board.gesture.cancel();
      board.highlightPlayer = -1;
      if (result === 'tap') {
        var index = board.dragIndex;
        board.dragKind = -1;
        if (board.menuPlayer === index) dismissActionMenu();
        else showActionMenu(index);
        return;
      }
      if (wasDragging) finishDrag(cancelled);
      board.dragKind = -1;
      board.snapshotPending = false;
      redrawBoard();
      return;
    }
    if (board.mode === MODE_MOVE && board.dragKind >= 0) {
      finishDrag(cancelled);
      board.dragKind = -1;
      board.snapshotPending = false;
      return;
    }
    if (board.tempDrawing) {
      var len = 0;
      for (var i = 1; i < board.tempDrawing.pts.length; i++) {
        var a = board.tempDrawing.pts[i - 1], b = board.tempDrawing.pts[i];
        len += dist(a[0], a[1], b[0], b[1]);
      }
      if (!cancelled && len > 0.3 && board.tempDrawing.pts.length >= 2) {
        pushUndo();
        board.state.drawings.push(board.tempDrawing);
        notifyBoardChanged();
      }
      board.tempDrawing = null;
      redrawBoard();
    }
  }
  function distToSegment(px, py, a, b) {
    var dx = b[0] - a[0], dy = b[1] - a[1];
    var len2 = dx * dx + dy * dy;
    var t = len2 === 0 ? 0 : clamp(((px - a[0]) * dx + (py - a[1]) * dy) / len2, 0, 1);
    return dist(px, py, a[0] + t * dx, a[1] + t * dy);
  }
  function eraseAt(u, v) {
    var best = 0.65, iconIdx = -1;
    board.state.icons.forEach(function (ic, i) {
      var d = visualDist(u, v, ic.x, ic.y);
      if (d < best) { best = d; iconIdx = i; }
    });
    var drawIdx = -1, bestDraw = 0.4;
    board.state.drawings.forEach(function (d, i) {
      for (var j = 1; j < d.pts.length; j++) {
        var a = Layout.toVisual(d.pts[j - 1][0], d.pts[j - 1][1]);
        var b = Layout.toVisual(d.pts[j][0], d.pts[j][1]);
        var dd = distToSegment(u, v, a, b);
        if (dd < bestDraw) { bestDraw = dd; drawIdx = i; }
      }
    });
    if (iconIdx >= 0 && (drawIdx < 0 || best <= bestDraw)) {
      pushUndo();
      board.state.icons.splice(iconIdx, 1);
    } else if (drawIdx >= 0) {
      pushUndo();
      board.state.drawings.splice(drawIdx, 1);
    } else return;
    redrawBoard();
    notifyBoardChanged();
  }

  /* --- Barra de herramientas --- */
  function toolButton(text, onClick) {
    var b = document.createElement('button');
    b.type = 'button';
    b.className = 'tool-btn';
    b.textContent = text;
    b.addEventListener('click', onClick);
    return b;
  }
  function separator() {
    var s = document.createElement('span');
    s.className = 'tool-sep';
    s.textContent = '│';
    return s;
  }
  function buildBoardTools() {
    var modeRow = $('mode-row');
    var home = document.createElement('a');
    home.className = 'tool-btn';
    home.href = '#/';
    home.textContent = '⌂';
    home.setAttribute('aria-label', 'Volver al inicio');
    modeRow.appendChild(home);
    [['✋ Mover', MODE_MOVE], ['➔ Flecha', MODE_ARROW],
     ['✎ Trazo', MODE_FREE], ['🧽 Borrar', MODE_ERASE]].forEach(function (m) {
      var b = toolButton(m[0], function () {
        board.mode = m[1];
        if (m[1] !== MODE_MOVE) dismissActionMenu();
        refreshModeButtons();
      });
      b.dataset.mode = m[1];
      modeRow.appendChild(b);
    });
    $('board-help').addEventListener('click', helpDialog);

    var drawRow = $('draw-row');
    DRAW_COLORS.forEach(function (color, i) {
      var b = document.createElement('button');
      b.type = 'button';
      b.className = 'color-btn';
      b.style.background = color;
      b.style.color = onColor(color);
      b.title = DRAW_COLOR_NAMES[i];
      b.setAttribute('aria-label', DRAW_COLOR_NAMES[i]);
      b.dataset.color = color;
      b.addEventListener('click', function () {
        board.drawColor = color;
        refreshColorButtons();
      });
      drawRow.appendChild(b);
    });
    drawRow.appendChild(separator());
    WIDTH_NAMES.forEach(function (name, i) {
      var b = toolButton(name, function () {
        board.drawWidth = WIDTHS[i];
        refreshWidthButtons();
      });
      b.dataset.width = i;
      drawRow.appendChild(b);
    });
    drawRow.appendChild(separator());
    var undo = toolButton('↩ Deshacer', boardUndo);
    undo.id = 'board-undo';
    var redo = toolButton('↪ Rehacer', boardRedo);
    redo.id = 'board-redo';
    drawRow.appendChild(undo);
    drawRow.appendChild(redo);

    var actions = $('board-actions-row');
    actions.appendChild(toolButton('Limpiar dibujos', function () {
      dismissActionMenu();
      if (!board.state.drawings.length && !board.state.icons.length) return;
      pushUndo();
      board.state.drawings = [];
      board.state.icons = [];
      redrawBoard();
      notifyBoardChanged();
    }));
    actions.appendChild(toolButton('Posiciones iniciales', function () {
      dismissActionMenu();
      pushUndo();
      board.state.resetPositions();
      sanitizeIcons();
      redrawBoard();
      notifyBoardChanged();
    }));
    actions.appendChild(separator());
    actions.appendChild(toolButton('💾 Guardar jugada', savePlayDialog));
    actions.appendChild(toolButton('📂 Jugadas', openPlayDialog));
    actions.appendChild(toolButton('🖼 Exportar PNG', exportDialog));
    refreshModeButtons();
    refreshColorButtons();
    refreshWidthButtons();
    refreshUndoRedo();
  }
  function refreshModeButtons() {
    document.querySelectorAll('#mode-row [data-mode]').forEach(function (b) {
      b.classList.toggle('selected', +b.dataset.mode === board.mode);
    });
  }
  function refreshColorButtons() {
    document.querySelectorAll('#draw-row .color-btn').forEach(function (b) {
      var sel = b.dataset.color === board.drawColor;
      b.classList.toggle('selected', sel);
      b.textContent = sel ? '✓' : '';
    });
  }
  function refreshWidthButtons() {
    document.querySelectorAll('#draw-row [data-width]').forEach(function (b) {
      b.classList.toggle('selected', WIDTHS[+b.dataset.width] === board.drawWidth);
    });
  }

  function helpDialog() {
    var text =
      'El campo va de abajo hacia arriba: un equipo en la mitad de abajo ' +
      'y el otro en la de arriba, con la red en el centro. La franja ' +
      'de la derecha es el banquillo. Los botones están abajo; si una ' +
      'fila no cabe, se desliza de lado.\n\n' +
      '✋ MOVER\n' +
      'Toca o haz clic en un jugador para abrir su menú de acciones (ver ICONOS ' +
      'DE ACCIÓN). Para mover un jugador, déjalo pulsado un ' +
      'momento hasta que vibre (si tu dispositivo vibra) y se resalte, y arrástralo sin ' +
      'soltar. El balón y los iconos ya colocados se arrastran ' +
      'directamente, sin pulsación larga. Cada equipo se queda en ' +
      'su mitad: la ficha se pega a la red y desliza, sin invadir ' +
      'la mitad contraria. Para aparcar un jugador, arrástralo a ' +
      'la franja del banquillo de la derecha (vale para ambos ' +
      'equipos); para devolverlo, arrástralo de vuelta a su ' +
      'mitad. Si sueltas un jugador o el balón encima de un ' +
      'icono, el icono se aparta a un hueco libre o se elimina si ' +
      'no hay hueco.\n\n' +
      '➔ FLECHA\n' +
      'Toca donde empieza y arrastra hasta donde acaba: se dibuja una ' +
      'flecha recta, siempre por encima de jugadores e iconos.\n\n' +
      '✎ TRAZO\n' +
      'Dibuja a mano alzada arrastrando el dedo o el ratón. También va siempre ' +
      'por encima de todo.\n\n' +
      'COLOR Y GROSOR\n' +
      'Los cuadrados de color y los botones Fino / Medio / Grueso ' +
      'eligen cómo salen las flechas y los trazos nuevos.\n\n' +
      'ICONOS DE ACCIÓN\n' +
      'En modo ✋ Mover, toca un ' +
      'jugador y elige la acción en el menú que aparece junto a ' +
      'él. El icono se coloca a su lado, en un hueco libre y sin ' +
      'superponerse a nadie; un jugador puede tener varias ' +
      'acciones. Tocar otro jugador mueve el menú a ese jugador; ' +
      'tocar fuera o tocar el mismo jugador lo ' +
      'cierra.\n' +
      '• S Saque: desde dónde y hacia dónde se saca.\n' +
      '• R Recepción: quién recibe y dónde.\n' +
      '• C Colocación: el toque del colocador.\n' +
      '• G Golpeo: el remate o ataque.\n' +
      '• B Bloqueo: manos de bloqueo en la red.\n' +
      'Con ✋ Mover puedes arrastrarlos a otro sitio; si al soltarlo ' +
      'no hay hueco libre, vuelve a donde estaba.\n\n' +
      '🧽 BORRAR\n' +
      'Toca una flecha, un trazo o un icono para eliminarlo. Los ' +
      'jugadores no se borran: se aparcan en el banquillo.\n\n' +
      '↩ DESHACER / ↪ REHACER\n' +
      'Revierte o repite la última acción (mover, dibujar, colocar, ' +
      'borrar, limpiar, cargar una jugada…).\n\n' +
      'LIMPIAR DIBUJOS\n' +
      'Quita todas las flechas, trazos e iconos. Los jugadores y el ' +
      'balón se quedan donde están.\n\n' +
      'POSICIONES INICIALES\n' +
      'Devuelve los 12 jugadores y el balón a su sitio de partida.\n\n' +
      '💾 GUARDAR JUGADA\n' +
      'Guarda la pizarra tal cual con un nombre en este navegador. Si repites un ' +
      'nombre, se sobrescribe.\n\n' +
      '📂 JUGADAS\n' +
      'Lista las jugadas guardadas para cargarlas o borrarlas.\n\n' +
      '🖼 EXPORTAR PNG\n' +
      'Descarga la jugada como imagen vertical o compártela, si tu ' +
      'navegador lo permite.';
    showDialog('Ayuda', text, [{ label: 'Cerrar', value: null, primary: true }]);
  }

  /* --- Jugadas guardadas y exportación --- */
  function savePlayDialog() {
    var input = document.createElement('input');
    input.type = 'text';
    input.placeholder = 'Nombre de la jugada';
    input.maxLength = 60;
    showDialog('Guardar jugada', input,
      [{ label: 'Cancelar', value: null },
       { label: 'Guardar', value: 'save', primary: true }])
      .then(function (v) {
        if (v !== 'save') return;
        var name = input.value.trim();
        if (!name) { toast('Ponle un nombre'); return; }
        var plays = lsGet('vp.board.plays', {});
        var exists = Object.prototype.hasOwnProperty.call(plays, name);
        plays[name] = board.state.toJSON();
        lsSet('vp.board.plays', plays);
        toast(exists ? 'Jugada actualizada: ' + name : 'Jugada guardada: ' + name);
      });
  }
  function openPlayDialog() {
    var plays = lsGet('vp.board.plays', {});
    var names = Object.keys(plays).sort();
    if (!names.length) { toast('Aún no hay jugadas guardadas'); return; }
    var buttons = names.map(function (name) { return { label: name, value: name }; });
    buttons.push({ label: 'Cerrar', value: null });
    showDialog('Jugadas guardadas', 'Elige una jugada:', buttons).then(function (name) {
      if (!name) return;
      showDialog(name, '',
        [{ label: 'Cancelar', value: null },
         { label: 'Borrar', value: 'delete', danger: true },
         { label: 'Cargar', value: 'load', primary: true }])
        .then(function (v) {
          var current = lsGet('vp.board.plays', {});
          if (v === 'load') {
            loadBoardState(L.BoardState.fromJSON(current[name]), true);
            toast('Jugada cargada: ' + name);
          } else if (v === 'delete') {
            delete current[name];
            lsSet('vp.board.plays', current);
            toast('Jugada borrada: ' + name);
          }
        });
    });
  }
  function renderExportCanvas() {
    var heightPx = 1920;
    var widthPx = Math.round(heightPx *
      (Layout.WORLD_U1 - Layout.WORLD_U0) / (Layout.WORLD_V1 - Layout.WORLD_V0));
    var c = document.createElement('canvas');
    c.width = widthPx;
    c.height = heightPx;
    drawScene(c.getContext('2d'), widthPx, heightPx, true);
    return c;
  }
  function exportDialog() {
    var canShare = !!(navigator.canShare && navigator.share);
    var buttons = [{ label: 'Cancelar', value: null },
      { label: 'Descargar PNG', value: 'download', primary: !canShare }];
    if (canShare) buttons.push({ label: 'Compartir', value: 'share', primary: true });
    showDialog('Exportar jugada como PNG', '', buttons).then(function (v) {
      if (!v) return;
      renderExportCanvas().toBlob(function (blob) {
        if (!blob) { toast('No se pudo generar la imagen'); return; }
        var name = 'jugada-' + Date.now() + '.png';
        if (v === 'share') {
          var file = new File([blob], name, { type: 'image/png' });
          if (navigator.canShare({ files: [file] })) {
            navigator.share({ files: [file], title: 'Jugada de Voley Pizarra' })
              .catch(function () { /* cancelado */ });
            return;
          }
          toast('Compartir no está disponible; se descarga');
        }
        var url = URL.createObjectURL(blob);
        var a = document.createElement('a');
        a.href = url;
        a.download = name;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(function () { URL.revokeObjectURL(url); }, 4000);
        toast('PNG descargado');
      }, 'image/png');
    });
  }

  function initBoard() {
    canvas = $('board-canvas');
    ctx = canvas.getContext('2d');
    board.gesture = new L.BoardGesture(12);
    var saved = lsGet('vp.board.current', null);
    board.state = saved ? L.BoardState.fromJSON(saved) : new L.BoardState();
    L.PlayerBounds.sanitize(board.state.players);
    sanitizeIcons();
    buildActionMenu();
    buildBoardTools();
    canvas.addEventListener('pointerdown', boardPointerDown);
    canvas.addEventListener('pointermove', boardPointerMove);
    canvas.addEventListener('pointerup', function (e) { boardPointerUp(e, false); });
    canvas.addEventListener('pointercancel', function (e) { boardPointerUp(e, true); });
    canvas.addEventListener('contextmenu', function (e) { e.preventDefault(); });
    if (window.ResizeObserver) {
      new ResizeObserver(resizeBoard).observe($('board-wrap'));
    }
    window.addEventListener('resize', resizeBoard);
  }
  function enterBoard() {
    var saved = lsGet('vp.match', null);
    board.teamColors = [
      (saved && saved.colorA) || '#1565c0',
      (saved && saved.colorB) || '#c62828'
    ];
    requestAnimationFrame(resizeBoard);
  }

  /* ================= Técnica ================= */
  function initTechnique() {
    var list = $('technique-list');
    window.VoleyTechnique.forEach(function (a, i) {
      var card = document.createElement('button');
      card.type = 'button';
      card.className = 'technique-card';
      card.style.setProperty('--c', a.color);
      var img = document.createElement('img');
      img.src = a.hero;
      img.alt = a.title;
      img.loading = 'lazy';
      card.appendChild(img);
      var texts = document.createElement('span');
      texts.className = 't-texts';
      var name = document.createElement('span');
      name.className = 't-name';
      name.textContent = a.title;
      var desc = document.createElement('span');
      desc.className = 't-desc';
      desc.textContent = a.subtitle + ' · ' + a.steps.length + ' pasos';
      texts.appendChild(name);
      texts.appendChild(document.createElement('br'));
      texts.appendChild(desc);
      card.appendChild(texts);
      var chev = document.createElement('span');
      chev.className = 'chev';
      chev.textContent = '›';
      card.appendChild(chev);
      card.addEventListener('click', function () {
        location.hash = '#/tecnica/' + i;
      });
      list.appendChild(card);
    });
  }
  function showTechniqueList() {
    $('technique-list-wrap').hidden = false;
    $('technique-detail').hidden = true;
    $('technique-list-wrap').scrollTop = 0;
  }
  function showTechniqueDetail(index) {
    var a = window.VoleyTechnique[index];
    if (!a) { showTechniqueList(); return; }
    var detail = $('technique-detail');
    detail.textContent = '';
    detail.style.setProperty('--c', a.color);

    var header = document.createElement('div');
    header.className = 'detail-header';
    var hero = document.createElement('img');
    hero.src = a.hero;
    hero.alt = a.title;
    header.appendChild(hero);
    var title = document.createElement('h3');
    title.textContent = a.title;
    header.appendChild(title);
    var sub = document.createElement('p');
    sub.textContent = a.subtitle;
    header.appendChild(sub);
    detail.appendChild(header);

    a.steps.forEach(function (step, i) {
      var card = document.createElement('div');
      card.className = 'step-card';
      var img = document.createElement('img');
      img.src = step.image;
      img.alt = step.title;
      img.loading = 'lazy';
      card.appendChild(img);
      var h = document.createElement('h4');
      h.textContent = (i + 1) + '. ' + step.title;
      card.appendChild(h);
      var p = document.createElement('p');
      p.textContent = step.text;
      card.appendChild(p);
      detail.appendChild(card);
    });

    var tip = document.createElement('div');
    tip.className = 'tip-card';
    var tipTitle = document.createElement('h4');
    tipTitle.textContent = '💡 ' + a.tipTitle;
    tip.appendChild(tipTitle);
    var tipText = document.createElement('p');
    tipText.textContent = a.tip;
    tip.appendChild(tipText);
    detail.appendChild(tip);

    $('technique-list-wrap').hidden = true;
    detail.hidden = false;
    detail.scrollTop = 0;
  }

  /* ================= Navegación ================= */
  var currentView = 'home';
  function route() {
    var hash = location.hash || '#/';
    var view = 'home';
    if (hash.indexOf('#/marcador') === 0) view = 'score';
    else if (hash.indexOf('#/pizarra') === 0) view = 'board';
    else if (hash.indexOf('#/tecnica') === 0) view = 'technique';
    if (currentView === 'score' && view !== 'score') releaseWakeLock();
    if (currentView === 'board' && view !== 'board') dismissActionMenu();
    currentView = view;
    ['home', 'score', 'board', 'technique'].forEach(function (v) {
      $('view-' + v).hidden = v !== view;
    });
    if (view === 'score') enterScore();
    else if (view === 'board') enterBoard();
    else if (view === 'technique') {
      var m = hash.match(/^#\/tecnica\/(\d+)$/);
      if (m) showTechniqueDetail(+m[1]);
      else showTechniqueList();
    }
  }

  initScore();
  initBoard();
  initTechnique();
  window.addEventListener('hashchange', route);
  route();

  if ('serviceWorker' in navigator) {
    window.addEventListener('load', function () {
      navigator.serviceWorker.register('sw.js').catch(function () { /* sin offline */ });
    });
  }
})();

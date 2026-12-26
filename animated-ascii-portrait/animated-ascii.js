/*
 * Animated ASCII Portrait — crystal-clear true-color video-matched engine
 * Combines:
 *  - Photorealistic true photo RGB colors (no washed-out orange shift or crushed eyebrows)
 *  - Crisp luminance-ordered ASCII ramp " .:-~=+*!?7%#8@0" with mild unsharp detail boost
 *  - Full uncropped portrait fit by default (press F for Face Close-up, B for Raw Full BG)
 *  - Exact video animations: 1.65x close-on-eyes pull-back & scramble reveal, breathing,
 *    wind-blown hair wisps (- / | \ ~), blinking & gaze-tracking, rolling cursor water ripples,
 *    expanding click ripples, shimmer, drifting ASCII fog with diagonal beam, dust, bloom & grain.
 */
(() => {
  "use strict";

  const RAMP = " .:-~=+*!?7%#8@0";
  const BG_RAMP = " .,:;~-";
  const SCRAMBLE = "!<>-_\\/[]{}=+*^?#%@$&01";
  const FONT = "'Courier New', Consolas, ui-monospace, Menlo, monospace";
  const CHAR_ASPECT = 0.62;
  const CELL_PX_TARGET = 5.4;
  const REVEAL_SECONDS = 3.0;
  const reduceMotion = matchMedia("(prefers-reduced-motion: reduce)").matches;

  const canvas = document.getElementById("portrait");
  const ctx = canvas.getContext("2d");

  let settings = window.PORTRAIT_SETTINGS || {};
  let theme = localStorage.getItem("ascii-theme") || "dark"; // "dark" | "paper"
  let useCutout = true;     // true = clean black background cutout, false = full raw photo (press B)
  let closeupMode = false;  // false = FULL uncropped picture, true = Face close-up (press F)
  let image = null;
  let cutoutImage = null;
  let rawImage = null;
  let cells = [];
  let grid = [];
  let eyes = [];
  let cols = 0, rows = 0, cellW = 0, cellH = 0, offsetX = 0, offsetY = 0;
  let stage = { x: 0, y: 0, w: 0, h: 0 };
  let bg = { cols: 0, rows: 0, w: 0, h: 0, skip: null };
  let mouseRadius = 180;
  let grain = null;
  let grainReady = false;
  let startTime = performance.now();
  let debug = false;

  const mouse = { x: 0, y: 0, sx: 0, sy: 0, active: false, presence: 0 };
  const gaze = { x: 0, y: 0 };
  const ripples = [];
  const dust = Array.from({ length: 80 }, () => ({
    x: Math.random(), y: Math.random(), s: 0.25 + Math.random() * 0.75, p: Math.random() * 6.28,
  }));

  const clamp = (v, lo, hi) => (v < lo ? lo : v > hi ? hi : v);
  const smooth = (a, b, x) => { const t = clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
  const easeOut = (x) => 1 - Math.pow(1 - clamp(x, 0, 1), 3);
  const hash = (a, b, c = 0) => {
    const s = Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453;
    return s - Math.floor(s);
  };

  const pointInPoly = (x, y, poly) => {
    let inside = false;
    for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
      const [xi, yi] = poly[i], [xj, yj] = poly[j];
      if ((yi > y) !== (yj > y) && x < ((xj - xi) * (y - yi)) / (yj - yi) + xi) inside = !inside;
    }
    return inside;
  };

  function ensureGrain() {
    if (grainReady) return;
    const gc = document.createElement("canvas");
    gc.width = gc.height = 160;
    const g = gc.getContext("2d");
    const img = g.createImageData(160, 160);
    for (let i = 0; i < img.data.length; i += 4) {
      const v = (Math.random() * 255) | 0;
      img.data[i] = img.data[i + 1] = img.data[i + 2] = v;
      img.data[i + 3] = 255;
    }
    g.putImageData(img, 0, 0);
    grain = ctx.createPattern(gc, "repeat");
    grainReady = true;
  }

  function build() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const W = window.innerWidth, H = window.innerHeight;
    canvas.width = Math.round(W * dpr);
    canvas.height = Math.round(H * dpr);
    canvas.style.width = W + "px";
    canvas.style.height = H + "px";
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    stage = { x: 0, y: 0, w: W, h: H };
    if (!image) return;

    // Fit 100% of the FULL uncropped image crisply inside the viewport
    const imgAspect = image.width / image.height;
    const portraitH = Math.min(stage.h * 0.96, (stage.w * 0.95) / imgAspect);
    rows = clamp(Math.round(portraitH / CELL_PX_TARGET), 116, 164);
    cols = Math.round((rows * imgAspect) / CHAR_ASPECT);
    cellH = portraitH / rows;
    cellW = cellH * CHAR_ASPECT;
    offsetX = stage.x + (stage.w - cols * cellW) / 2;
    offsetY = stage.y + (stage.h - rows * cellH) / 2;
    mouseRadius = Math.max(100, stage.h * 0.16);

    // High-quality downsampling to 1 pixel per character cell
    const off = document.createElement("canvas");
    off.width = cols;
    off.height = rows;
    const octx = off.getContext("2d", { willReadFrequently: true });
    octx.imageSmoothingEnabled = true;
    octx.imageSmoothingQuality = "high";
    octx.drawImage(image, 0, 0, cols, rows);
    const px = octx.getImageData(0, 0, cols, rows).data;

    // Precompute true luminance for crisp 3x3 unsharp detail enhancement
    const lumBuf = new Float32Array(cols * rows);
    for (let i = 0; i < cols * rows; i++) {
      const j = i * 4;
      lumBuf[i] = (0.299 * px[j] + 0.587 * px[j + 1] + 0.114 * px[j + 2]) / 255;
    }
    const lumAt = (c, r) => lumBuf[clamp(r, 0, rows - 1) * cols + clamp(c, 0, cols - 1)];

    // Background detection (only when clean cutout mode is active)
    const bgMask = new Uint8Array(cols * rows);
    if (useCutout) {
      for (let r = 0; r < rows; r++) {
        for (let c = 0; c < cols; c++) {
          const j = (r * cols + c) * 4;
          if (px[j + 3] < 24) bgMask[r * cols + c] = 1;
        }
      }
    }

    const hand = settings.hand && settings.hand.length > 2 ? settings.hand : null;
    const fingers = (settings.fingers || []).map((line) => line.map(([x, y]) => [x * cols, y * rows]));
    const distToLine = (c, r, pts) => {
      let best = 1e9, bestU = 0, total = 0, run = 0;
      for (let i = 1; i < pts.length; i++) total += Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]);
      for (let i = 1; i < pts.length; i++) {
        const [ax, ay] = pts[i - 1], [bx, by] = pts[i];
        const dx = bx - ax, dy = by - ay, len2 = dx * dx + dy * dy, len = Math.sqrt(len2);
        const k = clamp(((c - ax) * dx + (r - ay) * dy) / len2, 0, 1);
        const d = Math.hypot((ax + dx * k - c) * CHAR_ASPECT, ay + dy * k - r);
        if (d < best) { best = d; bestU = (run + k * len) / total; }
        run += len;
      }
      return [best, bestU];
    };

    const face = settings.face || { x: 0.41, y: 0.29, w: 0.27, h: 0.22 };
    const fcx = face.x * cols, fcy = face.y * rows;
    cells = [];
    grid = Array.from({ length: rows }, () => new Array(cols).fill(null));

    for (let r = 0; r < rows; r++) {
      for (let c = 0; c < cols; c++) {
        const idx = r * cols + c;
        if (bgMask[idx]) continue;
        const i = idx * 4;
        const R = px[i], G = px[i + 1], B = px[i + 2];
        const aNorm = useCutout ? px[i + 3] / 255 : 1;

        // Mild crisp 3x3 unsharp mask: sharpens glasses rims, bindi, eyes, smile & kurti prints
        const base = lumBuf[idx];
        const avg = (
          lumAt(c - 1, r) + lumAt(c + 1, r) +
          lumAt(c, r - 1) + lumAt(c, r + 1) +
          0.5 * (lumAt(c - 1, r - 1) + lumAt(c + 1, r - 1) + lumAt(c - 1, r + 1) + lumAt(c + 1, r + 1))
        ) / 6;
        const lum = clamp(base + (base - avg) * 0.95, 0, 1);

        const cell = { c, r, R, G, B, lum, fade: clamp(aNorm, 0, 1) };
        const fd = Math.hypot((c - fcx) / (face.w * cols), (r - fcy) / (face.h * rows));
        const onBody = (settings.body || []).some((poly) => pointInPoly(c / cols, r / rows, poly));
        cell.hair = fd > 1.0 && base < 0.36 && !onBody && r < rows * 0.46
          ? clamp((fd - 1.0) * 1.35, 0, 1) * smooth(fcy - face.h * rows, rows * 0.48, r)
          : 0;
        cell.body = r / rows;
        cell.delay = 0.25 + clamp(fd / 3.4, 0, 1) * (REVEAL_SECONDS - 1.0) + hash(c, r) * 0.45;
        cell.seed = hash(r, c, 7);

        if (hand && pointInPoly(c / cols, r / rows, hand) && fingers.length) {
          let d1 = 1e9, d2 = 1e9, best = -1, along = 0;
          fingers.forEach((line, fi) => {
            const [d, u] = distToLine(c, r, line);
            if (d < d1) { d2 = d1; d1 = d; best = fi; along = u; } else if (d < d2) d2 = d;
          });
          if (d1 < 2.2) { cell.finger = best; cell.along = along; cell.crease = d2 - d1 < 0.6; cell.core = d1 < 0.7; }
        }
        if (cell.hair) {
          const strand = Math.floor((c + Math.sin(r * 0.08) * 2.5) / 1.5);
          cell.sPhase = hash(strand, 1) * 6.283;
          cell.sSpeed = 0.6 + hash(strand, 2) * 0.8;
          cell.strand = strand;
          cell.windSide = smooth(face.x - 0.05, face.x + 0.3, c / cols);
          const loose = aNorm < 0.9;
          const active = hash(strand, 4) > 0.72 || (loose && hash(strand, 5) > 0.38);
          cell.sAmp = active ? (0.45 + hash(strand, 3) * 0.75) * (0.3 + 0.7 * cell.windSide) : 0.06;
        }
        cells.push(cell);
        grid[r][c] = cell;
      }
    }

    // Subtle drifting backdrop grid behind the portrait
    bg.h = Math.max(11, cellH * 2.1);
    bg.w = bg.h * CHAR_ASPECT;
    bg.cols = Math.ceil(stage.w / bg.w);
    bg.rows = Math.ceil(stage.h / bg.h);
    bg.skip = new Uint8Array(bg.cols * bg.rows);
    for (let r = 0; r < bg.rows; r++) {
      for (let c = 0; c < bg.cols; c++) {
        const gc = Math.floor((stage.x + (c + 0.5) * bg.w - offsetX) / cellW);
        const gr = Math.floor((stage.y + (r + 0.5) * bg.h - offsetY) / cellH);
        if (grid[gr] && grid[gr][gc]) bg.skip[r * bg.cols + c] = 1;
      }
    }

    if (useCutout) addFlyaways();
    ensureGrain();
    applyTheme();
    buildEyes();
  }

  // Delicate wind-blown flyaway hair strands (- / | \ ~) around outer hair edges
  function addFlyaways() {
    const SUB = 4, w = cols * SUB, h = rows * SUB;
    const hi = document.createElement("canvas");
    hi.width = w; hi.height = h;
    const hctx = hi.getContext("2d", { willReadFrequently: true });
    hctx.drawImage(image, 0, 0, w, h);
    const d = hctx.getImageData(0, 0, w, h).data;
    const darkMask = new Uint8Array(w * h);
    for (let i = 0; i < w * h; i++) {
      const j = i * 4;
      if (d[j + 3] < 75) continue;
      if ((0.299 * d[j] + 0.587 * d[j + 1] + 0.114 * d[j + 2]) / 255 < 0.72) darkMask[i] = 1;
    }
    const face = settings.face || { x: 0.41 };
    for (let r = 0; r < Math.floor(rows * 0.44); r++) {
      for (let c = 0; c < cols; c++) {
        if (grid[r][c]) continue;
        let touching = false;
        for (let y = r - 1; y <= r + 1 && !touching; y++) {
          for (let x = c - 1; x <= c + 1; x++) {
            if (grid[y]?.[x]) { touching = true; break; }
          }
        }
        if (touching) continue;
        let n = 0, R = 0, G = 0, B = 0;
        for (let y = r * SUB; y < (r + 1) * SUB; y++) {
          for (let x = c * SUB; x < (c + 1) * SUB; x++) {
            const i = y * w + x;
            if (darkMask[i]) { n++; R += d[i * 4]; G += d[i * 4 + 1]; B += d[i * 4 + 2]; }
          }
        }
        const cover = n / (SUB * SUB);
        if (cover < 0.08 || cover > 0.55) continue;
        let m = 0, sx = 0, sy = 0, sxx = 0, syy = 0, sxy = 0;
        for (let y = (r - 1) * SUB; y < (r + 2) * SUB; y++) {
          for (let x = (c - 1) * SUB; x < (c + 2) * SUB; x++) {
            if (x < 0 || y < 0 || x >= w || y >= h || !darkMask[y * w + x]) continue;
            const X = x * CHAR_ASPECT, Y = y;
            m++; sx += X; sy += Y; sxx += X * X; syy += Y * Y; sxy += X * Y;
          }
        }
        const mx = sx / m, my = sy / m;
        const cxx = sxx / m - mx * mx, cyy = syy / m - my * my, cxy = sxy / m - mx * my;
        const angle = 0.5 * Math.atan2(2 * cxy, cxx - cyy);
        const spread = Math.sqrt((cxx - cyy) ** 2 + 4 * cxy * cxy) / (cxx + cyy + 1e-6);
        let ch = "~";
        if (spread > 0.35) {
          const a = ((angle % Math.PI) + Math.PI) % Math.PI;
          ch = a < Math.PI / 8 || a > (7 * Math.PI) / 8 ? "-" : a < (3 * Math.PI) / 8 ? "\\" : a < (5 * Math.PI) / 8 ? "|" : "/";
        }
        const strand = Math.floor((c + Math.sin(r * 0.08) * 2.5) / 1.5);
        cells.push({
          c, r, R: R / n, G: G / n, B: B / n, lum: 0.34, wisp: ch,
          fade: clamp(cover * 2.0, 0.25, 0.8),
          hair: 1, strand, body: r / rows,
          sPhase: hash(strand, 1) * 6.283, sSpeed: 0.6 + hash(strand, 2) * 0.8,
          sAmp: (0.55 + hash(strand, 3) * 0.65) * (0.4 + 0.6 * smooth(face.x - 0.05, face.x + 0.3, c / cols)),
          delay: 0.35 + (REVEAL_SECONDS - 1.1) + hash(c, r) * 0.5, seed: hash(r, c, 7),
        });
      }
    }
  }

  // Photorealistic true-color ASCII mapping (preserves dark brows/eyes/lashes & true skin/pink tones!)
  function applyTheme() {
    document.body.dataset.theme = theme;
    const isDark = theme === "dark";
    const maxIdx = RAMP.length - 1;
    for (let i = 0; i < cells.length; i++) {
      const cell = cells[i];
      const { lum, R, G, B } = cell;

      // Exact clarity-proven tone curve: keeps dark brows/pupils dark & cheeks natural (NO blown-out white 8888 blocks!)
      const tone = isDark
        ? Math.pow(clamp((lum - 0.03) / 0.93, 0, 1), 0.94)
        : Math.pow(clamp(1 - lum, 0, 1), 0.92);
      cell.ch = cell.wisp || RAMP[clamp(Math.round(tone * maxIdx), 0, maxIdx)];

      // True photo RGB (only +12% vibrancy and +10% gentle lift so skin, glasses, eyes & kurti stay true to photo!)
      const gray = 0.299 * R + 0.587 * G + 0.114 * B;
      const sat = isDark ? 1.12 : 1.08;
      let r = gray + (R - gray) * sat;
      let g = gray + (G - gray) * sat;
      let b = gray + (B - gray) * sat;
      if (isDark) {
        r = clamp(r * 1.10, 0, 255) | 0;
        g = clamp(g * 1.10, 0, 255) | 0;
        b = clamp(b * 1.10, 0, 255) | 0;
      } else {
        r = clamp(r * 0.68, 0, 220) | 0;
        g = clamp(g * 0.68, 0, 220) | 0;
        b = clamp(b * 0.68, 0, 220) | 0;
      }
      // Quantize RGB to steps of 4 for fast fillStyle batching with imperceptible difference
      cell.color = `rgb(${(r + 2) & ~3},${(g + 2) & ~3},${(b + 2) & ~3})`;
      cell.alphaQ = Math.round(cell.fade * 25) / 25;
    }
  }

  function buildEyes() {
    eyes = (settings.eyes || []).map((e) => {
      const cx = e.x * cols, cy = e.y * rows;
      const rx = (e.w * cols) / 2, ry = Math.max((e.h * rows) / 2, 1.5);
      const list = [];
      for (let r = Math.floor(cy - ry); r <= Math.ceil(cy + ry); r++) {
        for (let c = Math.floor(cx - rx); c <= Math.ceil(cx + rx); c++) {
          const cell = grid[r] && grid[r][c];
          if (!cell) continue;
          const u = (c - cx) / rx, v = (r - cy) / ry;
          if (u * u + v * v <= 1) { cell.eye = { u, v }; list.push(cell); }
        }
      }
      const lid = grid[Math.round(cy - ry - 1.5)]?.[Math.round(cx)] || list[0];
      for (const cell of list) cell.eye.lid = lid;
      return { cells: list, cx, cy, rx, ry };
    });
  }

  function blinkAmount(t) {
    const period = 4.2;
    const n = Math.floor(t / period);
    const local = t - n * period - hash(n, 3) * 1.5;
    const one = (x) => (x > 0 && x < 0.20 ? Math.sin((x / 0.20) * Math.PI) : 0);
    return Math.max(one(local), hash(n, 9) > 0.7 ? one(local - 0.28) : 0);
  }

  function frame(now) {
    requestAnimationFrame(frame);
    const W = window.innerWidth, H = window.innerHeight;
    const t = (now - startTime) / 1000;
    const motion = calib && !calib.done ? 0 : reduceMotion ? 0.2 : 1;
    const dark = theme === "dark";

    ctx.fillStyle = dark ? "#000000" : "#f4f2ed";
    ctx.fillRect(0, 0, W, H);
    if (!cells.length) return;

    mouse.sx += (mouse.x - mouse.sx) * 0.14;
    mouse.sy += (mouse.y - mouse.sy) * 0.14;
    mouse.presence += ((mouse.active ? 1 : 0) - mouse.presence) * 0.06;

    drawBackdrop(t, motion, dark);

    // Camera pull-back: starts zoomed on her eyes and settles cleanly at 1.0x FULL clear picture (press F for Close-up)
    const face = settings.face || { x: 0.41, y: 0.29 };
    const eyeY = eyes.length ? eyes[0].cy / rows : face.y;
    const intro = easeOut(t / (REVEAL_SECONDS + 1.0));
    const baseZoom = closeupMode ? 1.85 : 1.0;
    const fx = offsetX + face.x * cols * cellW;
    const fy = offsetY + (closeupMode ? face.y : (eyeY + (0.5 - eyeY) * intro)) * rows * cellH;
    const viewCenterX = closeupMode ? W * 0.5 : fx;
    const viewCenterY = closeupMode ? H * 0.46 : offsetY + rows * cellH * 0.5;
    const zoom = (baseZoom + (1 - intro) * 0.55 * motion) *
                 (1 + (closeupMode ? 0.025 : 0.008) * motion * smooth(REVEAL_SECONDS, REVEAL_SECONDS + 4, t) * (0.5 - 0.5 * Math.cos(t * 0.14)));
    const driftX = Math.sin(t * 0.21) * (closeupMode ? 6 : 2.2) * motion;
    const driftY = Math.cos(t * 0.17) * (closeupMode ? 4 : 1.6) * motion;
    const breathe = Math.sin(t * 1.25) * motion;

    ctx.save();
    ctx.translate(viewCenterX + driftX, viewCenterY + driftY);
    ctx.scale(zoom, zoom);
    ctx.translate(-fx, -fy);

    const toWorld = (sx, sy) => [(sx - viewCenterX - driftX) / zoom + fx, (sy - viewCenterY - driftY) / zoom + fy];
    const [mx, my] = toWorld(mouse.sx, mouse.sy);
    const R = mouseRadius / zoom, pres = mouse.presence;

    if (pres > 0.01) {
      const spot = ctx.createRadialGradient(mx, my, 0, mx, my, R * 1.2);
      spot.addColorStop(0, dark ? `rgba(255,255,255,${0.09 * pres})` : `rgba(255,255,255,${0.4 * pres})`);
      spot.addColorStop(1, "rgba(0,0,0,0)");
      ctx.fillStyle = spot;
      ctx.fillRect(mx - R * 1.2, my - R * 1.2, R * 2.4, R * 2.4);
    }

    const eyeMidX = offsetX + (eyes.length ? eyes.reduce((s, e) => s + e.cx, 0) / eyes.length : 0) * cellW;
    const eyeMidY = offsetY + (eyes.length ? eyes[0].cy : 0) * cellH;
    const wanderX = Math.sin(t * 0.4) * 0.3, wanderY = Math.sin(t * 0.3) * 0.15;
    const targetX = wanderX + (clamp((mx - eyeMidX) / 280, -1, 1) - wanderX) * pres;
    const targetY = wanderY + (clamp((my - eyeMidY) / 280, -1, 1) - wanderY) * pres;
    gaze.x += (targetX - gaze.x) * 0.08;
    gaze.y += (targetY - gaze.y) * 0.08;
    const blink = blinkAmount(t);
    const wind = settings.wind || { x: 1, y: 0 };
    const chestX = offsetX + cols * cellW * 0.5;

    for (let i = ripples.length - 1; i >= 0; i--) if (t - ripples[i].t > 2.2) ripples.splice(i, 1);
    const rippleWorld = ripples.map((rp) => { const [x, y] = toWorld(rp.x, rp.y); return { x, y, age: t - rp.t }; });

    // Centered crisp bold monospace glyphs — zero horizontal bleed!
    ctx.font = `bold ${(cellH * 1.02).toFixed(2)}px ${FONT}`;
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    const halfW = cellW * 0.5, halfH = cellH * 0.5;

    let lastColor = "";
    let lastAlpha = -1;
    const glowing = [];
    const shimmerTick = Math.floor(t * 4);
    const scrambleBase = Math.floor(t * 30);

    for (let ci = 0; ci < cells.length; ci++) {
      const cell = cells[ci];
      const p = (t - cell.delay) / 0.65;
      if (p <= 0) continue;
      let ch = cell.ch, color = cell.color, alpha = cell.alphaQ;
      if (p < 1) {
        alpha = cell.fade * p;
        ch = SCRAMBLE[(scrambleBase + ((cell.seed * 100) | 0)) % SCRAMBLE.length];
      }

      let x = offsetX + cell.c * cellW + halfW;
      let y = offsetY + cell.r * cellH + halfH;
      let glow = 0;

      // Subtle breathing on lower body
      const lower = smooth(0.48, 1, cell.body);
      y -= breathe * 2.2 * lower;
      x += (x - chestX) * 0.004 * breathe * lower + Math.sin(t * 0.55) * 1.0 * lower * motion;

      // Gentle wind-blown hair strands
      if (cell.hair) {
        const w = cell.hair * motion * cell.sAmp;
        const sp = cell.sSpeed, ph = cell.sPhase;
        const gust = Math.pow(0.5 + 0.5 * Math.sin(t * sp + ph - cell.r * 0.09), 2);
        const flutter = Math.sin(t * sp * 3.1 + cell.r * 0.35 + ph * 2) * 0.2;
        x += (wind.x * gust * 2.0 + flutter) * w * cellW;
        y += (wind.y * gust * 2.0) * w * cellH * 0.5;
      }

      // Eye gaze shift + glasses-safe blinking
      if (cell.eye && p >= 1) {
        const src = grid[cell.r - Math.round(gaze.y)]?.[cell.c - Math.round(gaze.x * 1.6)];
        if (src && src.eye && Math.abs(cell.eye.u) < 0.85) { ch = src.ch; color = src.color; }
        const lidLine = -1 + 2.2 * blink;
        if (cell.eye.v < lidLine - 0.35 && cell.eye.lid) { ch = cell.eye.lid.ch; color = cell.eye.lid.color; }
        else if (cell.eye.v < lidLine + 0.35 && blink > 0.05) { ch = "-"; color = dark ? "#241916" : "#111"; }
      }

      // Rolling cursor ripples
      if (pres > 0.01) {
        const dx = x - mx, dy = y - my, d2 = dx * dx + dy * dy;
        if (d2 < R * R) {
          const d = Math.sqrt(d2) || 1;
          const f = Math.pow(1 - d2 / (R * R), 2) * pres;
          const wave = Math.sin(d * 0.09 - t * 6);
          const push = wave * f * 3.5 * motion;
          x += (dx / d) * push;
          y += (dy / d) * push;
          glow = Math.max(0, wave) * f * 0.45;
        }
      }

      // Expanding click ripples
      for (let ri = 0; ri < rippleWorld.length; ri++) {
        const rp = rippleWorld[ri];
        const radius = rp.age * 420;
        const rdx = x - rp.x, rdy = y - rp.y, rd = Math.hypot(rdx, rdy);
        const band = 1 - Math.abs(rd - radius) / 50;
        if (band > 0) {
          const k = band * band * (1 - rp.age / 2.2);
          x += (rdx / (rd || 1)) * k * 9;
          y += (rdy / (rd || 1)) * k * 9;
          glow = Math.max(glow, k);
        }
      }

      // Shimmer twinkle
      if (p >= 1 && hash(cell.c, cell.r, shimmerTick) > 0.996) glow = Math.max(glow, 0.55);

      if (ch === " ") continue;
      if (color !== lastColor) { ctx.fillStyle = color; lastColor = color; }
      const aq = p < 1 ? Math.round(alpha * 25) / 25 : alpha;
      if (aq !== lastAlpha) { ctx.globalAlpha = aq; lastAlpha = aq; }
      ctx.fillText(ch, x, y);
      if (glow > 0.04) glowing.push(ch, x, y, glow * cell.fade);
    }

    if (glowing.length) {
      ctx.fillStyle = dark ? "#ffffff" : "#000000";
      for (let i = 0; i < glowing.length; i += 4) {
        ctx.globalAlpha = Math.min(1, glowing[i + 3] * 0.75);
        ctx.fillText(glowing[i], glowing[i + 1], glowing[i + 2]);
      }
    }
    ctx.globalAlpha = 1;

    if (debug) {
      ctx.globalAlpha = 0.42;
      ctx.drawImage(image, offsetX, offsetY, cols * cellW, rows * cellH);
      ctx.globalAlpha = 1;
      ctx.strokeStyle = "lime";
      ctx.lineWidth = 1;
      const f = settings.face || {};
      ctx.beginPath();
      ctx.ellipse(offsetX + f.x * cols * cellW, offsetY + f.y * rows * cellH, f.w * cols * cellW, f.h * rows * cellH, 0, 0, 6.29);
      for (const e of eyes) {
        ctx.moveTo(offsetX + (e.cx + e.rx) * cellW, offsetY + e.cy * cellH);
        ctx.ellipse(offsetX + e.cx * cellW, offsetY + e.cy * cellH, e.rx * cellW, e.ry * cellH, 0, 0, 6.29);
      }
      for (const poly of settings.body || []) {
        poly.forEach(([hx, hy], i) => ctx[i ? "lineTo" : "moveTo"](offsetX + hx * cols * cellW, offsetY + hy * rows * cellH));
        ctx.closePath();
      }
      ctx.stroke();
    }
    ctx.restore();

    if (dark) drawBloom(W, H);
    drawLens(t, dark);
  }

  function drawBackdrop(t, motion, dark) {
    const S = stage;
    ctx.font = `${bg.h * 0.92}px ${FONT}`;
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    ctx.fillStyle = dark ? "rgb(185,195,205)" : "rgb(90,90,90)";
    const tm = t * motion;
    const fade = smooth(0, 1.4, t);
    for (let r = 0; r < bg.rows; r++) {
      for (let c = 0; c < bg.cols; c++) {
        if (bg.skip[r * bg.cols + c]) continue;
        const n = Math.sin(c * 0.09 + tm * 0.35) + Math.sin(r * 0.15 - tm * 0.25 + c * 0.03) +
                  Math.sin((c + r) * 0.05 + tm * 0.2);
        const v = (n + 3) / 6;
        const u = c / bg.cols, w = r / bg.rows;
        const beam = Math.exp(-Math.pow((u - 0.15 - w * 0.55) * 4.2, 2)) * (1 - w * 0.5);
        const level = v * (0.35 + beam * 0.9);
        if (level < 0.28) continue;
        ctx.globalAlpha = fade * clamp((level - 0.28) * (dark ? 0.52 : 0.36), 0, 0.28);
        ctx.fillText(BG_RAMP[clamp(Math.floor(level * BG_RAMP.length), 1, BG_RAMP.length - 1)], S.x + c * bg.w, S.y + r * bg.h);
      }
    }
    ctx.globalAlpha = 1;

    ctx.fillStyle = dark ? "rgba(255,255,255,0.30)" : "rgba(0,0,0,0.18)";
    for (const d of dust) {
      const x = S.x + ((d.x + t * 0.004 * d.s) % 1) * S.w;
      const y = S.y + ((d.y - t * 0.006 * d.s + 1) % 1) * S.h + Math.sin(t * 0.5 + d.p) * 8;
      ctx.fillRect(x, y, d.s * 1.6, d.s * 1.6);
    }
  }

  // Crisp subtle bloom (glows cleanly without blurring fine facial/glasses/print clarity)
  const bloom = document.createElement("canvas");
  const bctx = bloom.getContext("2d");
  function drawBloom(W, H) {
    const bw = Math.ceil(W / 3), bh = Math.ceil(H / 3);
    if (bloom.width !== bw || bloom.height !== bh) { bloom.width = bw; bloom.height = bh; }
    bctx.clearRect(0, 0, bw, bh);
    bctx.drawImage(canvas, 0, 0, bw, bh);
    ctx.save();
    ctx.globalCompositeOperation = "lighter";
    ctx.globalAlpha = 0.20;
    if ("filter" in ctx) ctx.filter = "blur(2.0px)";
    ctx.drawImage(bloom, 0, 0, W, H);
    ctx.restore();
  }

  function drawLens(t, dark) {
    const S = stage, cx = S.x + S.w / 2, cy = S.y + S.h / 2;
    const innerR = Math.min(S.w, S.h) * 0.42;
    const outerR = Math.max(S.w * 0.68, S.h * 0.70, Math.hypot(S.w, S.h) * 0.58);
    const vig = ctx.createRadialGradient(cx, cy, innerR, cx, cy, outerR);
    vig.addColorStop(0, "rgba(0,0,0,0)");
    vig.addColorStop(1, dark ? "rgba(0,0,0,0.42)" : "rgba(0,0,0,0.16)");
    ctx.fillStyle = vig;
    ctx.fillRect(S.x, S.y, S.w, S.h);

    if (grain) {
      ctx.save();
      ctx.globalAlpha = dark ? 0.035 : 0.04;
      ctx.globalCompositeOperation = "overlay";
      ctx.translate(Math.random() * 160, Math.random() * 160);
      ctx.fillStyle = grain;
      ctx.fillRect(S.x - 160, S.y - 160, S.w + 160, S.h + 160);
      ctx.restore();
    }

    const fadeIn = 1 - smooth(0, 1.0, t);
    if (fadeIn > 0) {
      ctx.fillStyle = `rgba(0,0,0,${fadeIn})`;
      ctx.fillRect(S.x, S.y, S.w, S.h);
    }
  }

  function load(src, newSettings) {
    const img = new Image();
    img.onload = () => {
      image = img;
      cutoutImage = img;
      if (newSettings) settings = newSettings;
      startTime = performance.now();
      build();
    };
    img.src = src;
  }
  if (window.PORTRAIT_RAW_SRC) {
    const rimg = new Image();
    rimg.onload = () => { rawImage = rimg; };
    rimg.src = window.PORTRAIT_RAW_SRC;
  }

  const welcome = document.getElementById("welcome");
  const toast = document.getElementById("toast");
  const showToast = (html) => { toast.innerHTML = html; toast.hidden = !html; };

  function loadFile(file) {
    if (!file || !file.type.startsWith("image/")) return;
    const reader = new FileReader();
    reader.onload = () => {
      const base = window.PORTRAIT_SETTINGS || {};
      load(reader.result, { face: base.face || { x: 0.5, y: 0.42, w: 0.18, h: 0.28 }, wind: base.wind });
      if (welcome) welcome.hidden = true;
      showToast("Photo loaded. Press <b>C</b> and click your eyes and chin to switch on blinking and eye-tracking.");
      setTimeout(() => { if (!calib) showToast(""); }, 8000);
    };
    reader.readAsDataURL(file);
  }
  window.addEventListener("dragover", (e) => e.preventDefault());
  window.addEventListener("drop", (e) => { e.preventDefault(); loadFile(e.dataTransfer.files[0]); });
  const picker = document.getElementById("picker");
  if (picker) picker.addEventListener("change", () => loadFile(picker.files[0]));

  let calib = null;
  const CALIB_STEPS = [
    "the centre of the eye on the <b>left</b> of the screen",
    "the centre of the eye on the <b>right</b> of the screen",
    "the <b>bottom of the chin</b>"
  ];
  function startCalib() {
    if (!image) return;
    calib = { pts: [] };
    startTime = performance.now() - 60000;
    showToast(`Set-up 1/3: click ${CALIB_STEPS[0]}. <i>(Esc to cancel)</i>`);
  }
  function calibClick(x, y) {
    calib.pts.push([(x - offsetX) / (cols * cellW), (y - offsetY) / (rows * cellH)]);
    const n = calib.pts.length;
    if (n < 3) { showToast(`Set-up ${n + 1}/3: click ${CALIB_STEPS[n]}.`); return; }
    const [[lx, ly], [rx, ry], [, chinY]] = calib.pts;
    const dx = Math.abs(rx - lx), eyeY = (ly + ry) / 2, aspect = image.width / image.height;
    const r3 = (v) => Math.round(v * 1000) / 1000;
    const ew = r3(dx * 0.45), eh = r3(dx * 0.45 * aspect * 0.42);
    const eyesSet = [{ x: r3(lx), y: r3(ly), w: ew, h: eh }, { x: r3(rx), y: r3(ry), w: ew, h: eh }];
    const faceSet = { x: r3((lx + rx) / 2), y: r3(eyeY + (chinY - eyeY) * 0.25), w: r3(dx), h: r3((chinY - eyeY) * 0.83) };
    settings = Object.assign({}, settings, { eyes: eyesSet, face: faceSet });
    calib = null;
    build();
    const code = `eyes: [\n    ${JSON.stringify(eyesSet[0])},\n    ${JSON.stringify(eyesSet[1])}\n  ],\n  face: ${JSON.stringify(faceSet)},`
      .replace(/"(\w+)":/g, "$1: ").replace(/,(?=\w)/g, ", ");
    if (navigator.clipboard) navigator.clipboard.writeText(code).catch(() => {});
    showToast(`Done! Blinking and eye-tracking are on.<pre>${code}</pre><i>Press D to check. Click anywhere to close.</i>`);
    calib = { done: true };
  }

  const setMouse = (x, y) => {
    if (!mouse.active && mouse.presence < 0.05) { mouse.sx = x; mouse.sy = y; }
    mouse.x = x; mouse.y = y; mouse.active = true;
  };
  window.addEventListener("pointermove", (e) => setMouse(e.clientX, e.clientY));
  document.addEventListener("pointerleave", () => { mouse.active = false; });
  window.addEventListener("blur", () => { mouse.active = false; });
  window.addEventListener("pointerdown", (e) => {
    if (e.target.closest && e.target.closest("#welcome, #toast pre")) return;
    if (calib && calib.done) { calib = null; showToast(""); return; }
    if (calib) { calibClick(e.clientX, e.clientY); return; }
    setMouse(e.clientX, e.clientY);
    ripples.push({ x: e.clientX, y: e.clientY, t: (performance.now() - startTime) / 1000 });
  });
  window.addEventListener("keydown", (e) => {
    const k = e.key.toLowerCase();
    if (k === "t") { theme = theme === "dark" ? "paper" : "dark"; localStorage.setItem("ascii-theme", theme); applyTheme(); }
    if (k === "f") {
      closeupMode = !closeupMode;
      showToast(closeupMode ? "Face close-up (press F for full picture)" : "Full picture (press F for close-up)");
      setTimeout(() => { if (!calib) showToast(""); }, 1800);
    }
    if (k === "b") {
      useCutout = !useCutout;
      if (!useCutout && rawImage) image = rawImage;
      else if (cutoutImage) image = cutoutImage;
      build();
      showToast(useCutout ? "Clean black background (press B for untouched photo)" : "Untouched original photo (press B for clean black)");
      setTimeout(() => { if (!calib) showToast(""); }, 2200);
    }
    if (k === "s") {
      const dpr = canvas.width / window.innerWidth;
      const out = document.createElement("canvas");
      out.width = Math.round(stage.w * dpr); out.height = Math.round(stage.h * dpr);
      out.getContext("2d").drawImage(canvas, stage.x * dpr, stage.y * dpr, out.width, out.height, 0, 0, out.width, out.height);
      const a = document.createElement("a");
      a.download = "animated-ascii-portrait.png"; a.href = out.toDataURL("image/png"); a.click();
    }
    if (k === "r") startTime = performance.now();
    if (k === "d") debug = !debug;
    if (k === "c") startCalib();
    if (k === "escape" && calib) { calib = null; showToast(""); }
  });
  let resizeTimer;
  window.addEventListener("resize", () => { clearTimeout(resizeTimer); resizeTimer = setTimeout(build, 150); });

  build();
  if (window.PORTRAIT_SRC) load(window.PORTRAIT_SRC);
  else if (welcome) welcome.hidden = false;
  requestAnimationFrame(frame);
})();

/* Spent Wrapped: the motion, sound and controls. The figures come from the page (the #data block). */
(function () {
  "use strict";
  var D = JSON.parse(document.getElementById("data").textContent);
  var $ = function (id) { return document.getElementById(id); };
  var stage = $("stage"), scenes = [].slice.call(document.querySelectorAll(".scene"));
  var reduced = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;
  var seed = 7;
  function rnd() { seed = (seed * 16807) % 2147483647; return (seed - 1) / 2147483646; }
  function el(tag, cls) { var e = document.createElement(tag); if (cls) e.className = cls; return e; }

  /* ---------- the decorative pieces ---------- */
  var SHADES = ["#ffffff10", "#1d5f4b", "#2a8a69", "#3fbb8b", "#6ee7b7"];
  if ($("heat")) D.heat.forEach(function (level, i) {
    var c = el("i");
    c.style.setProperty("--c", SHADES[level]);
    c.style.setProperty("--d", (0.45 + (i % 19) * 0.07 + rnd() * 0.25).toFixed(2) + "s");
    $("heat").appendChild(c);
  });
  if ($("rain")) for (var i = 0; i < 18; i++) {
    var coin = el("span", "coin"), size = 16 + rnd() * 22;
    coin.textContent = D.symbol.slice(0, 2);
    coin.style.cssText = "left:" + rnd() * 370 + "px;--s:" + size + "px;--t:" + (2.6 + rnd() * 2.8) + "s;--d:" + rnd() * 3 + "s;opacity:" + (0.35 + rnd() * 0.5);
    $("rain").appendChild(coin);
  }
  var ICON = {
    food: "M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7",
    cart: "M2 2h2l2.7 12.4a2 2 0 0 0 2 1.6h9.7a2 2 0 0 0 2-1.6L22 7H5.1M9 22a1 1 0 1 0 0-2 1 1 0 0 0 0 2M20 22a1 1 0 1 0 0-2 1 1 0 0 0 0 2",
    plane: "M17.8 19.2 16 11l3.5-3.5C21 6 21.5 4 21 3c-1-.5-3 0-4.5 1.5L13 8 4.8 6.2c-.5-.1-.9.1-1.1.5l-.3.5c-.2.5-.1 1 .3 1.3L9 12l-2 3H4l-1 1 3 2 2 3 1-1v-3l3-2 3.5 5.3c.3.4.8.5 1.3.3l.5-.2c.4-.3.6-.7.5-1.2z",
    bag: "M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4ZM3 6h18M16 10a4 4 0 0 1-8 0",
    home: "m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM9 22V12h6v10",
    tag: "M12.6 2.6a2 2 0 0 0-1.4-.6H4a2 2 0 0 0-2 2v7.2a2 2 0 0 0 .6 1.4l8.7 8.7a2.4 2.4 0 0 0 3.4 0l6.6-6.6a2.4 2.4 0 0 0 0-3.4zM7.5 7.5h.01"
  };
  function iconFor(name) {
    if (/dining|food|restaurant|eat|snack|coffee|chai/i.test(name)) return ICON.food;
    if (/grocer|market|vegetable/i.test(name)) return ICON.cart;
    if (/travel|transport|flight|fuel|cab|trip/i.test(name)) return ICON.plane;
    if (/shop|cloth|fashion/i.test(name)) return ICON.bag;
    if (/rent|home|house|utilit/i.test(name)) return ICON.home;
    return ICON.tag;
  }
  // size, left, top, colours: biggest first, arranged so they never cover each other
  var SPOTS = [[176, 58, 38, "#ff9f68,#e8556b"], [130, 204, 6, "#6ee7b7,#0f9d76"], [114, 0, 190, "#8fa8ff,#3b57d9"], [96, 228, 170, "#f0a6ff,#a43dd6"], [86, 128, 246, "#ffd66b,#e08a00"]];
  if ($("bubbles")) D.bubbles.forEach(function (b, n) {
    var s = SPOTS[n], d = el("div", "bub");
    d.style.cssText = "width:" + s[0] + "px;height:" + s[0] + "px;left:" + s[1] + "px;top:" + s[2] + "px;--s:" + s[0] + "px;--d:" + (0.35 + n * 0.18) + "s;--b:" + (2.4 + n * 0.4) + "s;background:linear-gradient(145deg," + s[3] + ")";
    var icon = Math.round(s[0] * 0.2);
    d.innerHTML = '<svg width="' + icon + '" height="' + icon + '" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="' + iconFor(b.name) + '"/></svg>';
    var pct = el("b"), name = el("small");
    pct.textContent = b.percent + "%";
    name.textContent = b.name;
    d.appendChild(pct);
    d.appendChild(name);
    $("bubbles").appendChild(d);
  });
  if ($("stamps")) for (i = 0; i < D.stamps; i++) { var st = el("i"); st.style.setProperty("--d", 2 + i * 0.09 + "s"); $("stamps").appendChild(st); }
  if ($("months")) D.months.forEach(function (h, n) {
    var d = el("div", n === D.topMonth ? "top" : "");
    d.innerHTML = '<i style="--h:' + Number(h) + "%;--d:" + (0.45 + n * 0.08) + 's"></i><small>' + "JFMAMJJASOND"[n] + "</small>";
    $("months").appendChild(d);
  });
  if ($("lamps")) for (i = 0; i < 16; i++) {
    var lamp = el("span", "lamp");
    lamp.style.cssText = "left:" + (12 + i * 24) + "px;top:" + (66 + Math.sin(i / 1.7) * 12 + (i % 2) * 5) + "px;--d:" + rnd() * 1.4 + "s";
    $("lamps").appendChild(lamp);
  }
  if ($("stars")) for (i = 0; i < 70; i++) {
    var star = el("span", "star"), z = rnd() * 2.4 + 0.6;
    star.style.cssText = "width:" + z + "px;height:" + z + "px;left:" + rnd() * 390 + "px;top:" + rnd() * 560 + "px;--t:" + (1 + rnd() * 2) + "s;--d:" + rnd() * 2 + "s";
    $("stars").appendChild(star);
  }

  /* ---------- numbers that count up ---------- */
  var asMoney = new Intl.NumberFormat(D.locale, { style: "currency", currency: D.currency, maximumFractionDigits: 0, minimumFractionDigits: 0 });
  var asNumber = new Intl.NumberFormat(D.locale);
  function countUp(node) {
    var to = Number(node.getAttribute("data-count")), fmt = node.getAttribute("data-money") ? asMoney : asNumber;
    var t0 = performance.now() + 350;
    (function tick(now) {
      var p = Math.max(0, Math.min(1, (now - t0) / 1500)), e = 1 - Math.pow(1 - p, 4);
      node.textContent = fmt.format(Math.round(to * (reduced ? 1 : e)));
      if (p < 1 && !reduced && node.closest(".scene").classList.contains("on")) requestAnimationFrame(tick);
    })(performance.now());
  }

  /* ---------- confetti and fireworks ---------- */
  var cv = $("confetti"), cx = cv.getContext("2d"), bits = [], raf = 0, prev = 0;
  var dpr = Math.min(3, window.devicePixelRatio || 1);
  cv.width = 390 * dpr; cv.height = 844 * dpr; cv.style.width = "390px"; cv.style.height = "844px"; cx.scale(dpr, dpr);
  function frames() { var now = performance.now(), k = prev ? Math.min(3, (now - prev) / 16.667) : 1; prev = now; return k; }
  function burst() {
    var cols = ["#6ee7b7", "#8fa8ff", "#ffd66b", "#ff9f68", "#fff"];
    bits = [];
    for (var n = 0; n < 150; n++) {
      var a = Math.random() * Math.PI * 2, v = 3 + Math.random() * 9;
      bits.push({ x: 195, y: 330, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 5, w: 5 + Math.random() * 6, h: 8 + Math.random() * 8, r: Math.random() * 6, vr: (Math.random() - 0.5) * 0.4, c: cols[n % 5], life: 1 });
    }
    cancelAnimationFrame(raf); prev = 0; drawBits();
  }
  function drawBits() {
    var k = frames();
    cx.clearRect(0, 0, 390, 844);
    bits.forEach(function (b) {
      b.x += b.vx * k; b.y += b.vy * k; b.vy += 0.22 * k; b.vx *= Math.pow(0.985, k); b.r += b.vr * k; b.life -= 0.007 * k;
      cx.save(); cx.globalAlpha = Math.max(0, b.life); cx.translate(b.x, b.y); cx.rotate(b.r); cx.fillStyle = b.c;
      cx.fillRect(-b.w / 2, -b.h / 2, b.w, b.h * Math.abs(Math.cos(b.r * 2))); cx.restore();
    });
    bits = bits.filter(function (b) { return b.life > 0 && b.y < 880; });
    if (bits.length) raf = requestAnimationFrame(drawBits); else cx.clearRect(0, 0, 390, 844);
  }
  var shells = [], sparks = [], fwOn = false, fwTimer = 0;
  var FW = ["#8fa8ff", "#ffd66b", "#ff9f68", "#6ee7b7", "#f0a6ff", "#ffffff"];
  function explode(x, y, col) {
    for (var n = 0; n < 56; n++) {
      var a = (n / 56) * Math.PI * 2 + Math.random() * 0.2, v = 1.2 + Math.random() * 3.6;
      sparks.push({ x: x, y: y, px: x, py: y, vx: Math.cos(a) * v, vy: Math.sin(a) * v, c: col, life: 1 });
    }
  }
  function fireworks() {
    if (!fwOn) return;
    var k = frames();
    cx.globalCompositeOperation = "destination-out"; cx.fillStyle = "rgba(0,0,0," + (1 - Math.pow(0.8, k)) + ")"; cx.fillRect(0, 0, 390, 844);
    cx.globalCompositeOperation = "lighter";
    if (!paused && !held) {
      shells = shells.filter(function (s) {
        s.y += s.vy * k; s.vy += 0.1 * k;
        cx.fillStyle = s.c; cx.beginPath(); cx.arc(s.x, s.y, 2.4, 0, 7); cx.fill();
        if (s.y <= s.top || s.vy >= -1) { explode(s.x, s.y, s.c); Sound.pop(); return false; }
        return true;
      });
      sparks = sparks.filter(function (p) {
        p.px = p.x; p.py = p.y; p.x += p.vx * k; p.y += p.vy * k; p.vy += 0.035 * k; p.vx *= Math.pow(0.975, k); p.vy *= Math.pow(0.975, k); p.life -= 0.012 * k;
        cx.globalAlpha = Math.max(0, p.life); cx.strokeStyle = p.c; cx.lineWidth = 2.2; cx.beginPath(); cx.moveTo(p.px, p.py); cx.lineTo(p.x, p.y); cx.stroke(); cx.globalAlpha = 1;
        return p.life > 0;
      });
    }
    cx.globalCompositeOperation = "source-over";
    raf = requestAnimationFrame(fireworks);
  }
  function startFireworks() {
    if (reduced) return;
    fwOn = true; shells = []; sparks = []; prev = 0;
    explode(95, 190, FW[0]); explode(300, 150, FW[1]);
    clearInterval(fwTimer);
    fwTimer = setInterval(function () {
      if (!paused && !held) shells.push({ x: 60 + Math.random() * 270, y: 860, vy: -(10 + Math.random() * 3), top: 120 + Math.random() * 250, c: FW[Math.floor(Math.random() * FW.length)] });
    }, 520);
    fireworks();
  }
  function stopFireworks() { fwOn = false; clearInterval(fwTimer); }

  /* ---------- sound: "Life of Riley" by Kevin MacLeod (CC BY 4.0), plus little effects made in code ---------- */
  var Sound = (function () {
    var audio = new Audio("/wrapped-assets/music.mp3"), ac = null, fx = null, on = true, fade = 0;
    audio.loop = true; audio.preload = "auto";
    function fadeIn() {
      clearInterval(fade); audio.volume = 0;
      fade = setInterval(function () { audio.volume = Math.min(0.75, audio.volume + 0.03); if (audio.volume >= 0.75) clearInterval(fade); }, 40);
    }
    function play() { var p = audio.play(); if (p) p.catch(function () {}); }
    function start() {
      var A = window.AudioContext || window.webkitAudioContext;
      if (!ac && A) { ac = new A(); fx = ac.createGain(); fx.gain.value = on ? 0.6 : 0; fx.connect(ac.destination); }
      if (ac && ac.state === "suspended") ac.resume();
      if (audio.paused) { fadeIn(); play(); }
    }
    function tone(midi, at, len, vol) {
      var o = ac.createOscillator(), g = ac.createGain();
      o.type = "sine"; o.frequency.value = 440 * Math.pow(2, (midi - 69) / 12);
      g.gain.setValueAtTime(0.0001, at); g.gain.exponentialRampToValueAtTime(vol, at + 0.01); g.gain.exponentialRampToValueAtTime(0.0001, at + len);
      o.connect(g); g.connect(fx); o.start(at); o.stop(at + len + 0.05);
    }
    function noise(at, len, vol, freq, type) {
      var b = ac.createBuffer(1, Math.ceil(ac.sampleRate * len), ac.sampleRate), d = b.getChannelData(0);
      for (var n = 0; n < d.length; n++) d[n] = (Math.random() * 2 - 1) * Math.pow(1 - n / d.length, 2);
      var s = ac.createBufferSource(), f = ac.createBiquadFilter(), g = ac.createGain();
      s.buffer = b; f.type = type; f.frequency.value = freq; g.gain.value = vol;
      s.connect(f); f.connect(g); g.connect(fx); s.start(at);
    }
    return {
      start: start,
      restart: function () { audio.currentTime = 0; start(); },
      pause: function (p) { if (p) { audio.pause(); if (ac) ac.suspend(); } else { play(); if (ac) ac.resume(); } },
      toggle: function () { on = !on; audio.muted = !on; if (fx) fx.gain.value = on ? 0.6 : 0; return on; },
      sparkle: function () { if (ac && on) [72, 76, 79, 84, 88, 91].forEach(function (m, n) { tone(m, ac.currentTime + n * 0.09, 0.8, 0.08); }); },
      pop: function () { if (ac && on) { noise(ac.currentTime, 0.35, 0.14, 900, "lowpass"); noise(ac.currentTime + 0.05, 0.4, 0.04, 5000, "highpass"); } },
      playing: function () { return !audio.paused; }
    };
  })();

  /* ---------- the story player ---------- */
  var bars = $("bars");
  scenes.forEach(function () { var b = el("i"); b.appendChild(el("b")); bars.appendChild(b); });
  var cur = 0, elapsed = 0, last = 0, held = false, paused = false, timer = 0;
  var PLAY = '<svg width="14" height="14" viewBox="0 0 24 24" fill="#fff"><path d="M7 4v16l13-8z"/></svg>';
  var STOP = '<svg width="14" height="14" viewBox="0 0 24 24" fill="#fff"><path d="M6 4h4v16H6zM14 4h4v16h-4z"/></svg>';
  var LOUD = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 5 6 9H2v6h4l5 4zM15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14"/></svg>';
  var MUTE = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 5 6 9H2v6h4l5 4zM22 9l-6 6M16 9l6 6"/></svg>';
  // the first screen waits for a tap (which is also what lets the music start); the last one stays
  function lasts(n) { return n === 0 || n === scenes.length - 1 ? 0 : Number(scenes[n].getAttribute("data-ms")) || 6000; }
  function paint() {
    [].forEach.call(bars.children, function (b, n) {
      var done = n < cur ? 1 : n > cur ? 0 : cur === scenes.length - 1 ? 1 : lasts(cur) ? Math.min(1, elapsed / lasts(cur)) : 0;
      b.firstChild.style.transform = "scaleX(" + done + ")";
    });
  }
  function show(n) {
    cur = Math.max(0, Math.min(scenes.length - 1, n));
    elapsed = 0; stopFireworks(); cancelAnimationFrame(raf); cx.clearRect(0, 0, 390, 844); clearTimeout(timer);
    scenes.forEach(function (s) { s.classList.remove("on"); });
    var s = scenes[cur];
    void s.offsetWidth;
    s.classList.add("on");
    s.querySelectorAll("[data-count]").forEach(countUp);
    if (s.id === "s7" && !reduced) timer = setTimeout(function () { burst(); Sound.sparkle(); }, 1700);
    if (s.id === "ny") { startFireworks(); timer = setTimeout(Sound.sparkle, 2100); }
    paint();
  }
  function loop(now) {
    if (last && !held && !paused && lasts(cur)) { elapsed += now - last; if (elapsed >= lasts(cur)) show(cur + 1); else paint(); }
    last = now;
    requestAnimationFrame(loop);
  }
  function setPaused(p) {
    paused = p; Sound.pause(p); $("pause").innerHTML = p ? PLAY : STOP;
    if (stage.getAnimations) stage.getAnimations({ subtree: true }).forEach(function (a) { if (p) a.pause(); else a.play(); });
  }
  $("pause").innerHTML = STOP;
  $("sound").innerHTML = LOUD;
  $("pause").addEventListener("click", function () { setPaused(!paused); });
  $("sound").addEventListener("click", function () { Sound.start(); $("sound").innerHTML = Sound.toggle() ? LOUD : MUTE; });
  var downAt = 0, holdTimer = 0, controls = "button,[role=switch],a";
  stage.addEventListener("pointerdown", function (e) { if (e.target.closest(controls)) return; downAt = Date.now(); holdTimer = setTimeout(function () { held = true; }, 220); });
  stage.addEventListener("pointercancel", function () { clearTimeout(holdTimer); held = false; downAt = 0; });
  stage.addEventListener("pointerup", function (e) {
    if (e.target.closest(controls) || !downAt) return;
    clearTimeout(holdTimer);
    var long = Date.now() - downAt > 220;
    held = false; downAt = 0;
    if (long) return;
    if (!paused) Sound.start();
    var r = stage.getBoundingClientRect();
    show((e.clientX - r.left) / r.width < 0.3 ? cur - 1 : cur + 1);
  });
  document.addEventListener("keydown", function (e) {
    if (e.key === "ArrowRight") { if (!paused) Sound.start(); show(cur + 1); }
    else if (e.key === "ArrowLeft") show(cur - 1);
    else if (e.key === " " && !e.target.closest(controls)) { e.preventDefault(); setPaused(!paused); }
  });
  // leaving the tab or switching apps stops the music
  document.addEventListener("visibilitychange", function () { if (document.hidden && !paused && Sound.playing()) setPaused(true); });

  /* ---------- the share card ---------- */
  if ($("replay")) $("replay").addEventListener("click", function () { setPaused(false); Sound.restart(); show(1); });
  var hidden = false;
  function toggleHide() { hidden = stage.classList.toggle("private"); $("hide").setAttribute("aria-checked", String(hidden)); }
  if ($("hide")) {
    $("hide").addEventListener("click", toggleHide);
    $("hide").addEventListener("keydown", function (e) { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); toggleHide(); } });
  }
  function round(c, x, y, w, h, r) { c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
  function fit(c, text, width) { var t = String(text); while (t.length > 3 && c.measureText(t).width > width) t = t.slice(0, -2) + "…"; return t; }
  /* the summary drawn as a picture (1080 x 1350), so it can be shared anywhere */
  function posterImage() {
    var k = D.poster, canvas = document.createElement("canvas"), c = canvas.getContext("2d");
    canvas.width = 1080; canvas.height = 1350;
    c.fillStyle = "#12172f"; c.fillRect(0, 0, 1080, 1350);
    [[1080, 0, 900, "rgba(38,84,240,0.95)"], [0, 1350, 800, "rgba(123,61,240,0.9)"]].forEach(function (g) {
      var grad = c.createRadialGradient(g[0], g[1], 0, g[0], g[1], g[2]);
      grad.addColorStop(0, g[3]); grad.addColorStop(1, "rgba(18,23,47,0)");
      c.fillStyle = grad; c.fillRect(0, 0, 1080, 1350);
    });
    c.fillStyle = "#fff"; c.textBaseline = "alphabetic";
    c.font = "800 64px Inter, sans-serif"; c.fillText("Spent.", 80, 150);
    c.font = "600 36px Inter, sans-serif"; c.globalAlpha = 0.7; c.textAlign = "right"; c.fillText(fit(c, k.name, 420) + " · " + k.year, 1000, 146); c.textAlign = "left"; c.globalAlpha = 1;
    c.font = "600 34px Inter, sans-serif"; c.globalAlpha = 0.7; c.fillText("MY " + k.year + ", WRAPPED", 80, 270); c.globalAlpha = 1;
    c.font = "800 84px Inter, sans-serif"; c.fillText(fit(c, k.title, 920), 80, 370);
    k.stats.forEach(function (s, n) {
      var x = 80 + (n % 2) * 470, y = 450 + Math.floor(n / 2) * 230;
      c.fillStyle = "rgba(255,255,255,0.09)"; round(c, x, y, 450, 205, 40); c.fill();
      c.fillStyle = "#fff"; c.globalAlpha = 0.68; c.font = "600 32px Inter, sans-serif"; c.fillText(s.label, x + 36, y + 72); c.globalAlpha = 1;
      c.font = "800 60px Inter, sans-serif"; c.fillText(fit(c, hidden && s.money ? "••••" : s.value, 380), x + 36, y + 152);
    });
    c.globalAlpha = 0.7; c.font = "600 32px Inter, sans-serif"; c.textAlign = "center"; c.fillText("spentonline.in", 540, 1275);
    return canvas;
  }
  if ($("share")) $("share").addEventListener("click", function () {
    posterImage().toBlob(function (blob) {
      if (!blob) return;
      var name = "spent-wrapped-" + D.poster.year + ".png";
      var file = window.File ? new File([blob], name, { type: "image/png" }) : null;
      if (file && navigator.canShare && navigator.canShare({ files: [file] })) {
        navigator.share({ files: [file], title: "My " + D.poster.year + ", wrapped" }).catch(function () {});
        return;
      }
      var a = document.createElement("a");
      a.href = URL.createObjectURL(blob); a.download = name; a.click();
      setTimeout(function () { URL.revokeObjectURL(a.href); }, 4000);
    }, "image/png");
  });

  /* ---------- fit any screen ---------- */
  function resize() {
    var phone = innerWidth <= 520;
    var s = phone ? Math.min(innerWidth / 390, innerHeight / 844) : Math.min(1, (innerHeight - 46) / 844);
    stage.style.transform = "scale(" + s + ")";
    stage.style.position = "absolute";
    stage.style.left = "calc(50% - 195px)";
    stage.style.top = "calc(50% - " + (422 + (phone ? 0 : 10)) + "px)";
  }
  addEventListener("resize", resize);
  resize();
  (document.fonts ? document.fonts.ready : Promise.resolve()).then(function () { show(0); requestAnimationFrame(loop); });
})();

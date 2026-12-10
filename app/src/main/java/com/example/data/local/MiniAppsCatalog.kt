package com.example.data.local

import com.example.data.model.MiniAppItem

object MiniAppsCatalog {
    val items: List<MiniAppItem> = listOf(
        MiniAppItem(
            id = "mini_json_studio",
            title = "JSON Formatter & Validator",
            subtitle = "Format, minify, validate & inspect JSON payloads offline",
            category = "DevTools",
            badge = "JSON",
            files = mapOf(
                "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>JSON Studio</title>
  <style>
    * { box-sizing: border-box; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }
    body { margin: 0; background: #0a0d12; color: #e6edf3; padding: 14px; }
    h2 { margin: 0 0 10px; font-size: 16px; color: #34d399; }
    textarea { width: 100%; height: 220px; background: #11161f; color: #e6edf3; border: 1px solid #243044; border-radius: 10px; padding: 12px; font-size: 13px; }
    .row { display: flex; gap: 8px; margin: 10px 0; flex-wrap: wrap; }
    button { background: #10b981; color: #05130d; border: none; padding: 9px 14px; border-radius: 8px; font-weight: 700; cursor: pointer; }
    button.sec { background: #1e293b; color: #e2e8f0; }
    #status { font-size: 12px; margin-bottom: 8px; color: #38bdf8; }
    pre { background: #0f141c; border: 1px solid #1e293b; border-radius: 10px; padding: 12px; overflow: auto; font-size: 12px; min-height: 140px; }
  </style>
</head>
<body>
  <h2>{ } JSON Studio</h2>
  <textarea id="input">{"app":"AntiGem","version":"1.0","features":["Mobile IDE","Multi-Provider AI","Auto-Fallback","Live Preview"]}</textarea>
  <div class="row">
    <button onclick="fmt(2)">Beautify</button>
    <button class="sec" onclick="fmt(0)">Minify</button>
    <button class="sec" onclick="copyOut()">Copy</button>
  </div>
  <div id="status">Ready</div>
  <pre id="out"></pre>
  <script>
    function fmt(indent) {
      const el = document.getElementById('input');
      const out = document.getElementById('out');
      const st = document.getElementById('status');
      try {
        const parsed = JSON.parse(el.value);
        const res = indent ? JSON.stringify(parsed, null, indent) : JSON.stringify(parsed);
        out.textContent = res;
        st.style.color = '#34d399';
        st.textContent = 'Valid JSON (' + res.length + ' chars)';
        console.log('Formatted JSON successfully');
      } catch (e) {
        st.style.color = '#f87171';
        st.textContent = 'Error: ' + e.message;
        out.textContent = '';
        console.error(e.message);
      }
    }
    function copyOut() {
      const txt = document.getElementById('out').textContent;
      if (navigator.clipboard && txt) navigator.clipboard.writeText(txt);
      document.getElementById('status').textContent = 'Copied output';
    }
    fmt(2);
  </script>
</body>
</html>
                """.trimIndent()
            )
        ),
        MiniAppItem(
            id = "mini_regex_lab",
            title = "Regex Pattern Lab",
            subtitle = "Real-time regular expression matcher & group inspector",
            category = "DevTools",
            badge = "REGEX",
            files = mapOf(
                "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Regex Lab</title>
  <style>
    body { margin: 0; padding: 14px; background: #0a0d12; color: #e6edf3; font-family: system-ui, sans-serif; }
    h2 { margin: 0 0 10px; font-size: 16px; color: #38bdf8; }
    .row { display: flex; gap: 8px; margin-bottom: 10px; }
    input, textarea { width: 100%; background: #11161f; color: #e6edf3; border: 1px solid #243044; border-radius: 8px; padding: 10px; font-family: monospace; }
    #flags { width: 72px; }
    .preview { background: #0f141c; border: 1px solid #1e293b; border-radius: 10px; padding: 12px; line-height: 1.6; white-space: pre-wrap; font-family: monospace; margin-top: 10px; }
    mark { background: rgba(16, 185, 129, 0.35); color: #6ee7b7; border-radius: 4px; padding: 0 2px; }
    #info { font-size: 12px; color: #94a3b8; margin-top: 8px; }
  </style>
</head>
<body>
  <h2>/.* / Regex Lab</h2>
  <div class="row">
    <input id="pat" value="[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-z]{2,}" placeholder="Pattern" />
    <input id="flags" value="g" placeholder="Flags" />
  </div>
  <textarea id="sample" rows="5">Contact team@antigem.dev or support@9router.io for mobile IDE access.</textarea>
  <div id="info"></div>
  <div class="preview" id="preview"></div>
  <script>
    const pat = document.getElementById('pat');
    const flags = document.getElementById('flags');
    const sample = document.getElementById('sample');
    const preview = document.getElementById('preview');
    const info = document.getElementById('info');
    function run() {
      try {
        const re = new RegExp(pat.value, flags.value || 'g');
        const txt = sample.value;
        const matches = [...txt.matchAll(new RegExp(pat.value, flags.value.includes('g') ? flags.value : flags.value + 'g'))];
        info.textContent = matches.length + ' match(es) found';
        info.style.color = '#34d399';
        const esc = s => s.replace(/&/g,'&amp;').replace(/</g,'&lt;');
        let out = '', last = 0;
        for (const m of matches) {
          out += esc(txt.slice(last, m.index)) + '<mark>' + esc(m[0]) + '</mark>';
          last = m.index + m[0].length;
          if (!m[0].length) break;
        }
        out += esc(txt.slice(last));
        preview.innerHTML = out;
      } catch (e) {
        info.textContent = 'Invalid regex: ' + e.message;
        info.style.color = '#f87171';
      }
    }
    [pat, flags, sample].forEach(el => el.addEventListener('input', run));
    run();
  </script>
</body>
</html>
                """.trimIndent()
            )
        ),
        MiniAppItem(
            id = "mini_pomodoro",
            title = "Focus Sprint Timer",
            subtitle = "Coding Pomodoro timer with session counter & neon ring",
            category = "Productivity",
            badge = "TIMER",
            files = mapOf(
                "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Focus Timer</title>
  <style>
    body { margin: 0; min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; background: #0a0d12; color: #f8fafc; font-family: system-ui, sans-serif; }
    .ring { width: 220px; height: 220px; border-radius: 50%; border: 6px solid #1e293b; display: flex; flex-direction: column; align-items: center; justify-content: center; box-shadow: 0 0 40px rgba(16,185,129,0.2); }
    .time { font-size: 46px; font-weight: 800; font-family: monospace; color: #34d399; }
    .sub { font-size: 12px; color: #94a3b8; letter-spacing: 1px; text-transform: uppercase; margin-top: 4px; }
    .btns { display: flex; gap: 10px; margin-top: 24px; }
    button { border: none; border-radius: 10px; padding: 12px 20px; font-weight: 700; cursor: pointer; }
    .primary { background: #10b981; color: #05130d; }
    .ghost { background: #1e293b; color: #e2e8f0; }
  </style>
</head>
<body>
  <div class="ring">
    <div class="time" id="t">25:00</div>
    <div class="sub" id="mode">CODING SPRINT</div>
  </div>
  <div class="btns">
    <button class="primary" id="toggle" onclick="toggle()">Start</button>
    <button class="ghost" onclick="reset()">Reset</button>
    <button class="ghost" onclick="switchMode()">Break</button>
  </div>
  <script>
    let sec = 25 * 60, timer = null, isBreak = false;
    function render() {
      const m = String(Math.floor(sec / 60)).padStart(2, '0');
      const s = String(sec % 60).padStart(2, '0');
      document.getElementById('t').textContent = m + ':' + s;
    }
    function toggle() {
      const btn = document.getElementById('toggle');
      if (timer) { clearInterval(timer); timer = null; btn.textContent = 'Resume'; return; }
      btn.textContent = 'Pause';
      timer = setInterval(() => { if (sec > 0) { sec--; render(); } else { clearInterval(timer); timer = null; console.log('Sprint complete!'); } }, 1000);
    }
    function reset() { clearInterval(timer); timer = null; sec = isBreak ? 5*60 : 25*60; document.getElementById('toggle').textContent = 'Start'; render(); }
    function switchMode() { isBreak = !isBreak; document.getElementById('mode').textContent = isBreak ? 'SHORT BREAK' : 'CODING SPRINT'; reset(); }
    render();
  </script>
</body>
</html>
                """.trimIndent()
            )
        ),
        MiniAppItem(
            id = "mini_api_tester",
            title = "HTTP / REST API Tester",
            subtitle = "Send live GET/POST requests and inspect JSON responses",
            category = "Network",
            badge = "HTTP",
            files = mapOf(
                "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>API Tester</title>
  <style>
    body { margin: 0; padding: 14px; background: #0a0d12; color: #e6edf3; font-family: system-ui, sans-serif; }
    .row { display: flex; gap: 8px; margin-bottom: 10px; }
    select, input, textarea { background: #11161f; color: #e6edf3; border: 1px solid #243044; border-radius: 8px; padding: 10px; font-family: monospace; font-size: 13px; }
    input { flex: 1; }
    button { background: #38bdf8; color: #05131f; border: none; border-radius: 8px; padding: 10px 16px; font-weight: 700; cursor: pointer; }
    pre { background: #0f141c; border: 1px solid #1e293b; border-radius: 10px; padding: 12px; overflow: auto; font-size: 12px; min-height: 200px; }
    #meta { font-size: 12px; color: #34d399; margin-bottom: 8px; }
  </style>
</head>
<body>
  <div class="row">
    <select id="method"><option>GET</option><option>POST</option></select>
    <input id="url" value="https://api.github.com/repos/santoshkurmi/antigem" />
    <button onclick="send()">Send</button>
  </div>
  <div id="meta">Tap Send to execute request</div>
  <pre id="res"></pre>
  <script>
    async function send() {
      const m = document.getElementById('method').value;
      const u = document.getElementById('url').value.trim();
      const meta = document.getElementById('meta');
      const resEl = document.getElementById('res');
      meta.textContent = 'Loading...';
      const t0 = performance.now();
      try {
        const r = await fetch(u, { method: m });
        const ms = Math.round(performance.now() - t0);
        const text = await r.text();
        meta.textContent = 'HTTP ' + r.status + ' • ' + ms + ' ms';
        try { resEl.textContent = JSON.stringify(JSON.parse(text), null, 2); }
        catch { resEl.textContent = text; }
        console.log('HTTP ' + r.status + ' from ' + u);
      } catch (e) {
        meta.textContent = 'Request failed: ' + e.message;
        resEl.textContent = String(e);
        console.error(e.message);
      }
    }
  </script>
</body>
</html>
                """.trimIndent()
            )
        ),
        MiniAppItem(
            id = "mini_neon_snake",
            title = "Neon Snake Arcade",
            subtitle = "Touch D-pad HTML5 Canvas arcade game built in pure JS",
            category = "Games",
            badge = "GAME",
            files = mapOf(
                "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Neon Snake</title>
  <style>
    body { margin: 0; background: #070a0f; color: #e2e8f0; display: flex; flex-direction: column; align-items: center; padding: 16px; font-family: monospace; }
    .hud { display: flex; justify-content: space-between; width: 300px; margin-bottom: 10px; font-size: 14px; color: #34d399; }
    canvas { background: #0f1622; border: 2px solid #1e293b; border-radius: 12px; }
    .pad { display: grid; grid-template-columns: repeat(3, 60px); gap: 8px; margin-top: 16px; }
    button { height: 52px; border-radius: 10px; border: 1px solid #243044; background: #131b29; color: #f8fafc; font-size: 20px; font-weight: 700; }
    button:active { background: #10b981; color: #05130d; }
  </style>
</head>
<body>
  <div class="hud"><span>NEON SNAKE</span><span id="score">SCORE: 0</span></div>
  <canvas id="c" width="300" height="300"></canvas>
  <div class="pad">
    <div></div><button onclick="dir(0,-1)">▲</button><div></div>
    <button onclick="dir(-1,0)">◀</button><button onclick="reset()">↻</button><button onclick="dir(1,0)">▶</button>
    <div></div><button onclick="dir(0,1)">▼</button><div></div>
  </div>
  <script>
    const ctx = document.getElementById('c').getContext('2d');
    const N = 15, S = 20;
    let snake, food, dx, dy, score;
    function reset() { snake = [{x:7,y:7}]; food = {x:11,y:7}; dx = 1; dy = 0; score = 0; updateScore(); }
    function dir(nx, ny) { if (nx === -dx && ny === -dy) return; dx = nx; dy = ny; }
    function updateScore() { document.getElementById('score').textContent = 'SCORE: ' + score; }
    function step() {
      const head = { x: (snake[0].x + dx + N) % N, y: (snake[0].y + dy + N) % N };
      if (snake.some(p => p.x === head.x && p.y === head.y)) { console.log('Game over! Score: ' + score); reset(); return; }
      snake.unshift(head);
      if (head.x === food.x && head.y === food.y) {
        score += 10; updateScore();
        food = { x: Math.floor(Math.random()*N), y: Math.floor(Math.random()*N) };
      } else snake.pop();
      ctx.fillStyle = '#0f1622'; ctx.fillRect(0, 0, 300, 300);
      ctx.fillStyle = '#f43f5e'; ctx.fillRect(food.x*S+3, food.y*S+3, S-6, S-6);
      snake.forEach((p, i) => { ctx.fillStyle = i === 0 ? '#34d399' : '#059669'; ctx.fillRect(p.x*S+2, p.y*S+2, S-4, S-4); });
    }
    reset();
    setInterval(step, 140);
  </script>
</body>
</html>
                """.trimIndent()
            )
        )
    )
}

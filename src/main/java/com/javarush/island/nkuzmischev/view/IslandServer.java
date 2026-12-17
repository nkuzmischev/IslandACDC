package com.javarush.island.nkuzmischev.view;

import com.javarush.island.nkuzmischev.island.Simulation;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public final class IslandServer {
    private static final String PAGE = """
            <!DOCTYPE html>
            <html lang="ru">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Остров животных</title>
            <style>
            :root { color-scheme: dark; }
            * { box-sizing: border-box; }
            html, body { height: 100%; }
            body {
              margin: 0;
              height: 100vh;
              overflow: hidden;
              display: grid;
              grid-template-columns: minmax(0, 1fr) 300px;
              background: #101610;
              color: #e7f5dc;
              font-family: "Segoe UI", sans-serif;
            }
            main { display: flex; flex-direction: column; min-width: 0; min-height: 0; }
            header {
              display: flex;
              flex-direction: column;
              align-items: flex-start;
              gap: 4px;
              padding: 16px 18px 8px;
            }
            h1 { margin: 0; font-size: 22px; font-weight: 650; letter-spacing: 0.02em; }
            #summary { color: #d6f5a8; font-size: 15px; }
            #stage { position: relative; flex: 1; min-height: 0; padding: 0 12px 12px; }
            canvas {
              width: 100%;
              height: 100%;
              display: block;
              border-radius: 16px;
              background: #0c140f;
              box-shadow: 0 12px 40px rgba(0, 0, 0, 0.35);
              cursor: grab;
              touch-action: none;
            }
            canvas.grabbing { cursor: grabbing; }
            #hint {
              position: absolute;
              left: 24px;
              bottom: 22px;
              font-size: 12px;
              color: #e7f5dc;
              background: rgba(10, 18, 12, 0.62);
              padding: 5px 10px;
              border-radius: 999px;
              pointer-events: none;
            }
            aside {
              background: #172117;
              border-left: 1px solid #2a3b2b;
              padding: 16px;
              overflow: auto;
            }
            .row { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0; }
            button, input[type="range"] { font: inherit; }
            button {
              border: 0;
              border-radius: 999px;
              padding: 8px 14px;
              background: #d6f5a8;
              color: #172117;
              cursor: pointer;
            }
            button.ghost { background: #2c4030; color: #e7f5dc; }
            button:disabled { opacity: 0.45; cursor: default; }
            label { display: block; font-size: 12px; color: #b7d7a4; margin-top: 8px; }
            #message {
              min-height: 1.2em;
              color: #f0d48a;
              font-size: 13px;
            }
            #hover {
              min-height: 4.5em;
              margin: 8px 0 12px;
              padding: 8px 10px;
              border-radius: 10px;
              background: #101910;
              color: #d5ecca;
              font-size: 13px;
              line-height: 1.45;
            }
            ul { list-style: none; padding: 0; margin: 0; }
            li {
              display: grid;
              grid-template-columns: 1fr auto;
              gap: 12px;
              padding: 5px 0;
              border-bottom: 1px solid #243628;
              font-size: 14px;
            }
            li b { font-variant-numeric: tabular-nums; color: #f4ffe8; }
            li.predator span:first-child { color: #ffd0b0; }
            @media (max-width: 980px) {
              body { grid-template-columns: 1fr; height: auto; overflow: auto; }
              aside { border-left: 0; border-top: 1px solid #2a3b2b; max-height: none; }
              #stage { height: 72vh; }
            }
            </style>
            </head>
            <body>
            <main>
              <header>
                <h1>Остров животных</h1>
                <div id="summary">Собираем остров…</div>
              </header>
              <div id="stage">
                <canvas id="island"></canvas>
                <div id="hint">Тяните карту · колесо приближает</div>
              </div>
            </main>
            <aside>
              <div id="message"></div>
              <div class="row">
                <button id="play" type="button">Пуск</button>
                <button id="step" class="ghost" type="button">Один день</button>
                <button id="reset" class="ghost" type="button">Сначала</button>
                <button id="closeup" class="ghost" type="button">Крупно</button>
                <button id="overview" class="ghost" type="button">Обзор</button>
              </div>
              <label for="speed">Длительность дня</label>
              <input id="speed" type="range" min="350" max="1600" value="900">
              <div id="hover">Наведите на клетку</div>
              <ul id="counts"></ul>
            </aside>
            <script>
            const canvas = document.getElementById('island');
            const ctx = canvas.getContext('2d');
            const summary = document.getElementById('summary');
            const message = document.getElementById('message');
            const counts = document.getElementById('counts');
            const hoverBox = document.getElementById('hover');
            const playButton = document.getElementById('play');
            const stepButton = document.getElementById('step');
            const resetButton = document.getElementById('reset');
            const speed = document.getElementById('speed');
            let state = null;
            let playing = false;
            let busy = false;
            let generation = 0;
            let transition = null;
            let speciesBySymbol = {};
            let hover = null;
            const TILE_W = 86;
            const TILE_H = 43;
            let cam = { x: 80, y: 70, zoom: 1 };
            let viewW = 1;
            let viewH = 1;
            let camReady = false;
            let dragging = false;
            let dragX = 0;
            let dragY = 0;

            function group(value) {
              const text = String(value);
              let out = '';
              for (let i = 0; i < text.length; i++) {
                if (i > 0 && (text.length - i) % 3 === 0) out += ' ';
                out += text.charAt(i);
              }
              return out;
            }

            function parseCensus(text) {
              const found = {};
              if (!text) return found;
              let i = 0;
              while (i < text.length) {
                const symbol = text.charAt(i);
                i += 1;
                let n = 0;
                let saw = false;
                while (i < text.length && text.charCodeAt(i) >= 48 && text.charCodeAt(i) <= 57) {
                  n = n * 10 + text.charCodeAt(i) - 48;
                  i += 1;
                  saw = true;
                }
                if (saw) found[symbol] = n;
              }
              return found;
            }

            let shownWater = 0;

            function grassColor(amount, max, elevation) {
              const k = Math.max(0, Math.min(1, amount / Math.max(1, max)));
              if (state.weather === 'drought') {
                if (elevation < 22) return 'rgb(196, 164, 92)';
                const r = Math.round(168 - k * 30);
                const g = Math.round(132 + k * 40);
                const b = Math.round(54);
                return 'rgb(' + r + ',' + g + ',' + b + ')';
              }
              if (elevation > 78) {
                const g = Math.round(118 + k * 30);
                return 'rgb(132, ' + g + ', 96)';
              }
              const r = Math.round(46 + k * 92);
              const g = Math.round(92 + k * 118);
              const b = Math.round(42 + k * 28);
              return 'rgb(' + r + ',' + g + ',' + b + ')';
            }

            function terrainLift(elevation) {
              return 14 + elevation * 0.95;
            }

            function standLift(elevation) {
              return terrainLift(elevation < shownWater ? shownWater : elevation);
            }

            function smooth(t) {
              return t * t * (3 - 2 * t);
            }

            function resize() {
              const stage = document.getElementById('stage');
              const dpr = window.devicePixelRatio || 1;
              viewW = Math.max(1, stage.clientWidth);
              viewH = Math.max(1, stage.clientHeight);
              canvas.width = Math.floor(viewW * dpr);
              canvas.height = Math.floor(viewH * dpr);
              ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
              if (state && !camReady) centerCamera();
            }

            function project(gx, gy, lift) {
              return {
                x: (gx - gy) * TILE_W * 0.5 * cam.zoom + cam.x,
                y: (gx + gy) * TILE_H * 0.5 * cam.zoom - lift * cam.zoom + cam.y
              };
            }

            function centerCamera() {
              if (!state) return;
              const gx = state.width / 2;
              const gy = state.height / 2;
              cam.zoom = 1;
              cam.x = viewW / 2 - (gx - gy) * TILE_W * 0.5;
              cam.y = viewH / 2 - (gx + gy) * TILE_H * 0.5 + 30;
              camReady = true;
            }

            function frameAll() {
              if (!state) return;
              const corners = [[0, 0], [state.width, 0], [0, state.height], [state.width, state.height]];
              let minX = 1e9;
              let maxX = -1e9;
              let minY = 1e9;
              let maxY = -1e9;
              for (const corner of corners) {
                const x = (corner[0] - corner[1]) * TILE_W * 0.5;
                const y = (corner[0] + corner[1]) * TILE_H * 0.5;
                if (x < minX) minX = x;
                if (x > maxX) maxX = x;
                if (y < minY) minY = y;
                if (y > maxY) maxY = y;
              }
              maxY += 48;
              const zoom = Math.min((viewW - 80) / (maxX - minX), (viewH - 80) / (maxY - minY));
              cam.zoom = Math.max(0.18, Math.min(2.4, zoom));
              cam.x = viewW / 2 - (minX + maxX) / 2 * cam.zoom;
              cam.y = viewH / 2 - (minY + maxY) / 2 * cam.zoom;
              camReady = true;
            }

            function rememberSpecies(next) {
              speciesBySymbol = {};
              for (const kind of next.species) speciesBySymbol[kind.symbol] = kind;
            }

            function dominant(found) {
              let best = null;
              let bestN = 0;
              let predator = null;
              let predatorN = 0;
              let total = 0;
              for (const symbol in found) {
                const n = found[symbol];
                total += n;
                const meta = speciesBySymbol[symbol];
                if (!meta) continue;
                if (meta.predator && n > predatorN) {
                  predator = meta;
                  predatorN = n;
                }
                if (n > bestN) {
                  best = meta;
                  bestN = n;
                }
              }
              return { meta: predator || best, total };
            }

            function drawIcon(icon, x, y, size, alpha) {
              ctx.save();
              ctx.globalAlpha = Math.max(0, Math.min(1, alpha));
              ctx.font = Math.floor(size) + 'px "Segoe UI Emoji", "Segoe UI Symbol", sans-serif';
              ctx.textAlign = 'center';
              ctx.textBaseline = 'middle';
              ctx.fillText(icon, x, y);
              ctx.restore();
            }

            function fillPoly(points, fill, stroke) {
              ctx.beginPath();
              ctx.moveTo(points[0].x, points[0].y);
              for (let i = 1; i < points.length; i++) ctx.lineTo(points[i].x, points[i].y);
              ctx.closePath();
              ctx.fillStyle = fill;
              ctx.fill();
              if (stroke) {
                ctx.strokeStyle = stroke;
                ctx.lineWidth = 1;
                ctx.stroke();
              }
            }

            function visible(gx, gy) {
              const point = project(gx, gy, 0);
              return point.x > -120 && point.y > -140 && point.x < viewW + 120 && point.y < viewH + 140;
            }

            function paintCells(plants, census, maxPlant, departures) {
              for (let y = 0; y < state.height; y++) {
                for (let x = 0; x < state.width; x++) {
                  if (!visible(x + 0.5, y + 0.5)) continue;
                  const index = x + y * state.width;
                  const elevation = state.elevation[index];
                  const land = terrainLift(elevation);
                  const flooded = elevation < shownWater;
                  const top = flooded ? terrainLift(shownWater) : land;
                  const groundA = project(x, y + 1, 0);
                  const groundB = project(x + 1, y + 1, 0);
                  const groundC = project(x + 1, y, 0);
                  const landA = project(x, y, land);
                  const landB = project(x + 1, y, land);
                  const landC = project(x + 1, y + 1, land);
                  const landD = project(x, y + 1, land);
                  const marked = hover && hover.x === x && hover.y === y;
                  fillPoly([groundA, landD, landC, groundB], '#5a3a22', null);
                  fillPoly([groundC, landB, landC, groundB], '#8a5a32', null);
                  if (!flooded) {
                    fillPoly([landA, landB, landC, landD], grassColor(plants[index], maxPlant, elevation), marked ? '#f6ffd8' : 'rgba(255,255,255,0.14)');
                  } else {
                    const waterA = project(x, y, top);
                    const waterB = project(x + 1, y, top);
                    const waterC = project(x + 1, y + 1, top);
                    const waterD = project(x, y + 1, top);
                    fillPoly([landD, waterD, waterC, landC], '#1d4f73', null);
                    fillPoly([landB, waterB, waterC, landC], '#2f78a8', null);
                    fillPoly([waterA, waterB, waterC, waterD], marked ? '#9fd8f2' : '#3c96c9', 'rgba(220,245,255,0.35)');
                  }
                  const found = parseCensus(census[index]);
                  const leaving = departures[x + ',' + y];
                  if (leaving) {
                    for (const symbol in leaving) {
                      found[symbol] = Math.max(0, (found[symbol] || 0) - leaving[symbol]);
                      if (found[symbol] === 0) delete found[symbol];
                    }
                  }
                  const info = dominant(found);
                  if (!info.meta) continue;
                  const bob = Math.sin(performance.now() / 260 + x * 0.6 + y) * 3;
                  const spot = project(x + 0.5, y + 0.5, top + 8 + bob);
                  const size = Math.max(18, 30 * cam.zoom);
                  drawIcon(info.meta.icon, spot.x, spot.y, size, 1);
                  if (info.total > 1) {
                    ctx.fillStyle = 'rgba(8, 18, 10, 0.82)';
                    ctx.beginPath();
                    ctx.arc(spot.x + size * 0.42, spot.y + size * 0.28, 8, 0, Math.PI * 2);
                    ctx.fill();
                    ctx.fillStyle = '#f3ffe8';
                    ctx.font = '11px sans-serif';
                    ctx.textAlign = 'center';
                    ctx.textBaseline = 'middle';
                    ctx.fillText(String(info.total), spot.x + size * 0.42, spot.y + size * 0.28);
                  }
                }
              }
            }

            function paintSky() {
              const sky = ctx.createLinearGradient(0, 0, 0, viewH);
              if (state.weather === 'drought') {
                sky.addColorStop(0, '#e0a85a');
                sky.addColorStop(1, '#6a4324');
              } else if (state.weather === 'flood') {
                sky.addColorStop(0, '#1c2c42');
                sky.addColorStop(1, '#142028');
              } else {
                sky.addColorStop(0, '#1a3044');
                sky.addColorStop(0.55, '#163024');
                sky.addColorStop(1, '#0c140f');
              }
              ctx.fillStyle = sky;
              ctx.fillRect(0, 0, viewW, viewH);
              if (state.weather !== 'flood') return;
              ctx.strokeStyle = 'rgba(190, 220, 235, 0.28)';
              ctx.lineWidth = 1;
              const shift = (performance.now() / 16) % 36;
              for (let i = -viewH; i < viewW + viewH; i += 26) {
                ctx.beginPath();
                ctx.moveTo(i + shift, 0);
                ctx.lineTo(i + shift - 28, viewH);
                ctx.stroke();
              }
            }

            function draw() {
              if (!state) return;
              paintSky();
              if (!transition) {
                shownWater = state.waterline || 0;
                paintCells(state.plants, state.census, state.plantMax, {});
                return;
              }
              const elapsed = performance.now() - transition.started;
              const t = Math.max(0, Math.min(1, elapsed / transition.duration));
              const moveT = smooth(Math.max(0, Math.min(1, t / 0.7)));
              const lifeT = smooth(Math.max(0, Math.min(1, (t - 0.55) / 0.45)));
              shownWater = (transition.from.waterline || 0) + ((transition.to.waterline || 0) - (transition.from.waterline || 0)) * t;
              const plants = transition.from.plants.map((value, index) => value + (transition.to.plants[index] - value) * t);
              const departures = {};
              for (const move of transition.to.moves) {
                const key = move.fromX + ',' + move.fromY;
                if (!departures[key]) departures[key] = {};
                departures[key][move.symbol] = (departures[key][move.symbol] || 0) + move.n;
              }
              paintCells(plants, transition.from.census, transition.to.plantMax, departures);
              const size = Math.max(18, 32 * cam.zoom);
              for (const move of transition.to.moves) {
                const meta = speciesBySymbol[move.symbol];
                if (!meta) continue;
                const gx = move.fromX + (move.toX - move.fromX) * moveT + 0.5;
                const gy = move.fromY + (move.toY - move.fromY) * moveT + 0.5;
                if (!visible(gx, gy)) continue;
                const hop = Math.sin(moveT * Math.PI) * 36;
                const index = Math.floor(gx) + Math.floor(gy) * state.width;
                const elevation = state.elevation[index] || 0;
                const lift = standLift(elevation) + 10 + hop;
                const spot = project(gx, gy, lift);
                drawIcon(meta.icon, spot.x, spot.y, size, 1);
              }
              for (const death of transition.to.died) {
                const meta = speciesBySymbol[death.symbol];
                if (!meta || !visible(death.x + 0.5, death.y + 0.5)) continue;
                const lift = standLift(state.elevation[death.x + death.y * state.width] || 0) + 12;
                const spot = project(death.x + 0.5, death.y + 0.5, lift);
                drawIcon(meta.icon, spot.x, spot.y, size * (1 - 0.45 * lifeT), 1 - lifeT);
              }
              for (const birth of transition.to.born) {
                const meta = speciesBySymbol[birth.symbol];
                if (!meta || lifeT <= 0 || !visible(birth.x + 0.5, birth.y + 0.5)) continue;
                const lift = standLift(state.elevation[birth.x + birth.y * state.width] || 0) + 16 + (1 - lifeT) * 18;
                const spot = project(birth.x + 0.5, birth.y + 0.5, lift);
                drawIcon(meta.icon, spot.x, spot.y, size * (0.45 + 0.55 * lifeT), lifeT);
              }
              if (t >= 1) transition = null;
            }

            function renderHud() {
              if (!state) return;
              summary.textContent = 'День ' + state.day + ' из ' + state.maxDay
                + ' · ' + (state.weatherName || 'Ясно')
                + ' · животных ' + group(state.animals)
                + ' · растений ' + group(state.plantTotal);
              message.textContent = state.message || '';
              playButton.disabled = state.stopped;
              stepButton.disabled = state.stopped || playing;
              counts.innerHTML = '';
              const plants = document.createElement('li');
              plants.innerHTML = '<span>🌿 Растения</span><b>' + group(state.plantTotal) + '</b>';
              counts.appendChild(plants);
              for (const kind of state.species) {
                const item = document.createElement('li');
                if (kind.predator) item.className = 'predator';
                item.innerHTML = '<span>' + kind.icon + ' ' + kind.name + '</span><b>' + group(kind.count) + '</b>';
                counts.appendChild(item);
              }
              showHover();
            }

            function showHover() {
              if (!state || !hover) {
                hoverBox.textContent = 'Наведите на клетку';
                return;
              }
              const index = hover.x + hover.y * state.width;
              const found = parseCensus(state.census[index]);
              let lines = 'Клетка ' + hover.x + ', ' + hover.y + ' · растения ' + state.plants[index];
              let any = false;
              for (const kind of state.species) {
                const n = found[kind.symbol] || 0;
                if (n <= 0) continue;
                any = true;
                lines += ' · ' + kind.icon + ' ' + kind.name + ' ' + n;
              }
              hoverBox.textContent = any ? lines : lines + ' · животных нет';
            }

            function loop() {
              draw();
              requestAnimationFrame(loop);
            }

            async function load(url, options) {
              const response = await fetch(url, options);
              if (!response.ok) throw new Error('Сервер острова не ответил');
              return response.json();
            }

            function apply(next) {
              rememberSpecies(next);
              state = next;
              resize();
              renderHud();
            }

            async function playStep() {
              const token = generation;
              const from = state;
              const to = await load('/api/step', { method: 'POST' });
              if (token !== generation) return;
              transition = { from, to, started: performance.now(), duration: Number(speed.value) };
              apply(to);
              await new Promise(resolve => setTimeout(resolve, Number(speed.value)));
              if (token !== generation) return;
              transition = null;
            }

            async function run() {
              if (playing || busy || !state || state.stopped) return;
              playing = true;
              busy = true;
              playButton.textContent = 'Пауза';
              stepButton.disabled = true;
              try {
                while (playing && state && !state.stopped) {
                  await playStep();
                }
              } catch (error) {
                message.textContent = error.message;
              } finally {
                playing = false;
                busy = false;
                playButton.textContent = 'Пуск';
                renderHud();
              }
            }

            playButton.addEventListener('click', () => {
              if (playing) {
                playing = false;
                return;
              }
              run();
            });
            stepButton.addEventListener('click', async () => {
              if (playing || busy || !state || state.stopped) return;
              busy = true;
              stepButton.disabled = true;
              try {
                await playStep();
              } catch (error) {
                message.textContent = error.message;
              } finally {
                busy = false;
                renderHud();
              }
            });
            resetButton.addEventListener('click', async () => {
              generation += 1;
              playing = false;
              transition = null;
              busy = true;
              try {
                apply(await load('/api/reset', { method: 'POST' }));
              } catch (error) {
                message.textContent = error.message;
              } finally {
                busy = false;
                playButton.textContent = 'Пуск';
                renderHud();
              }
            });
            function pointer(event) {
              const rect = canvas.getBoundingClientRect();
              return { x: event.clientX - rect.left, y: event.clientY - rect.top };
            }

            function cellAt(px, py) {
              if (!state) return null;
              const hw = TILE_W * 0.5 * cam.zoom;
              const hh = TILE_H * 0.5 * cam.zoom;
              const u = (px - cam.x) / hw;
              const v = (py - cam.y) / hh;
              const guessX = Math.floor((v + u) / 2);
              const guessY = Math.floor((v - u) / 2);
              for (let y = guessY - 1; y <= guessY + 1; y++) {
                for (let x = guessX - 1; x <= guessX + 1; x++) {
                  if (x < 0 || y < 0 || x >= state.width || y >= state.height) continue;
                  const lift = standLift(state.elevation[x + y * state.width] || 0);
                  const top = [project(x, y, lift), project(x + 1, y, lift), project(x + 1, y + 1, lift), project(x, y + 1, lift)];
                  let inside = false;
                  for (let i = 0, j = top.length - 1; i < top.length; j = i++) {
                    const crosses = (top[i].y > py) !== (top[j].y > py);
                    const side = (top[j].x - top[i].x) * (py - top[i].y) / (top[j].y - top[i].y + 0.00001) + top[i].x;
                    if (crosses && px < side) inside = !inside;
                  }
                  if (inside) return { x, y };
                }
              }
              return null;
            }

            canvas.addEventListener('mousedown', event => {
              dragging = true;
              dragX = event.clientX;
              dragY = event.clientY;
              canvas.classList.add('grabbing');
            });
            window.addEventListener('mouseup', () => {
              dragging = false;
              canvas.classList.remove('grabbing');
            });
            canvas.addEventListener('mousemove', event => {
              if (!state) return;
              if (dragging) {
                cam.x += event.clientX - dragX;
                cam.y += event.clientY - dragY;
                dragX = event.clientX;
                dragY = event.clientY;
                return;
              }
              const point = pointer(event);
              const cell = cellAt(point.x, point.y);
              if (!cell) hover = null;
              else if (!hover || hover.x !== cell.x || hover.y !== cell.y) hover = cell;
              showHover();
            });
            canvas.addEventListener('mouseleave', () => {
              if (!dragging) {
                hover = null;
                showHover();
              }
            });
            canvas.addEventListener('wheel', event => {
              event.preventDefault();
              const point = pointer(event);
              const worldX = (point.x - cam.x) / cam.zoom;
              const worldY = (point.y - cam.y) / cam.zoom;
              const next = Math.max(0.35, Math.min(2.6, cam.zoom * (event.deltaY > 0 ? 0.9 : 1.12)));
              cam.zoom = next;
              cam.x = point.x - worldX * next;
              cam.y = point.y - worldY * next;
            }, { passive: false });
            document.getElementById('closeup').addEventListener('click', centerCamera);
            document.getElementById('overview').addEventListener('click', frameAll);
            window.addEventListener('resize', () => { resize(); });
            window.addEventListener('keydown', event => {
              if (event.code !== 'Space') return;
              event.preventDefault();
              if (playing) {
                playing = false;
                return;
              }
              stepButton.click();
            });
            load('/api/state').then(apply).then(() => requestAnimationFrame(loop)).catch(error => {
              summary.textContent = error.message;
            });
            </script>
            </body>
            </html>
            """;

    private final Simulation simulation;
    private final HttpServer server;
    private final int port;

    public IslandServer(Simulation simulation) throws IOException {
        this.simulation = simulation;
        HttpServer created = null;
        int chosen = -1;
        for (int candidate = 8765; candidate < 8795; candidate++) {
            try {
                created = HttpServer.create(new InetSocketAddress("127.0.0.1", candidate), 0);
                chosen = candidate;
                break;
            } catch (IOException ignored) {
                created = null;
            }
        }
        if (created == null) {
            throw new IOException("Не удалось открыть порт для острова.");
        }
        this.server = created;
        this.port = chosen;
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newFixedThreadPool(4, task -> {
            Thread thread = new Thread(task, "island-http");
            thread.setDaemon(false);
            return thread;
        }));
    }

    public void start() {
        server.start();
    }

    public URI uri() {
        return URI.create("http://127.0.0.1:" + port + "/");
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        try {
            if ("/".equals(path) || "/index.html".equals(path)) {
                send(exchange, 200, "text/html; charset=utf-8", PAGE.getBytes(StandardCharsets.UTF_8));
                return;
            }
            if ("/api/state".equals(path) && "GET".equals(method)) {
                sendJson(exchange, simulation.stateJson());
                return;
            }
            if ("/api/step".equals(path) && "POST".equals(method)) {
                sendJson(exchange, simulation.stepJson());
                return;
            }
            if ("/api/reset".equals(path) && "POST".equals(method)) {
                sendJson(exchange, simulation.resetJson());
                return;
            }
            send(exchange, 404, "text/plain; charset=utf-8", "Не найдено".getBytes(StandardCharsets.UTF_8));
        } catch (RuntimeException exception) {
            byte[] body = String.valueOf(exception.getMessage()).getBytes(StandardCharsets.UTF_8);
            send(exchange, 500, "text/plain; charset=utf-8", body);
        }
    }

    private void sendJson(HttpExchange exchange, String json) throws IOException {
        send(exchange, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream stream = exchange.getResponseBody()) {
            stream.write(body);
        }
    }
}

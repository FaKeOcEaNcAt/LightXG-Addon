"use strict";

const count = document.querySelector("#count");
const wood = document.querySelector("#wood");
const mute = document.querySelector("#mute");
const reset = document.querySelector("#reset");
const saveKey = "wooden-fish-session";
let taps = 0;
let silent = false;
let audio;
let tone;
let lastSound = -Infinity;

try {
  const saved = JSON.parse(localStorage.getItem(saveKey) || "null");
  if (saved && Number.isSafeInteger(saved.taps) && saved.taps >= 0) taps = saved.taps;
  silent = saved?.silent === true;
} catch (_) {}

function update() {
  count.textContent = String(taps);
  mute.textContent = silent ? "已静音" : "声音开启";
  mute.setAttribute("aria-pressed", String(silent));
  try { localStorage.setItem(saveKey, JSON.stringify({ taps, silent })); } catch (_) {}
}

function play() {
  if (silent || performance.now() - lastSound < 38) return;
  lastSound = performance.now();
  try {
    const Audio = window.AudioContext || window.webkitAudioContext;
    if (!Audio) return;
    audio ||= new Audio();
    if (!tone) {
      const samples = Math.floor(audio.sampleRate * .16);
      tone = audio.createBuffer(1, samples, audio.sampleRate);
      const data = tone.getChannelData(0);
      for (let i = 0; i < samples; i++) {
        const t = i / audio.sampleRate;
        data[i] = Math.min(1, t * 1800) * (
          .56 * Math.sin(2 * Math.PI * 560 * t) * Math.exp(-40 * t) +
          .25 * Math.sin(2 * Math.PI * 1010 * t) * Math.exp(-68 * t) +
          .15 * (2 * Math.random() - 1) * Math.exp(-180 * t)
        );
      }
    }
    if (audio.state === "suspended") audio.resume().catch(() => {});
    const strike = audio.createBufferSource();
    strike.buffer = tone;
    strike.connect(audio.destination);
    strike.onended = () => strike.disconnect();
    strike.start();
  } catch (_) {}
}

wood.addEventListener("click", () => {
  if (taps < Number.MAX_SAFE_INTEGER) taps++;
  update();
  play();
});
mute.addEventListener("click", () => { silent = !silent; update(); });
reset.addEventListener("click", () => {
  if (taps > 0 && confirm("重置敲击计数？")) { taps = 0; update(); }
});
update();

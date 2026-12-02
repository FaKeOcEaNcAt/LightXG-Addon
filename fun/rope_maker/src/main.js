"use strict";

const byId = (id) => document.getElementById(id);
const canvas = byId("stage");
const context = canvas.getContext("2d");
const stage = canvas.parentElement;
const status = byId("status");
const strength = byId("strength");
const frequency = byId("frequency");
const sound = byId("sound");
const trigger = byId("trigger");
const tap = byId("tap");
const loops = [byId("slow"), byId("medium"), byId("fast")];
const gadget = new Image();
gadget.addEventListener("load", () => render(performance.now()));
gadget.src = "assets/pulse_gadget.webp";

let width = 0;
let height = 0;
let started = 0;
let live = false;
let holding = false;
let pointer = null;
let key = null;
let holdTimer = 0;
let tapTimer = 0;
let animation = 0;
let loop = null;
let isRepeating = false;

function resize() {
  const pixelRatio = Math.min(window.devicePixelRatio || 1, 2);
  width = canvas.clientWidth;
  height = canvas.clientHeight;
  canvas.width = Math.round(width * pixelRatio);
  canvas.height = Math.round(height * pixelRatio);
  context.setTransform(pixelRatio, 0, 0, pixelRatio, 0, 0);
  render(performance.now());
}

function render(now) {
  if (!width || !height) return;
  context.clearRect(0, 0, width, height);
  for (let y = 12; y < height; y += 21) {
    for (let x = 12; x < width; x += 21) {
      context.fillStyle = "#566d8980";
      context.fillRect(x, y, 1, 1);
    }
  }

  const elapsed = live ? now - started : 0;
  const power = Number(strength.value) / 100;
  const artHeight = height - 62;
  const artWidth = artHeight * 749 / 2098;
  const shake = live ? Math.sin(elapsed / 11) * (0.8 + power * 1.8) : 0;
  const left = (width - artWidth) / 2 + shake;
  const top = 19;
  context.lineWidth = 1;
  for (const radius of [artHeight * 0.38, artHeight * 0.42]) {
    context.strokeStyle = "#52759a61";
    context.beginPath();
    context.arc(width / 2, height / 2, radius, 0, Math.PI * 2);
    context.stroke();
  }
  if (gadget.complete && gadget.naturalWidth) {
    context.drawImage(gadget, left, top, artWidth, artHeight);
  }
  if (live) drawArc(left + artWidth * 0.25, left + artWidth * 0.75, top + artHeight * 0.049, elapsed, power);
  drawWave(elapsed, power);
}

function drawArc(left, right, y, elapsed, power) {
  const frame = Math.floor(elapsed / 40);
  const spread = 4 + power * 9;
  context.beginPath();
  context.moveTo(left, y);
  for (let i = 1; i < 9; i++) {
    const part = i / 9;
    const angle = part * Math.PI;
    const zigzag = Math.sin(frame * 1.21 + i * 2.33) * spread * 0.59;
    context.lineTo(left + (right - left) * part, y - Math.sin(angle) * spread + zigzag);
  }
  context.lineTo(right, y);
  context.lineCap = "round";
  context.lineJoin = "round";
  for (const [color, thickness] of [["#3978ff62", 9], ["#3eaaffc9", 4], ["#ecffff", 1.8]]) {
    context.strokeStyle = color;
    context.lineWidth = thickness;
    context.stroke();
  }
  for (let i = 0; i < 8; i++) {
    const age = (elapsed + i * 31) % 260 / 260;
    const angle = i * 2.24;
    const distance = (5 + age * 28) * (0.65 + power * 0.7);
    const origin = i % 2 === 0 ? left : right;
    context.fillStyle = `rgba(128, 234, 255, ${0.84 * (1 - age)})`;
    context.beginPath();
    context.arc(origin + Math.cos(angle) * distance, y + Math.sin(angle) * distance,
      1.5 - age, 0, Math.PI * 2);
    context.fill();
  }
}

function drawWave(elapsed, power) {
  const baseline = height - 25;
  context.fillStyle = "#0d141f";
  context.fillRect(15, baseline - 12, width - 30, 24);
  context.beginPath();
  for (let i = 0; i <= 120; i++) {
    const fraction = i / 120;
    const phase = (fraction * 3 - elapsed * Number(frequency.value) / 1000) * Math.PI * 2;
    const envelope = Math.pow(Math.max(Math.sin(phase), 0), 3);
    const x = 22 + (width - 44) * fraction;
    const y = baseline + Math.sin(phase * 6) * envelope * (live ? 5 + 4 * power : 2);
    if (i === 0) context.moveTo(x, y);
    else context.lineTo(x, y);
  }
  context.strokeStyle = live ? "#ffc267" : "#84a4c6";
  context.lineWidth = 1.25;
  context.stroke();
}

function play(audio) {
  if (sound.checked) audio.play().catch(() => {});
}

function stopAudio(audio) {
  if (!audio) return;
  audio.pause();
  audio.currentTime = 0;
}

function updateLoop() {
  if (!sound.checked) {
    stopAudio(loop);
    loop = null;
    return;
  }
  const rate = Number(frequency.value);
  const index = rate <= 4 ? 0 : rate <= 12 ? 1 : 2;
  const sample = loops[index];
  sample.playbackRate = rate / [2, 8, 20][index];
  sample.preservesPitch = false;
  if (loop === sample) return;
  stopAudio(tap);
  stopAudio(loop);
  loop = sample;
  play(loop);
}

function tick(now) {
  render(now);
  if (live) animation = requestAnimationFrame(tick);
}

function setLive(active) {
  live = active;
  status.textContent = live ? "放电中" : "待机";
  trigger.textContent = live ? "⚡ 放电中" : "⚡ 按下放电";
  stage.classList.toggle("active", live);
  trigger.classList.toggle("active", live);
  cancelAnimationFrame(animation);
  if (live) animation = requestAnimationFrame(tick);
  else render(performance.now());
}

function press() {
  if (holding) return;
  clearTimeout(tapTimer);
  stopAudio(tap);
  stopAudio(loop);
  loop = null;
  holding = true;
  isRepeating = false;
  started = performance.now();
  setLive(true);
  play(tap);
  holdTimer = setTimeout(() => {
    if (!holding) return;
    isRepeating = true;
    updateLoop();
  }, 145);
}

function release() {
  clearTimeout(holdTimer);
  holding = false;
  if (isRepeating) {
    finish();
  } else {
    tapTimer = setTimeout(finish, 170);
  }
}

function finish() {
  clearTimeout(holdTimer);
  clearTimeout(tapTimer);
  holding = false;
  isRepeating = false;
  stopAudio(tap);
  stopAudio(loop);
  loop = null;
  setLive(false);
}

function cancel() {
  pointer = null;
  key = null;
  finish();
}

trigger.addEventListener("pointerdown", (event) => {
  if (event.button !== 0 || !event.isPrimary || holding) return;
  pointer = event.pointerId;
  trigger.setPointerCapture(pointer);
  press();
});
trigger.addEventListener("pointerup", (event) => {
  if (event.pointerId !== pointer) return;
  pointer = null;
  release();
});
trigger.addEventListener("pointercancel", cancel);
trigger.addEventListener("lostpointercapture", (event) => {
  if (event.pointerId === pointer) cancel();
});
trigger.addEventListener("keydown", (event) => {
  if (event.key !== "Enter" && event.key !== " ") return;
  event.preventDefault();
  if (holding || event.repeat) return;
  key = event.key;
  press();
});
trigger.addEventListener("keyup", (event) => {
  if (event.key !== key) return;
  event.preventDefault();
  key = null;
  release();
});
trigger.addEventListener("click", (event) => {
  if (event.detail !== 0 || holding) return;
  press();
  release();
});

strength.addEventListener("input", () => {
  byId("strengthValue").value = strength.value + "%";
});
frequency.addEventListener("input", () => {
  byId("frequencyValue").value = frequency.value + " Hz";
  if (isRepeating) updateLoop();
});
sound.addEventListener("change", () => {
  if (!sound.checked) {
    stopAudio(tap);
    stopAudio(loop);
    loop = null;
  } else if (isRepeating) {
    updateLoop();
  }
});
window.addEventListener("blur", cancel);
window.addEventListener("pagehide", cancel);
document.addEventListener("visibilitychange", () => {
  if (document.hidden) cancel();
});

new ResizeObserver(resize).observe(canvas);
resize();

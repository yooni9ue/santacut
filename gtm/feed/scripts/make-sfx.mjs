// 효과음과 배경 비트를 코드로 합성해 public/sfx/*.wav로 쓴다.
// 외부 음원을 쓰지 않으므로 저작권·라이선스 문제가 없다(우리가 만든 소리).
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const SR = 44100;
const out = join(dirname(fileURLToPath(import.meta.url)), "..", "public", "sfx");
mkdirSync(out, { recursive: true });

// 재현 가능한 잡음(시드 고정)
let seed = 12345;
const rnd = () => {
  seed = (seed * 1664525 + 1013904223) >>> 0;
  return seed / 2 ** 32 - 0.5;
};

const writeWav = (name, samples) => {
  const n = samples.length;
  const buf = Buffer.alloc(44 + n * 2);
  buf.write("RIFF", 0);
  buf.writeUInt32LE(36 + n * 2, 4);
  buf.write("WAVEfmt ", 8);
  buf.writeUInt32LE(16, 16);
  buf.writeUInt16LE(1, 20);
  buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(SR, 24);
  buf.writeUInt32LE(SR * 2, 28);
  buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34);
  buf.write("data", 36);
  buf.writeUInt32LE(n * 2, 40);
  for (let i = 0; i < n; i++) {
    const v = Math.max(-1, Math.min(1, samples[i]));
    buf.writeInt16LE(Math.round(v * 32000), 44 + i * 2);
  }
  writeFileSync(join(out, `${name}.wav`), buf);
};

const make = (sec, fn) => {
  const a = new Float32Array(Math.round(SR * sec));
  for (let i = 0; i < a.length; i++) a[i] = fn(i / SR, i);
  return a;
};

// 도장 쾅: 낮은 사인 하강 + 150~400Hz 몸통 + 2~4kHz 딸깍(폰 스피커에서도 들리게)
const thud = () => {
  let ph = 0;
  let lp = 0;
  return make(0.45, (t) => {
    const f = 40 + 70 * Math.exp(-t * 18);
    ph += (2 * Math.PI * f) / SR;
    lp += (rnd() - lp) * 0.08;
    const sub = Math.sin(ph) * Math.exp(-t * 9) * 0.6;
    const body = (Math.sin(2 * Math.PI * 190 * t) * 0.7 + Math.sin(2 * Math.PI * 320 * t) * 0.4) * Math.exp(-t * 16);
    const click = Math.sin(2 * Math.PI * 3000 * t) * Math.exp(-t * 180) * 0.5 + rnd() * Math.exp(-t * 220) * 0.6;
    return (sub + body + click + lp * 2 * Math.exp(-t * 60)) * 0.9;
  });
};

// 휙: 잡음 + 움직이는 저역 통과
const whoosh = () => {
  let lp = 0;
  const len = 0.38;
  return make(len, (t) => {
    const x = t / len;
    const k = 0.02 + 0.25 * Math.sin(Math.PI * x);
    lp += (rnd() - lp) * k;
    return lp * 2.2 * Math.sin(Math.PI * x) ** 2;
  });
};

// 뽁: 짧은 상승 사인
const pop = () => {
  let ph = 0;
  return make(0.12, (t) => {
    ph += (2 * Math.PI * (380 + 5200 * t)) / SR;
    return Math.sin(ph) * Math.exp(-t * 35) * 0.8;
  });
};

// 카드 넘김: 두 번 짧은 마찰음
const flip = () => {
  let hp = 0;
  let prev = 0;
  return make(0.12, (t) => {
    const n = rnd();
    hp = 0.85 * (hp + n - prev);
    prev = n;
    const env = Math.exp(-((t - 0.01) ** 2) / 0.00003) + 0.7 * Math.exp(-((t - 0.06) ** 2) / 0.00004);
    return hp * env * 1.2;
  });
};

// 시계 똑딱
const tick = () => make(0.05, (t) => Math.sin(2 * Math.PI * 2200 * t) * Math.exp(-t * 120) * 0.6);

// 띵: 종소리
const ding = () =>
  make(1.2, (t) => {
    const e = Math.exp(-t * 4);
    return (Math.sin(2 * Math.PI * 1318.5 * t) + 0.5 * Math.sin(2 * Math.PI * 2637 * t) + 0.25 * Math.sin(2 * Math.PI * 3955.5 * t)) * e * 0.35;
  });

// 실패음: 내려가는 두 음(뿌-뿌)
const fail = () => {
  let ph = 0;
  return make(0.7, (t) => {
    const f = t < 0.3 ? 392 : 311;
    ph += (2 * Math.PI * f) / SR;
    const local = t < 0.3 ? t : t - 0.32;
    const env = local < 0 ? 0 : Math.exp(-local * 6) * Math.min(1, local * 80);
    return (Math.sign(Math.sin(ph)) * 0.25 + Math.sin(ph) * 0.4) * env * 0.6;
  });
};

// 두구두구: 스네어 잡음을 점점 빠르게 굴림(1.3초, 끝에 커짐)
const roll = () => {
  let hp = 0;
  let prev = 0;
  const len = 1.3;
  return make(len, (t) => {
    const rate = 14 + 16 * (t / len);
    const local = (t * rate) % 1 / rate;
    const n = rnd();
    hp = 0.7 * (hp + n - prev);
    prev = n;
    const body = Math.sin(2 * Math.PI * 210 * local) * Math.exp(-local * 60) * 0.35;
    return (hp * 0.9 + body) * Math.exp(-local * 45) * (0.45 + 0.55 * (t / len));
  });
};

// 숫자 올라가는 삑: 짧은 사각파 블립
const blip = () => {
  let ph = 0;
  return make(0.045, (t) => {
    ph += (2 * Math.PI * 1560) / SR;
    return (Math.sign(Math.sin(ph)) * 0.22 + Math.sin(ph) * 0.3) * Math.exp(-t * 70) * Math.min(1, t * 900);
  });
};

// 배경 비트: 120BPM(박당 15프레임 @30fps), 킥 + 하이햇 + 썰매 방울 + 원곡 없는 짧은 종 패턴
const bed = () => {
  const bpm = 120;
  const beat = 60 / bpm;
  const len = 32;
  const notes = [659.25, 783.99, 880, 783.99, 659.25, 587.33, 659.25, 0]; // 자체 패턴(8분음표)
  return make(len, (t) => {
    const b = t / beat;
    const inBeat = (b % 1) * beat;
    const kick =
      Math.sin(2 * Math.PI * (45 + 80 * Math.exp(-inBeat * 30)) * inBeat) * Math.exp(-inBeat * 10) * 0.45 +
      Math.sin(2 * Math.PI * 170 * inBeat) * Math.exp(-inBeat * 22) * 0.35 +
      Math.sin(2 * Math.PI * 2800 * inBeat) * Math.exp(-inBeat * 250) * 0.18;
    const half = ((b + 0.5) % 1) * beat;
    const hat = rnd() * Math.exp(-half * 70) * 0.18;
    const q = ((b * 4) % 1) * (beat / 4);
    const jingle = rnd() * Math.exp(-q * 45) * 0.07;
    const eighth = Math.floor(b * 2) % notes.length;
    const te = ((b * 2) % 1) * (beat / 2);
    const f = notes[eighth];
    const bell = f ? (Math.sin(2 * Math.PI * f * t) + 0.3 * Math.sin(4 * Math.PI * f * t)) * Math.exp(-te * 7) * 0.16 : 0;
    const fadeOut = Math.min(1, (len - t) * 2);
    return (kick + hat + jingle + bell) * fadeOut;
  });
};

const sounds = { thud, whoosh, pop, flip, tick, ding, fail, roll, blip, bed };
for (const [name, fn] of Object.entries(sounds)) writeWav(name, fn());
console.log(`sfx -> ${out}`);

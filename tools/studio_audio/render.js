// Rendu hors navigateur du « Studio Audio d'Armement V4 » (studio_v4.html) : on exécute sa partie synthèse telle quelle
// (sans l'interface) et on écrit les échantillons en float32 mono 44,1 kHz. Appelé par tools/generate_audio.py.
//     node render.js jobs.json dossier_de_sortie
'use strict';
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const html = fs.readFileSync(path.join(__dirname, 'studio_v4.html'), 'utf8');
const from = html.indexOf('const SR = 44100;');
const to = html.indexOf('// 7. MOTEUR WEB AUDIO');
if (from < 0 || to < 0) throw new Error('studio_v4.html : bloc de synthèse introuvable');
const core = html.slice(from, to) + `
;globalThis.studio = { state, WEAPONS_DB, createRng, makeBiquad, addTribologicalSteelSlide, addModalSteelHit,
  finalizePcmBuffer, synthesizeWeaponBoltPcm, synthesizeExtraFoleyPcm, synthesizeGunshotPcm, synthesizeOutdoorReleaseTailOnly };`;

const math = Object.create(Math);
const context = vm.createContext({ Math: math });
vm.runInContext(core, context);
const s = context.studio;
const SR = 44100;

/** Arme du studio retouchée pour une arme du mod : hauteur du métal et de la détonation. */
function weaponOf(job) {
  const base = s.WEAPONS_DB.find((w) => w.id === job.weapon);
  if (!base) throw new Error('profil inconnu : ' + job.weapon);
  const k = job.pitch || 1;
  const b = base.ballistics;
  return Object.assign({}, base, {
    bodyHz: base.bodyHz * k, striationHz: base.striationHz * k, alloyModes: base.alloyModes.map((f) => f * k),
    ballistics: Object.assign({}, b, { subStart: b.subStart * k, subEnd: b.subEnd * k, blastLo: b.blastLo * k, blastHi: b.blastHi * k, crackHz: b.crackHz * k })
  });
}

const at = (markers, ...labels) => markers.find((m) => labels.includes(m.label));
const cut = (pcm, a, b) => pcm.slice(Math.floor(a * SR), Math.min(pcm.length, Math.floor(b * SR)));
const blank = (sec) => new Float32Array(Math.ceil(sec * SR));
const done = (buf) => s.finalizePcmBuffer(buf, 115);

function render(job) {
  math.random = s.createRng(job.seed);
  const seed = job.seed;
  if (job.kind === 'shot') {
    s.state.env = 'dry';
    const shot = s.synthesizeGunshotPcm(weaponOf(job), { seed, includeTail: job.tail }).pcm;
    if (!job.roll) return shot;
    const roll = s.synthesizeOutdoorReleaseTailOnly();          // queue extérieure du studio, pour les tirs entendus de loin
    const out = new Float32Array(Math.max(shot.length, roll.length));
    out.set(shot);
    for (let i = 0; i < roll.length; i++) out[i] = Math.max(-0.99, Math.min(0.99, out[i] + roll[i] * job.roll));
    return out;
  }
  if (job.kind === 'bolt_pull') {                       // tirage : tout ce qui précède le retour en batterie
    const r = s.synthesizeWeaponBoltPcm(weaponOf(job), { seed });
    const back = at(r.markers, 'RETOUR RESSORT', 'HK SLAP !', '3. POUSSÉE ACIER');
    return back ? cut(r.pcm, 0, back.t) : r.pcm;
  }
  if (job.kind === 'bolt_release') {
    const w = weaponOf(job);
    if (w.kinematics === 'bolt_4step') {                // verrou : poussée puis rabattement
      const r = s.synthesizeWeaponBoltPcm(w, { seed });
      return cut(r.pcm, at(r.markers, '3. POUSSÉE ACIER').t - 0.004, r.pcm.length / SR);
    }
    return s.synthesizeWeaponBoltPcm(w, { seed, forceSlideRelease: true }).pcm;
  }
  if (job.kind === 'foley') {
    const r = s.synthesizeExtraFoleyPcm(job.item);
    return cut(r.pcm, job.a || 0, job.b || r.pcm.length / SR);
  }
  const rand = s.createRng(seed);
  const w = job.weapon ? weaponOf(job) : null;
  const hit = (buf, t, amp, body, damping) => s.addModalSteelHit(buf, t, { amp, bodyHz: w.bodyHz * body, modes: w.alloyModes, damping, rand });
  const slide = (buf, t, ms, a, b, amp, profile) => s.addTribologicalSteelSlide(buf, t, ms, profile || w, { xStart: a, xEnd: b, amp, rand });
  if (job.kind === 'click') { const b = blank(0.22); hit(b, 0.004, job.amp || 1, job.body || 1.4, job.damping || 165); return done(b); }
  if (job.kind === 'mag_out') { const b = blank(0.45); hit(b, 0.004, 0.6, 1.5, 165); slide(b, 0.02, 150, 0.9, 0.05, 0.9); hit(b, 0.19, 0.45, 1.1, 130); return done(b); }
  if (job.kind === 'insert') { const b = blank(0.4); slide(b, 0.004, 85, 0.2, 0.9, 0.8); hit(b, 0.092, 0.85, 1.1, 130); return done(b); }
  if (job.kind === 'cyl_open') { const b = blank(0.4); hit(b, 0.004, 0.55, 1.6, 165); slide(b, 0.02, 60, 0.3, 0.8, 0.55); hit(b, 0.09, 0.8, 0.95, 95); return done(b); }
  if (job.kind === 'cyl_close') { const b = blank(0.4); slide(b, 0.004, 90, 0.9, 0.2, 0.55); hit(b, 0.1, 1.2, 1.0, 100); hit(b, 0.116, 0.6, 1.5, 150); return done(b); }
  // ------------------------------------------------ lames : mêmes profils que les cartes « Lames » du studio
  const blade = job.blade === 'sword'
    ? { combMinMs: 0.35, combMaxMs: 1.42, combFb: 0.82, striationHz: 1380, fmDepth: 1.45, bodyHz: 620, springAmt: 0.10,
        alloyModes: [1180, 2140, 3480, 5190, 7280, 9450], modalQ: 22.0, damping: 24, ring: [1940, 4210], ms: 560, decay: 9.5 }
    : { combMinMs: 0.28, combMaxMs: 0.86, combFb: 0.76, striationHz: 1620, fmDepth: 1.55, bodyHz: 780, springAmt: 0.15,
        alloyModes: [1680, 2840, 4320, 6150, 8240, 10400], modalQ: 18.0, damping: 45, ring: [2840, 5920], ms: 310, decay: 16 };
  const k = job.pitch || 1;
  const p = Object.assign({}, blade, { bodyHz: blade.bodyHz * k, striationHz: blade.striationHz * k, alloyModes: blade.alloyModes.map((f) => f * k) });
  const ms = blade.ms * (job.length || 1);
  const ring = (buf, t, amp) => {
    for (let i = 0, n = Math.floor(SR * 0.48), j = Math.floor(t * SR); i < n && j + i < buf.length; i++) {
      const ts = i / SR;
      buf[j + i] += (Math.sin(2 * Math.PI * blade.ring[0] * k * ts) * 0.55 + Math.sin(2 * Math.PI * blade.ring[1] * k * ts) * 0.35) * Math.exp(-ts * blade.decay) * amp;
    }
  };
  if (job.kind === 'draw') { const b = blank(ms / 1000 + 0.55); slide(b, 0.03, ms, 0.0, 1.0, 1.05, p); ring(b, 0.03 + ms / 1000, 0.28); return done(b); }
  if (job.kind === 'sheath') {
    const b = blank(ms / 1000 + 0.3);
    slide(b, 0.01, ms * 0.85, 1.0, 0.0, 0.9, p);
    s.addModalSteelHit(b, 0.01 + ms * 0.85 / 1000, { amp: 0.8, bodyHz: p.bodyHz, modes: p.alloyModes, damping: 120, rand });
    return done(b);
  }
  throw new Error('type inconnu : ' + job.kind);
}

const jobs = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
jobs.forEach((job, i) => {
  const pcm = Float32Array.from(render(job));
  fs.writeFileSync(path.join(process.argv[3], i + '.f32'), Buffer.from(pcm.buffer));
});

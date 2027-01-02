// The app says hour, weather, speed and sound; this page only draws. See RoadView.java.
{
	const $ = i => document.getElementById(i), cv = $('cv'), g = cv.getContext('2d'), sky = $('sky'), old = $('old'), og = old.getContext('2d'), host = window.BorealHost || { ready() {}, failed() {} };
	const want = { land: 'coast', hour: 'day', air: 'clear', speed: 0, known: false, up: 0, side: 0, list: 0, busy: false, now: null, tone: null, dial: 'plain', tint: 'nane', bearing: 0, km: '', deg: '', words: null, paint: '', plate: '06 BOREAL' };
	let wide = 0, high = 0, pw = 1, ph, V = null, scene = '', turn = 0, cross = 0, last = 0, heardAt = 0, running = false, good = 0, raised = 0, step1 = location.search === '?low' ? 2 : 0, tried = 0, useless = 0, quick = -1, quickAt = 0, paceAt = 0, paces = [], making = 0, madeFor = 0, asked = 0, shown = false, drawn = 0, small = false, weak = false;
	// ?slow: for a test device without a graphics chip, a few small pictures a second and no giving up
	// ?low: it was too slow before, so it starts with the smallest scenery
	const patient = location.search === '?slow', low = location.search === '?low', times = [],
		// His wish: never blurred and never jerky. So a busy phone first draws twenty steady pictures a second in the place of thirty,
		// and the scenery is never made much smaller. [size of the scenery, pause between pictures]
		STEPS = [[1, 25.5], [.85, 25.5], [.85, 41], [.7, 41]];
	let spacing = 16, calledAt = 0, before = -1;
	// A screen that takes only thirty pictures a second can not show twenty of them evenly.
	const pause = () => patient ? 600 : spacing > 28 ? 25.5 : STEPS[step1][1], usual = () => pause() > 30 ? 50 : 33;
	S.app = true;
	const fail = e => { running = false; host.failed(String(e && e.message || e).slice(0, 200)); };

	const rest = () => new Promise(ok => running && V ? requestAnimationFrame(() => setTimeout(ok, 0)) : ok()), SLICE = 5;
	const made = async (now, me) => { const it = parts(...now); let r, a = performance.now(); while (!(r = it.next()).done) if (performance.now() - a > SLICE) { await rest(); if (me !== turn) return null; a = performance.now(); } return r.value; };
	// Without a road only the ground of the dial is needed; a road that was made before waits behind it.
	const NONE = { sunny: 0, E: lookOf('coast', 'day', 'clear') }, ready = n => DIAL.has(n) && DIAL.ready(n);
	// The sound in 24 steps; of music of other apps only the beat that we invent is known.
	const levels = t => S.heard || (S.guess ? Array.from({ length: 24 }, (_, i) => clamp(i < 4 ? S.bass : (.32 + .26 * Math.sin(t * 8.3 + i * 1.7) + .24 * Math.sin(t * 5.1 + i * .9)) * (1 - i / 36), 0, 1)) : null);
	const change = async () => {
		if (DIAL.has(want.dial)) { const n = want.dial; if (scene === n) return; scene = n; const me = ++turn; making = 0; try { await DIAL.load(n); } catch (e) { if (me === turn) { scene = ''; fail(e); } } return; }
		const now = [want.land, want.hour, want.air], key = [...now, want.paint, want.plate].join('|'); if (key === scene) return; scene = key; const me = ++turn;
		try { await load(...now); if (me !== turn) return; CAR.paint = want.paint; CAR.plate = want.plate; const keep = needs(...now);
			// The next scene is made while the road goes on: a little after each picture, never all at once.
			const t0 = performance.now(); making = 1; madeFor = 0; const next = await made(now, me); if (!next) return; if (V && running) await ph.prepare(next, rest); if (me !== turn) return;
			if (V) { old.width = cv.width; old.height = cv.height; if (shown) ph.draw(V, S, ox, oy); og.drawImage(sky, 0, 0, old.width, old.height); og.drawImage(cv, 0, 0); old.style.opacity = 1; cross = 1; }
			const first = !V; V = next; making = 0; if (!first && host.scene) host.scene(Math.round(performance.now() - t0), Math.round(madeFor)); ph.keep(keep); for (const k in PICS) if (!keep.includes(k)) delete PICS[k]; S.puffs = []; S.sprays = []; S.next = 1.6; if (first && !measure()) return fail('too slow'); if (running) tick();
		} catch (e) { if (V && me === turn) scene = ''; else if (!V) fail(e); }
	};
	// The canvas with the car, its plate and the gauge always stays sharp; only the scenery behind it gets smaller on a slow phone.
	const size = () => {
		const r = $('pic').getBoundingClientRect(); pw = r.width || 1; wide = Math.max(0, r.width - innerWidth) / 2; high = Math.max(0, r.bottom - innerHeight);
		const real = r.width * (devicePixelRatio || 1), w = patient ? Math.round(clamp(real, 640, 1280) * .36) : Math.round(clamp(real, 960, step1 > 1 ? 1280 : 1920)), s = Math.round(patient ? w * .85 : Math.max(640, w * .95 * STEPS[step1][0]));
		if (ph) ph.cut = patient ? null : [Math.max(0, -r.top) / (r.height || 1), high / (r.height || 1)];
		S.lite = patient || step1 > 0; if (cv.width !== w) { cv.width = w; cv.height = Math.round(w * 9 / 16); } if (sky.width !== s) { sky.width = s; sky.height = Math.round(s * 9 / 16); }
	};
	// Is it smooth? Judged by the middle one of 45 pictures. A smaller scenery that does not help is taken back:
	// then the car's screen itself is slow, and a blurred picture would be for nothing.
	const judge = real => {
		times.push(real); if (times.length < 45) return; const a = times.sort((x, y) => x - y)[22]; times.length = 0; if (useless > 0) useless--;
		if (tried) { const was = tried; tried = 0; if (a > was * .88) { step1 = step1 === 1 ? 2 : step1 - 1; useless = 40; size(); } }
		else if (want.busy && a <= usual() * 1.39) good = 0;
		else if (a > 220 && (step1 === STEPS.length - 1 || useless)) fail('too slow');
		else if (a > usual() * 1.39 && step1 < STEPS.length - 1 && !useless) { const p = pause(); step1++; tried = pause() === p ? a : 0; good = 0; size(); }
		else if (a < usual() * 1.09 && !low && step1 > 0 && raised < 5 && ++good > 9 + 6 * raised) { good = 0; raised++; step1--; size(); }
	};
	const frame = now => {
		if (!running) return; asked = requestAnimationFrame(frame); const D = ready(want.dial); if (calledAt && now - calledAt < 60) spacing += (now - calledAt - spacing) * .05; calledAt = now; if (!D && !V || now - last < pause()) return; // thirty pictures a second are enough
		// The camera of the phone is open: it takes most of the phone, so the steady step is taken at once and not after it jerked.
		if (!patient && !!want.busy !== before >= 0) { if (want.busy) { before = step1; step1 = Math.max(step1, 2); } else { step1 = Math.min(step1, before); before = -1; } tried = good = useless = times.length = 0; size(); }
		const real = now - last, dt = clamp(real / 1000, 0, .1); last = now;
		if (real < 4000) { paces.push(real); if (making) madeFor = Math.max(madeFor, real); }
		if (now - paceAt > 60000) { if (paceAt && paces.length > 60 && host.pace) { const a = paces.sort((x, y) => x - y); host.pace(Math.round(a[a.length >> 1]), Math.round(a[a.length - 1]), a.filter(v => v > 90).length, step1); } paceAt = now; paces = []; }
		if (D && !patient && real < 4000) { times.push(real); if (times.length > 44) { if (times.sort((a, b) => a - b)[22] > usual() * 1.39) weak = true; times.length = 0; } }
		if (!D && !patient && real < 4000) { judge(real); if (!running) return; }
		if (now - heardAt > 600) S.heard = null; S.known = want.known ? 1 : 0; S.left = (wide + want.side) / pw * W; S.low = high / pw * W; S.up += ((want.up + high) / pw * W - S.up) * Math.min(1, dt * 7);
		S.edge = wide / pw * W; S.beside = want.list ? (wide + want.list) / pw * W : 0; S.tall = innerHeight / pw * W; S.sung = !!(want.now && want.now.title); S.tint = TINTS[want.tint]; FACTS.km = want.km; FACTS.deg = want.deg; if (want.words) FACTS.words = want.words; S.own = want.tone; S.guess = !!(want.now && want.now.guess); S.dial = want.dial; S.bearing += (((want.bearing - S.bearing) % 360 + 540) % 360 - 180) * Math.min(1, dt * 2.5); step(dt, quick >= 0 && now - quickAt < 4000 ? quick : want.speed, !!want.now, D || !V ? NONE : V, want.speed); for (const c of TRAFFIC) { c.s -= c.v * dt; if (c.s - S.pos < -8 || c.s - S.pos > 420) c.s = S.pos + 250 + rnd(S.t, c.c) * 150; }
		g.setTransform(cv.width / W, 0, 0, cv.height / H, 0, 0); if (small !== D) { small = D; card.small(D); sky.style.visibility = D ? 'hidden' : ''; }
		if (D) { DIAL.draw(g, want.dial, dt, { v: quick >= 0 && now - quickAt < 4000 ? quick : want.speed, known: want.known, b: want.bearing, wall: clamp(real / 1000, 0, .5), bands: levels(now / 1000), c: S.tint || TINTS.nane, song: S.sung, fine: !patient && !weak }, S.edge, H - S.low - S.tall, W - 2 * S.edge, S.tall); g.fillStyle = '#000'; g.fillRect(0, 0, 2, 2); g.fillRect(W - 2, H - 2, 2, 2); cross = 0; old.style.opacity = 0; } else { draw(g, V); ph.draw(V, S, ox, oy); } card.move(); drawn++;
		// What is on the graphics chip need not be kept a second time.
		if (!D && !making && drawn % 90 === 0) for (const k in ph.tex) delete PICS[k];
		if (cross > 0) { cross = Math.max(0, cross - dt * 1.2); old.style.opacity = soft(0, 1, cross); if (!cross) old.width = old.height = 1; }
		if (!shown) { shown = true; $('box').classList.add('on'); host.ready(); }
	};
	// How strong is the phone? Two small pictures of different size: the way to the graphics chip and back takes the same time
	// for both and must not be counted as drawing (it once made a fast phone look slow and the picture blurred).
	const measure = () => {
		if (patient || low) return true;
		const one = new Uint8Array(4), shoot = (w, n) => { sky.width = w; sky.height = w * 9 / 16; let best = 1e9; for (let i = 0; i <= n; i++) { const a = performance.now(); ph.draw(V, S, 0, 0); ph.gl.readPixels(0, 0, 1, 1, ph.gl.RGBA, ph.gl.UNSIGNED_BYTE, one); if (i) best = Math.min(best, performance.now() - a); } return best; };
		draw(g, V); const a = shoot(160, 3); let whole = 1e9; if (a < 60) { const b = shoot(640, 2); step1 = 0; size(); whole = Math.max(0, b - a) / 216000 * sky.width * sky.height; }
		if (whole * STEPS[STEPS.length - 1] ** 2 > 120) return false; while (step1 < STEPS.length - 1 && whole * STEPS[step1] ** 2 > 28) step1++; size(); return true;
	};
	const tick = () => { cancelAnimationFrame(asked); times.length = tried = 0; last = performance.now() - 34; asked = requestAnimationFrame(frame); };

	window.borealRoad = {
		set(o) { Object.assign(want, o); change(); },
		// the newest speed, several times a second; set() brings the one of the last fix
		speed(v) { quick = v; quickAt = performance.now(); },
		// what plays: { title, by, from, cover, long, spot, tone: [colour, colour], guess: the sound itself is not heard }, or null
		now(o) { want.now = o; want.tone = o && o.tone || null; card.set(o); },
		// 24 values as two hexadecimal digits each
		bands(s) { const h = S.heard || new Float32Array(24); for (let i = 0; i < 24; i++) h[i] = parseInt(s.substr(i * 2, 2), 16) / 255; S.heard = h; heardAt = performance.now(); },
		// how many pictures were drawn: the app looks whether it still moves
		count() { return drawn; },
		run(on) { if (running === on) return; running = on; if (on && performance.now() - last > 20000) DIAL.again(); if (on) tick(); else cancelAnimationFrame(asked); }
	};
	try { ph = new Photo(sky); if (!ph.gl) throw new Error('no WebGL 2'); sky.addEventListener('webglcontextlost', () => fail('context lost')); addEventListener('resize', size); size(); for (let i = 0; i < 40; i++) step(1 / 30, 0, false, { sunny: 0, E: lookOf('coast', 'day', 'clear') }); } catch (e) { fail(e); }
	host.loaded && host.loaded();
}

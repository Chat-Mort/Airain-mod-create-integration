package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.gerbe;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : les ailes de lune, d'après l'aperçu validé par Liam le 1er janvier 2027. Une chrysalide de cristal éclate au premier vol ; à pleine vitesse
 * le corps devient une nuée de papillons derrière un croissant ; une éclipse le rend. Même repère que les ailes d'airain.
 */
public final class SceneVolEcho implements Scene {
	static final float TC = 1.5f, TX = 1.95f, TO = Vol.TO_L;
	@Override public float duree() { return 1e7f; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return e.vol == null ? 0 : Math.max(SceneVol.secousse(e.vol), e.vol.grand ? .2f * ex(e.vol.ts, TX, 5) : 0) * pres; }

	// ------------------------------------------------------------ une aile : membrane qui ondule, lumière par-dessus, cristaux sur le bord
	private static final float[] CRISTAL = {.5f, .4f, .8f}, CRISTAL_E = {.22f, .14f, .48f};
	private static void aile(Toile w, Matrix4f corps, int s, float o, float fr, float ry, float rz, float ph, float lu, float ca, int N) {
		if (o <= .01f) return; Vector3f n = V(0, 0, 0), v = V(0, 0, 0); Vector3f[][] p = new Vector3f[N + 1][N + 1];
		for (int k = 0; k < 2; k++) { boolean h = k == 0; float oy = h ? .75f : .08f, T = (h ? 5.4f : 4.9f) * o;
			Matrix4f m = new Matrix4f(corps).translate(s * .1f, 1.3f, -.28f).scale(s, 1, 1).translate(0, 0, h ? 0 : -.05f).rotateY(ry * (h ? 1 : .85f)).rotateZ(rz * (h ? 1 : .7f) - (h ? .5f * ca : -.25f * ca)).scale(T);
			for (int i = 0; i <= N; i++) for (int j = 0; j <= N; j++) { float x = i / (float) N - .016f, y = oy - j / (float) N, r = (float) Math.hypot(x, y); p[i][j] = m.transformPosition(x * (1 - .45f * fr * Math.abs(sin(y * 9))), y, .2f * r * r * sin(ph - r * 2.2f - k * .5f) + fr * .16f * sin(x * 19 + y * 13) * r + (h ? 0 : .1f * Math.max(0, -y - .5f) * sin(ph * 1.3f - y * 6)), V(0, 0, 0)); }
			m.transformDirection(n.set(0, 0, 1)).normalize(); if (w.oeil.sub(p[N / 2][N / 2], v).dot(n) < 0) n.negate();
			float e = .34f + .3f * lu, R = Math.min(1, .6f * lumiere(n, 0) + e), G = Math.min(1, .6f * lumiere(n, 1) + e), B = Math.min(1, .6f * lumiere(n, 2) + e), q = cl(.15f + .85f * lu);
			for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) for (int c = 0; c < 4; c++) { int a = i + (c == 1 || c == 2 ? 1 : 0), b = j + (c > 1 ? 1 : 0); Vector3f z = p[a][b]; w.s(h ? M.AILE_H : M.AILE_B, z.x, z.y, z.z, a / (float) N, b / (float) N, R, G, B, 1); w.s(h ? M.AILE_H_ECLAT : M.AILE_B_ECLAT, z.x, z.y, z.z, a / (float) N, b / (float) N, 1, 1, 1, q); }
			if (h) for (int i = 0; i < 6; i++) { float u = (i + 1) / 7f, x = 2 * (1 - u) * u * .26f + u * u * .94f, y = 2 * (1 - u) * u * .5f + u * u * .69f, t = (1 - fr) * .05f * (1.3f - u * .5f) / 2; if (t > .002f) SceneSceptreEcho.octaedre(w, new Matrix4f(m).translate(x - .01f, y, .01f).rotateZ(-.7f + u * .5f).scale(t * .5f, t * 1.9f, t * .5f), CRISTAL, CRISTAL_E); } }
	}

	// ------------------------------------------------------------ la nuée
	private record Papillon(float bx, float by, float bz, float lag, float a, float r, float w, float s, float f, float d) {}
	private static final Papillon[] NUEE = new Papillon[320]; private static final float[][] TONS = {{.62f, .89f, 1}, {.76f, .65f, 1}, {.93f, .96f, 1}, {.5f, .61f, 1}};
	private record Facette(float x, float y, float z, float vx, float vy, float vz, float a, float w, int j) {}
	private static final Facette[] COQUE = new Facette[48];
	static {
		Random R = new Random(41);
		for (int i = 0; i < 320; i++) { int c = i % 4; float x = c == 0 ? (R.nextFloat() - .5f) * .5f : c == 1 ? (R.nextFloat() - .5f) * .8f : (R.nextBoolean() ? -1 : 1) * (.6f + R.nextFloat() * 4.4f), y = c == 0 ? 1.4f + R.nextFloat() * .5f : c == 1 ? .1f + R.nextFloat() * 1.3f : .4f + R.nextFloat() * 3.2f;
			NUEE[i] = new Papillon(x, y, c < 2 ? 0 : -.3f, .02f + (float) Math.pow(R.nextFloat(), 1.5) * .6f, R.nextFloat() * TAU, .25f + R.nextFloat() * 1.7f, 2 + R.nextFloat() * 4, .34f + R.nextFloat() * .5f, 15 + R.nextFloat() * 11, R.nextFloat()); }
		for (int i = 0; i < 48; i++) { int j = i / 8; float a = (i % 8 + j % 2 * .5f) / 8 * TAU, y = -1.25f + j * .5f, r = rayon(y + 1.25f); Vector3f n = V(sin(a), y * .35f, cos(a)).normalize().mul(4 + R.nextFloat() * 5); COQUE[i] = new Facette(sin(a) * r, y + 1.25f, cos(a) * r, n.x, n.y + 2 + R.nextFloat() * 3, n.z, a, (R.nextFloat() - .5f) * 14, j); }
	}
	private static float rayon(float y) { return .95f * (float) Math.sqrt(Math.max(.05f, 1 - (float) Math.pow((y - 1.25f) / 1.58f, 2))); }
	private static final Vector3f[] C = {V(0, 0, 0), V(0, 0, 0), V(0, 0, 0), V(0, 0, 0)};
	/** Un papillon en (x, y, z), tourné vers le cap « ya », qui bat des ailes. */
	private static void papillon(Toile w, Matrix4f m, float x, float y, float z, float ya, float f, float s, float[] c) {
		if (s < .02f) return;
		for (int e = 0; e < 2; e++) { m.translation(x, y, z).rotateY(ya).rotateX(-PI / 2 + .5f).rotateY(e == 0 ? -f : f + PI).scale(s);
			for (int i = 0; i < 4; i++) { float u = i == 1 || i == 2 ? 1 : 0, v = i > 1 ? 1 : 0; m.transformPosition(u, .5f - v, 0, C[i]); w.s(M.PAPILLON, C[i].x, C[i].y, C[i].z, u, v, c[0], c[1], c[2], 1); } }
	}
	/** Le croissant de lune, debout dans le plan x, y de « m ». */
	static void lune(Toile w, Matrix4f m, float r, float ep, float cr, float cg, float cb) {
		int n = 26; Vector3f[] a = new Vector3f[4], b = new Vector3f[4];
		for (int i = 0; i <= n; i++) { float u = i / (float) n, x = L(.788f, TAU - .788f, u), y = L(1.04f, TAU - 1.04f, u); for (int j = 0; j < 4; j++) b[j] = m.transformPosition(j % 2 == 0 ? cos(x) * r : .29f * r + cos(y) * .822f * r, j % 2 == 0 ? sin(x) * r : sin(y) * .822f * r, j < 2 ? 0 : ep, V(0, 0, 0));
			if (i > 0) for (int[] f : new int[][] {{0, 1}, {2, 3}, {0, 2}, {1, 3}}) { float k = f[1] - f[0] == 1 ? 1 : .8f; for (Vector3f p : new Vector3f[] {a[f[0]], b[f[0]], b[f[1]], a[f[1]]}) w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, cr * k, cg * k, cb * k, 1); }
			System.arraycopy(b, 0, a, 0, 4); b = new Vector3f[4]; }
	}

	private static final Eclat[] ECLOT = gerbe(70, TX, 0, 1.3f, 0, 5, 5, .05f, .9f);
	@Override public void dessiner(Etat e, Toile w) {
		Vol v = e.vol; if (v == null) return; boolean moi = e.moi, g = v.grand, pose = v.tl >= 0; float ts = v.ts, t = v.maintenant; Matrix4f m = new Matrix4f();
		float fx = g ? ex(ts, TX, 2.6f) : 0, fo = ex(ts, TO, 2.5f) * (g ? 1 : .4f), fn = v.tb < 0 ? 0 : ex(v.tb, 0, 3) * (v.grandElan ? 1 : .4f), re = v.grandElan ? .55f : .25f, fr = v.tb < 0 && v.tf < 3 ? ex(v.tf, re, 2.6f) * (v.grandElan ? 1 : .3f) : 0;
		if (g && ts < TX + 1.2f) chrysalide(w, ts, moi, fx, m);
		// les ailes : froissées, gonflées, battantes, refermées
		float phase = (ts - TO) / Vol.PER_L, bt = SceneVol.bat(phase, .4f), eclo = g ? S(TX + .05f, TX + 1.15f, ts) : S(0, .32f, v.t), vs = S(TO, TO + .3f, ts) * (1 - v.pleine) * (1 - v.repos) * (pose ? .75f * (1 - S(0, .3f, v.tl)) : 1), cape = pose && v.grandePose ? S(.15f, .75f, v.tl) : 0, di = !pose ? 1 : v.grandePose ? 1 - S(1.3f, 1.8f, v.tl) : 1 - S(.05f, .4f, v.tl), arm = g ? S(3.2f, 3.5f, ts) * (1 - S(TO, TO + .15f, ts)) : 0;
		float rf = Math.max(v.tb >= 0 ? S(0, .12f, v.tb) : 0, v.nuee), froisse = g ? 1 - S(TX + .3f, TX + 1.3f, ts) : 1 - S(.05f, .4f, v.t);
		float o = eclo * (v.tb >= 0 ? 1 - S(.1f, .24f, v.tb) : 1 - v.nuee) * di * (1 + (g ? .1f * ex(ts, TX + .7f, 5) * sin((ts - TX) * 16) : 0)) * (1 - .2f * v.repos), ry = .25f - .7f * (1 - eclo) + .5f * arm + vs * (.05f + .62f * bt) - 1.25f * rf - (moi ? .95f : 1.5f) * cape - (moi ? .6f * vs : 0) + .95f * v.repos, rz = .1f * arm - .12f * vs * bt + .12f * cape;
		int N = w.oeil.lengthSquared() > 24 * 24 ? 7 : 14; float lu = cl((g ? S(TX + .6f, TX + 1.5f, ts) : S(.1f, .5f, v.t)) * (.75f + .25f * sin(t * 3)) + fo + .6f * fr);
		for (int s = -1; s < 2; s += 2) aile(w, v.corps, s, o, froisse, ry, rz, t * 3.4f, lu, cape, N);
		if (!moi) { Vector3f p = v.corps.transformPosition(0, 1.5f, -.9f, V(0, 0, 0)); halo(w, p.x, p.y, p.z, (8 + 12 * fx) * cl(eclo) * di, .56f, .66f, 1, (v.nuee < .5f ? .24f * (1 - .6f * v.repos) : 0) + .6f * fx); }
		if (fx > .02f) SceneVol.eclats(w, ECLOT, ts, .85f, .93f, 1);
		// chaque battement laisse un cercle qui s'efface, et la poussière de lune tombe
		for (Vol.Rond r : v.ronds) { float a = (t - r.ne()) / 1.3f; if (a <= 0 || a >= 1) continue; Vector3f p = v.vu(r.o()); cercle(w, 3 + r.i() % 4, aPlat(p.x, p.y - 1.6f * a, p.z, r.i() + t * .6f), .6f + 2.3f * out(a), 1, .85f * (1 - a)); }
		for (Vol.Grain q : v.grains) { float a = t - q.ne(); if (a <= 0 || a > q.vie()) continue; Vector3f p = v.vu(q.o()); p.add(q.v().x * a + .2f * sin(a * 4 + q.c() * 9), q.v().y * a, q.v().z * a); float k = (1 - a / q.vie()) * (.6f + .4f * sin(t * 17 + q.c() * 40)); if (k > .02f) seg(w, p, V(p.x, p.y + .07f, p.z), .035f, .035f, .75f, .8f, 1, k, k); }
		nuee(e, w, v, t, m); SceneVol.vent(w, v, v.pleine * .6f, .6f, .75f, 1);
		// le croissant qui mène la nuée
		float lm = v.tb >= 0 ? S(0, .3f, v.tb) : v.pleine; if (lm > .01f && v.tl < 0) { Vector3f p = v.chemin(moi ? -.45f : -.07f, V(0, 0, 0)).add(0, moi ? 5.2f : 1, 0); lune(w, m.translation(p.x, p.y, p.z).rotateY(v.lacet + PI / 2).translate(0, 0, -.12f).scale(lm), moi ? .55f : .9f, .25f, .89f, .93f, 1); if (!moi) halo(w, p.x, p.y, p.z, 6 * lm + 6 * fn, .62f, .71f, 1, .7f * lm); }
		// l'éclipse du premier retour, loin devant : elle ne cache pas le chemin
		if (v.eclipse != null) { float a = t - v.eclipseLe, k = S(0, .4f, a) * (1 - S(1.4f, 2.1f, a)); if (k > .01f) { Vector3f p = v.vu(v.eclipse); m.translation(p.x, p.y, p.z).rotateY(v.capEclipse + PI); disque(w, new Matrix4f(m), 3.2f * k); SceneVol.anneau(w, new Matrix4f(m).translate(0, 0, .05f), 3.9f * k, .92f, .95f, 1, 1); cercle(w, 0, new Matrix4f(m).translate(0, 0, -.1f).rotateZ(t * .4f), 5.5f * k, 1, .7f * k); halo(w, p.x - 4 * sin(v.capEclipse + PI), p.y, p.z - 4 * cos(v.capEclipse + PI), 15 * k + 10 * fr, .66f, .72f, 1, .8f * k); } }
		float f = Math.max(fn, fr); if (f > .03f) halo(w, 0, 1, 0, 12 * f, .87f, .91f, 1, f * (moi ? .22f : 1));
	}
	private static void disque(Toile w, Matrix4f m, float r) { Vector3f o = m.transformPosition(0, 0, 0, V(0, 0, 0)), p = V(0, 0, 0), q = V(0, 0, 0); m.transformPosition(r, 0, 0, p); for (int i = 1; i <= 40; i++) { float a = i / 40f * TAU; m.transformPosition(cos(a) * r, sin(a) * r, 0, q); for (Vector3f z : new Vector3f[] {o, p, q, q}) w.s(M.VOXEL, z.x, z.y, z.z, 0, 0, .02f, .016f, .06f, 1); p.set(q); } }

	/** Les fils de runes montent et s'enroulent, le cristal durcit, bat comme un cœur, puis éclate. */
	private static void chrysalide(Toile w, float ts, boolean moi, float fx, Matrix4f m) {
		float kf = S(.2f, 1.5f, ts), af = 1 - S(TX - .1f, TX + .05f, ts); Vector3f p = V(0, 0, 0), q = V(0, 0, 0);
		if (af > .01f && !moi) for (int i = 0; i < 10; i++) { float[] c = i % 2 == 1 ? new float[] {.5f, .8f, 1} : new float[] {.75f, .55f, 1}; for (int j = 0; j <= 34 * kf; j++) { float u = j / 34f, a = i / 10f * TAU + u * 7 * (i % 2 == 1 ? 1 : -1) + ts * .6f, y = u * 2.7f, r = L(2.3f, rayon(y) + .06f, S(0, .3f, u + kf * .6f)), h = (j > 34 * kf - 3 ? 1 : .45f) * af; q.set(sin(a) * r, y, cos(a) * r); if (j > 0) seg(w, p, q, .035f, .035f, c[0], c[1], c[2], h, h); p.set(q); } }
		if (ts < .6f || moi && ts < TX) return; float pu = ts < TX ? S(TC, TC + .1f, ts) * (float) Math.pow(Math.max(0, sin((ts - TC) * 14)), 3) : 0, a = ts - TX; float[] c = {.26f, .2f, .55f}, em = {.1f + .7f * pu + .45f * fx, .07f + .6f * pu + .45f * fx, .32f + pu + .7f * fx};
		for (int i = 0; i < 48; i++) { Facette f = COQUE[i];
			if (a <= 0) { float n = .65f + f.j * .12f + hs(i) * .15f, s = ts > n ? back((ts - n) / .3f) : 0; if (s < .02f) continue; m.translation(f.x * (1 + .07f * pu), f.y, f.z * (1 + .07f * pu)).rotateY(f.a).rotateZ(i % 2 == 1 ? .25f : -.25f).scale((.62f * (float) Math.hypot(f.x, f.z) + .12f) * s / 2, .43f * s, .1f * s); }
			else { float k = (1 - exp(-2.5f * a)) / 2.5f, z = (.01f + .55f * (1 - cl(a / 1.1f))) / 2; m.translation(f.x + f.vx * k, f.y + f.vy * k - 3.5f * a * a, f.z + f.vz * k).rotateX(f.w * a).rotateY(f.a).rotateZ(f.w * a * .6f).scale(z * .55f, z * .85f, z * .2f); }
			SceneSceptreEcho.octaedre(w, m, c, em); }
	}

	/** La nuée quitte le corps, suit son chemin, puis le redessine ; à l'atterrissage, les ailes repartent vers le ciel. */
	private static void nuee(Etat e, Toile w, Vol v, float t, Matrix4f m) {
		boolean moi = e.moi; Vector3f a = V(0, 0, 0), b = V(0, 0, 0); float ya = v.lacet; int pas = w.oeil.lengthSquared() > 40 * 40 ? 2 : 1;
		if (v.essaim != null) { Vector3f o = v.vu(v.essaim); float u0 = t - v.essaimLe, c = cos(v.capEssaim * -PI / 180), s = sin(v.capEssaim * -PI / 180); int n = v.grandePose ? 1 : 3; if (u0 < 2.6f) for (int i = 0; i < 320; i += n * pas) { Papillon p = NUEE[i]; float x = u0 * (n == 1 ? 1 : 1.7f) - p.d * .45f; if (x < -.05f || x > 2) continue; x = Math.max(0, x); float q = x * x, X = p.bx * (.6f + .25f * x) + sin(p.a + x * 3) * (.3f + x * .8f), Z = (p.bz < 0 ? .9f - .18f * Math.abs(p.bx) : 0) + cos(p.a + x * 2.5f) * (.3f + x * .8f) - 3 * x;
				a.set(o.x + X * c + Z * s, o.y + p.by * .8f + .3f + 3.2f * x + 1.6f * q, o.z - X * s + Z * c); papillon(w, m, a.x, a.y, a.z, v.capEssaim * -PI / 180 + PI + sin(p.a), .25f + .95f * Math.abs(sin(t * p.f + p.a)), p.s * (1 - S(1.3f, 2, x)) * (p.bz < 0 ? .9f : .55f) * (moi ? S(1.3f, 3.6f, a.distance(w.oeil)) : 1), TONS[i % 4]); } }
		boolean vole = v.tb >= 0; if (v.tl >= 0 || !vole && v.tf > 1) return;
		float long_ = v.grandElan ? 1 : .55f, plein = vole ? S(0, .12f, v.tb) : 1 - S(.65f * long_, 1.05f * long_, v.tf); if (plein < .01f) return; float vx = v.vitesse.x, vy = v.vitesse.y, vz = v.vitesse.z, vv = v.vitesse.length();
		for (int i = 0; i < 320; i += pas) { Papillon p = NUEE[i]; float k = vole ? 1 - S(-.05f + p.d * .1f, .3f + p.d * .25f, v.tb) : S(p.d * .35f * long_, (.45f + p.d * .2f) * long_, v.tf), il = (p.lag - (moi ? .22f : 0)) * (1 - k); if (vole) il = Math.min(il, v.tb); v.chemin(il, a); float pr = moi ? 1.9f + .9f * p.r : p.r, ox = cos(p.a + t * p.w) * pr, oy = sin(p.a + t * p.w) * pr;      // par ses propres yeux : un tunnel, le centre de la vue reste libre
			a.add(ox * cos(ya), 1 + oy, -ox * sin(ya)); if (k > 0) a.lerp(v.corps.transformPosition(p.bx, p.by, p.bz, b), k); float s = p.s * plein * (moi ? S(1.3f, 3.6f, a.distance(w.oeil)) : 1); papillon(w, m, a.x, a.y, a.z, vv < 1 ? p.a : (float) Math.atan2(vx - oy * p.w * cos(ya), vz), .25f + .95f * Math.abs(sin(t * p.f + p.a)), s, TONS[i % 4]); }
		// les sept rubans de la nuée
		float il = vole ? Math.min(1.15f, v.tb) : 1.15f, fin = moi && vole ? -.22f * S(0, .4f, v.tb) : 0, al = .75f * (vole ? 1 : 1 - S(0, .35f, v.tf)); if (al < .02f || il < .03f) return;
		for (int i = 0; i < 7; i++) { float[] c = i % 2 == 1 ? new float[] {.45f, .75f, 1} : new float[] {.7f, .5f, 1}; for (int j = 0; j <= 30; j++) { float k = j / 30f, x = L(il, fin, k), an = i / 7f * TAU + (t - x) * 3.2f, o = (.5f + .16f * i) * (moi ? 2.4f : 1); v.chemin(x, b).add(cos(an) * o * cos(ya), 1 + sin(an) * o, -cos(an) * o * sin(ya)); if (j > 0) seg(w, a, b, .055f * (k - 1 / 30f), .055f * k, c[0], c[1], c[2], al * (k - 1 / 30f), al * k); a.set(b); } }
	}
}

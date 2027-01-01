package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneCapitale.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la capitale arcanique, d'après l'aperçu validé par Liam le 1er janvier 2027. Une cité n'existe que dans le reflet de l'eau noire ; la lune
 * se lève, des fils s'accrochent à elle, et la surface tourne comme une page : la cité passe au-dessus des têtes et se pose à l'endroit.
 * Même repère que SceneCapitale.
 */
public final class SceneCapitaleEcho implements Scene {
	public static final float D = 16.4f, TF = 1.4f, TL = 4.5f, TR0 = 7.05f, TE = 9.45f, TB = 11.35f, TK = 12.7f, TO = 13.7f, FIN = 14.95f;
	public static float cercle(int i) { return TL + .5f + i * .24f; }
	public static float veilleur(int i) { return 9.85f + i * .13f; }

	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .96f * S(1.45f, 1.75f, t) * (1 - S(1.85f, 2.3f, t)) + .9f * S(14.7f, 14.94f, t) * (1 - S(15, 15.5f, t)); }
	@Override public float champ(float t) { return .16f * S(1.8f, 2.6f, t) * (1 - S(14.2f, 14.9f, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {TF, .08f, 8}, new float[] {TE, .7f, 3.4f}, new float[] {TK, .55f, 3.6f}, new float[] {TO + .3f, .15f, 5}) + .09f * S(TR0, 7.6f, t) * (1 - S(9.2f, TE, t)); }
	private static final float[] H = {.027f, .024f, .1f}, B = {.11f, .086f, .267f};
	@Override public Ciel ciel(float t) { float v = vide(Scene.CAPITALE_ECHO, t); return new Ciel(v, H, B, 1, 0, .9f * v, NUL); }

	/** Une luciole : d'où elle part, quand, à quelle allure, son balancement, sa couleur. */
	private record Luciole(float x, float y, float z, float d, float o, float v, boolean bleue) {}
	private static final Luciole[] LUC = new Luciole[420]; private static final float[][] GOU = new float[260][4], ETOILES = new float[200][4]; private static final Eclat[] ETI;
	static {
		Random r = new Random(37); for (int i = 0; i < LUC.length; i++) { float a = r.nextFloat() * TAU, d = 10 + r.nextFloat() * 17; LUC[i] = new Luciole(sin(a) * d, r.nextFloat() * 12, CC + cos(a) * d, r.nextFloat() * .7f, r.nextFloat() * 6, 3 + r.nextFloat() * 6, i % 3 == 0); }
		for (float[] g : GOU) { g[0] = r.nextFloat() * TAU; g[1] = 9.5f + r.nextFloat() * 18.5f; g[2] = r.nextFloat(); g[3] = r.nextFloat(); }
		for (float[] g : ETOILES) { g[0] = r.nextFloat() * TAU; g[1] = .05f + r.nextFloat() * 1.3f; g[2] = .2f + r.nextFloat() * .3f; g[3] = .15f + r.nextFloat() * .25f; }
		ETI = joindre(List.of(gerbe(50, TF, 0, .9f, CC, 4, 5, .035f, .6f), gerbe(260, TE, 0, .3f, CC, 26, 10, .08f, 1.1f), gerbe(220, TK, 0, 16.5f, CC, 14, 9, .07f, 1.2f)));
	}
	private static final float[] MAUVE = {.725f, .66f, 1}, PEAU = {.604f, .565f, .847f}, CYAN = {.56f, .91f, 1}, VIOLET = {.63f, .48f, 1};

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, ff = ex(t, TF, 4), fe = ex(t, TE, 2.4f), fk = ex(t, TK, 2.2f); boolean vide = t > 1.74f && t < FIN; Jour j = new Jour(MAUVE, .55f + 1.6f * fk + 1.4f * fe + 1.1f * ff, .5f, 28, CC - 8);
		goutte(e, w, t);
		float kr = S(0, 1, (t - TR0) / (TE - TR0)), kp = kr * kr * (3 - 2 * kr) * .35f + kr * .65f; Matrix4f page = new Matrix4f().translate(0, 0, CC).rotateX(PI * (1 - kp)).translate(0, 0, -CC);
		if (vide) { lune(w, t, fk); cite(w, t, page, j, fe, fk); fils(e, w, t, page, kp); veilleurs(w, t, j, fk); sacre(w, t, j, fk); }
		if (fk > .02f) { float h = haut(t), o = .3f + out((t - TK) / .3f); colonne(w, h, o, 2, 2.8f, 70, -t, .65f, .545f, 1, fk * .5f); colonne(w, h, o, .7f, .9f, 70, -t, .93f, .94f, 1, fk * .8f); }
		float k2 = Math.max(fk, .8f * fe); if (k2 > .02f) halo(w, 0, fk > fe ? haut(t) + 1 : 2, CC, (fk > fe ? 30 : 44) * k2, .84f, .78f, 1, k2 * .9f); if (ff > .02f) halo(w, 0, 1, CC - .8f, 4.5f * ff, .6f, .49f, 1, ff);
		frontiere(w, t, TO + .3f, 1.3f, 7, e.force, .65f, .545f, 1);
		for (Luciole l : LUC) { float a = t - TO - .35f - l.d; if (a <= 0 || t > D - .2f) continue; float q = S(0, .25f, a) * (1 - S(1.1f, 2, a)); if (q < .01f) continue; float x = l.x + sin(l.o + a * 3) * 1.2f, y = l.y + a * l.v, z = l.z + cos(l.o + a * 2.6f) * 1.2f, r = l.bleue ? .5f : .7f, g = l.bleue ? .9f : .55f;
			seg(w, V(x, y, z), V(x, y - .1f, z), .1f, .1f, 1, 1, 1, q, q); seg(w, V(x, y + .22f, z), V(x, y - .22f, z), .24f, .24f, r, g, 1, q * .45f, q * .45f); }
		if (t > 14.9f) { float a = S(FIN, 15.4f, t) * (1 - S(15.8f, D, t)); for (int i = 0; i < 60; i++) { float k = i / 60f * TAU; trait(w, V(sin(k) * 16, .1f, CC + cos(k) * 16), V(sin(k) * 16, 1 + .5f * sin(i * 2 + t * 4), CC + cos(k) * 16), .14f, .02f, .7f, .5f, 1, a, .6f, .8f, 1, 0); } }
		float[][] on = {{TF, 12}, {TF + .16f, 8}, {TE, 46}, {TE + .14f, 30}, {TK, 40}, {TO + .3f, 70}, {TO + .45f, 52}, {TO + .6f, 36}}; for (float[] o : on) onde(e, w, t, o[0], 0, CC, o[1], 1.25f, .62f, .55f, 1);
		eclats(e, w, ETI, t, .9f, .95f, 1, .5f, .3f, 1, .05f);
	}

	/** Le bloc d'écho s'élève, fond en une goutte et traverse l'étendard ; une dernière goutte tombera à la fin. */
	private static void goutte(Etat e, Toile w, float t) {
		float k = S(.4f, .95f, t), gk = cl((t - 1.08f) / (TF - 1.08f)); Vector3f p = main(e).lerp(V(0, 3.5f, CC), k); p.y += .3f * sin(k * PI);
		if (t < 1.12f) { float s = L(.3f, .62f, S(.4f, .9f, t)) * (1 - S(.92f, 1.12f, t) * .95f); Matrix4f m = new Matrix4f().translate(p).rotateX(t * 3).rotateY(t * 5).scale(s);
			w.cube(e.terres.length > 0 ? M.BLOC : M.VOXEL, m, false, e.terres.length > 0 ? e.terres[0].bloc() : null, (f, n, c) -> { float b = e.terres.length > 0 ? 1 : .4f; c[0] = Math.min(1, b * lumiere(n, 0) + .23f); c[1] = Math.min(1, b * lumiere(n, 1) + .165f); c[2] = Math.min(1, lumiere(n, 2) + .4f); c[3] = 1; }); }
		boolean fin = t > TO - .5f && t < TO + .3f, debut = t > 1 && t < TF; if (debut || fin) { float q = cl((t - TO + .5f) / .8f); if (debut) p.set(0, L(3.5f, .9f, gk * gk), CC); else p.set(0, L(26, 0, q * q), CC - 1.4f); float s = .2f * (debut ? 1 : 3), y = s * (debut ? 1 + 1.5f * gk : 2.5f);
			tourner(w, M.VOXEL, new Matrix4f().translate(p).rotateX(-PI / 2), 12, NUL, new float[] {.85f, .8f, 1}, 0, -y, s * .7f, -y * .7f, s, 0, s * .6f, y * .6f, 0, y); }
		if (t < 1.12f || debut || fin) halo(w, p.x, p.y, p.z, t < TF ? 1.8f + 1.5f * S(.9f, 1.1f, t) : 6, .66f, .545f, 1, t < 1 ? .8f * pres(e, w, p) : 1);
	}

	// ------------------------------------------------------------ la cité, d'abord seulement dans l'eau
	private static void cite(Toile w, float t, Matrix4f page, Jour j, float fe, float fk) {
		float vis = S(2, 3.3f, t) * (1 - S(14, 14.8f, t)); if (vis < .01f) return; Eau eau = new Eau(t, .9f * S(TR0, 7.3f, t) * (1 - S(TE, TE + .6f, t)) + .15f);
		lot(w, t, page, j, fe, fk, vis, Math.max(.16f, S(TR0 - .1f, TR0 + .7f, t)), eau);
		// la page vient de se poser, encore couverte d'eau : elle brille en bleu puis sèche
		float mo = t < TE - .06f ? 0 : (.9f * (1 - S(TE, TE + .6f, t)) + .15f) * .7f * vis; if (mo > .01f) for (int i = 0; i < 48; i++) for (int q = 0; q < 4; q++) { float an = (i + (q == 1 || q == 2 ? 1 : 0)) / 48f * TAU, ra = q < 2 ? 0 : 31.4f; w.s(M.LUM, sin(an) * ra, .14f, CC + cos(an) * ra, 0, 0, .45f * mo, .75f * mo, mo, 1); }
		float re = S(TE - .25f, TE + .35f, t) * vis * .85f; if (re > .01f && w.oeil.y > 0) lot(w, t, new Matrix4f().scale(1, -1, 1), j, fe, fk, re, 1, eau);
	}
	private static void lot(Toile w, float t, Matrix4f m, Jour j, float fe, float fk, float op, float disque, Eau eau) {
		float[] em = {.11f + .3f * fk + .2f * fe, .085f + .22f * fk + .15f * fe, .2f + .45f * fk + .3f * fe}; Bouge fl = (p, o) -> { if (p.f > 0) o[0] = .35f * sin(t * 1.3f + (float) (p.a * 5 + p.r)) * (float) p.f; }; float t2 = S(2.1f, 4.2f, t);
		TOURS.va(w, m, j, em, op, eau, null); FLECHES.va(w, m, j, em, op, eau, fl); ECLATS.va(w, m, j, em, op, eau, fl);
		LUCARNES.fenetres(w, m, op, eau, (p, o) -> { float u = t2 * 1.5f - (float) p.ord * .9f - hs((float) (p.x * 3 + p.y)) * .35f; o[1] = u > 0 ? 1 + .1f * sin(t * 3 + (float) p.x * 2) : 0; });
		socle(w, m, op * disque, eau); float[] ec = {.35f + .5f * fk, .35f + .5f * fk, .7f + .3f * fk};
		for (int i = 0; i < 6; i++) { float a = ARCS[i]; croissant(w, new Matrix4f(m).translate(sin(a) * 18, 17.5f + .5f * sin(t * .9f + i), CC + cos(a) * 18).rotateY(a + PI + .35f * sin(t * .5f + i)).scale(2.1f), j, ec, op, eau); }
	}
	/** Le disque gravé sur lequel toute la cité est posée. */
	private static void socle(Toile w, Matrix4f m, float op, Eau eau) {
		if (op < .01f) return; int N = 16; Vector3f p = new Vector3f(); float[] c = new float[3];
		for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) for (int i = 0; i < 4; i++) { float u = (a + (i == 1 || i == 2 ? 1 : 0)) / (float) N, v = (b + (i > 1 ? 1 : 0)) / (float) N; m.transformPosition((u - .5f) * 64, .12f, CC + (v - .5f) * 64, p); c[0] = c[1] = c[2] = 1; eau.teinte(p.y, c); eau.place(p); w.s(M.SOCLE_ARCANE, p.x, p.y, p.z, u, v, Math.min(1, c[0]), Math.min(1, c[1]), Math.min(1, c[2]), op); }
	}
	private static final Eau SEC = new Eau(0, 0);
	/** Un croissant de lune, cornes vers le haut, dans le plan x, y de « m ». */
	static void croissant(Toile w, Matrix4f m, Jour j, float[] em, float op, Eau eau) {
		if (op < .01f) return; int N = 26; M mat = op > .99f ? M.VOXEL : M.VOXEL_T; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f n = new Vector3f(), d = new Vector3f(); float[] k = new float[3]; float e = .06f;
		for (int i = 0; i < N; i++) { float[] x = new float[4], y = new float[4]; for (int q = 0; q < 2; q++) { float u = (i + q) / (float) N, a = L(PI - .761f, TAU + .761f, u), b = L(PI - .4378f, TAU + .4378f, u); x[q] = cos(a); y[q] = sin(a); x[3 - q] = .8f * cos(b); y[3 - q] = .35f + .8f * sin(b); }
			for (int f = 0; f < 4; f++) { if (f < 2) { float z = f == 0 ? e : -e; for (int q = 0; q < 4; q++) m.transformPosition(x[q], y[q], z, p[q]); n.set(0, 0, f == 0 ? 1 : -1); } else { int a = f == 2 ? 0 : 3, b = f == 2 ? 1 : 2; m.transformPosition(x[a], y[a], -e, p[0]); m.transformPosition(x[b], y[b], -e, p[1]); m.transformPosition(x[b], y[b], e, p[2]); m.transformPosition(x[a], y[a], e, p[3]); n.set(y[b] - y[a], x[a] - x[b], 0); if (f == 3) n.negate(); if (n.lengthSquared() < 1e-9f) continue; }
				m.transformDirection(n).normalize(); if (w.oeil.sub(p[0], d).dot(n) <= 0) continue; for (Vector3f q : p) { k[0] = .81f * j.de(n, 0) + em[0]; k[1] = .84f * j.de(n, 1) + em[1]; k[2] = j.de(n, 2) + em[2]; eau.teinte(q.y, k); eau.place(q); w.s(mat, q.x, q.y, q.z, 0, 0, Math.min(1, k[0]), Math.min(1, k[1]), Math.min(1, k[2]), op); } } }
	}

	// ------------------------------------------------------------ la lune, son reflet, son chemin sur l'eau
	private static float leveLune(float t) { return L(-34, 30, out((t - TL) / 2.2f)) + 4 * S(7, 12, t); }
	private static void lune(Toile w, float t, float fk) {
		for (float[] g : ETOILES) { float c = cos(g[1]) * 300, x = sin(g[0]) * c, z = cos(g[0]) * c, y = -sin(g[1]) * 300; w.image(M.LUM, x, y, z, g[2] * 3, g[2] * 3, .87f, .9f, 1, 1 * g[3]); }
		float y = leveLune(t), o = S(TL, TL + .5f, t) * (1 - S(14, 14.7f, t)); if (o <= .01f) return; boule(w, 0, y, 165, 30, .5f + t * .015f, 1, o); if (w.oeil.y > 0) boule(w, 0, -y, 165, 30, .5f + t * .015f, -1, o * .28f); halo(w, 0, y, 168, 130 + 20 * fk, .56f, .525f, 1, .55f * o);
		float k = out((t - TL) / 2.2f); for (int i = 0; i < 46; i++) { float z = 34 + i * 2.7f, l = (1.5f + i * .24f) * (.5f + hs(i * 3 + (float) Math.floor(t * 7 + hs(i) * 9))), x = (hs(i * 5 + (float) Math.floor(t * 5 + hs(i * 2) * 7)) - .5f) * l * .9f, a = .34f * o * k, h = .14f + .012f * i; trait(w, V(x - l, .08f, z), V(x + l, .08f, z), h, h, .7f, .68f, 1, 0, .75f, .75f, 1, a); }
	}
	/** La lune en relief ; sens : 1 au-dessus de l'eau, -1 dans l'eau. L'horizon la coupe. */
	private static void boule(Toile w, float x, float y, float z, float r, float tour, int sens, float op) {
		int N = 32, K = 20; for (int i = 0; i < N; i++) for (int k = 0; k < K; k++) { float am = (i + .5f) / N * TAU, bm = ((k + .5f) / K - .5f) * PI, nx = sin(am) * cos(bm), ny = sin(bm), nz = cos(am) * cos(bm); if ((w.oeil.x - x) * nx + (w.oeil.y - y) * ny + (w.oeil.z - z) * nz <= 0) continue;
			for (int c = 0; c < 4; c++) { float u = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) N, v = (k + (c > 1 ? 1 : 0)) / (float) K, a = u * TAU, b = (v - .5f) * PI, Y = y + sin(b) * r; w.s(M.LUNE_ARCANE, x + sin(a) * cos(b) * r, sens > 0 ? Math.max(0, Y) : Math.min(0, Y), z + cos(a) * cos(b) * r, u + tour / TAU, sens > 0 ? 1 - v : v, 1, 1, 1, op); } }
	}

	private static final int[] DESSINS = {0, 2, 5, 1, 4}; private static final float[] TAILLES = {11, 8.4f, 10, 6.6f, 4.6f}, PRISES = {5.4f, 4.1f, 4.9f, 3.2f, 2.2f}, LOIN = {17, 24, 28.6f};
	/** Cinq cercles empilés, les fils qui tirent la cité, l'eau qui ruisselle, et le cercle qui reste au sol. */
	private static void fils(Etat e, Toile w, float t, Matrix4f page, float kp) {
		for (int i = 0; i < 5; i++) { float t0 = cercle(i), f = S(TE - .1f, TE + .5f, t), k = t > t0 ? back((t - t0) / .5f) : 0; if (k < .01f || f > .99f) continue; Pinceau.cercle(w, DESSINS[i], new Matrix4f().translate(0, 5 + i * 2.9f + .3f * sin(t * 1.2f + i) + f * 6, CC).rotateX(-PI / 2 + .06f * sin(t + i * 2)).rotateZ((i % 2 == 1 ? -1 : 1) * (t * .5f + kp * 5)), k * TAILLES[i] * (1 + f * .6f) / 2, 1, (.7f + .9f * ex(t, t0 + .1f, 4)) * (1 - f)); }
		float kf = S(6.1f, 6.9f, t) * (1 - S(8.9f, 9.3f, t)), l = e.moi ? .4f : 1;
		if (kf > .01f) for (int i = 0; i < 24; i++) { if (e.moi && i % 3 == 1) continue; float a = i / 24f * TAU + .13f, r = LOIN[i % 3], g = PRISES[i % 5]; Vector3f p = V(sin(a + t * .3f) * g, 5 + i % 5 * 2.9f, CC + cos(a + t * .3f) * g), q = page.transformPosition(sin(a) * r, 0, CC + cos(a) * r, new Vector3f()); q = p.lerp(q, out((t - 6.1f - i * .012f) / .6f), new Vector3f());
			trait(w, p, q, .3f * l, .3f * l, .6f, .6f, 1, kf * .1f, .5f, .75f, 1, kf * .1f); trait(w, p, q, .1f * l, .1f * l, .6f, .6f, 1, kf * .5f, .5f, .75f, 1, kf * .5f); trait(w, p, q, .035f * l, .035f * l, 1, 1, 1, kf, .9f, 1, 1, kf); }
		for (int i = 0; i < 36; i++) { float a = i / 36f * TAU + t * .25f, x = sin(a) * 8.1f, y = 1 + i % 3 * .9f + .3f * sin(t * 2 + i), z = CC + cos(a) * 8.1f, k = S(TL + 1, TL + 2, t) * (1 - S(TE - .2f, TE + .3f, t)); if (k < .01f) break; if (e.moi) k *= S(2, 5, w.oeil.distance(x, y, z)); rune(w, i, x, y, z, .9f, .8f, .75f, 1, k * .9f); }
		if (t > TR0 + .2f && t < TE + .5f) { float al = S(TR0 + .2f, 7.7f, t) * (1 - S(TE - .1f, TE + .4f, t)); Vector3f q = new Vector3f(); for (float[] g : GOU) { float x = t * 1.1f + g[2], s = x - (float) Math.floor(x); page.transformPosition(sin(g[0]) * g[1], g[3] * 7, CC + cos(g[0]) * g[1], q); float y = q.y - s * s * 13; if (q.y < .6f || y < 0) continue; trait(w, V(q.x, y + .9f + s * 1.6f, q.z), V(q.x, y, q.z), .02f, .09f, .5f, .6f, 1, 0, .75f, .88f, 1, al * (1 - s) * .9f); } }
		if (t > TE - .1f) Pinceau.cercle(w, 0, new Matrix4f().translate(0, .13f, CC).rotateX(-PI / 2).rotateZ(t * .2f), 8.5f * out((t - TE + .1f) / .5f), 1, (.35f + .8f * ex(t, TE, 2.4f) + .5f * ex(t, TK, 2.2f)) * (1 - S(13.9f, 14.7f, t)));
	}
	/** Six gardiens d'Écho géants flottent derrière les tours, chacun porté par son cercle. */
	private static void veilleurs(Toile w, float t, Jour j, float fk) {
		for (int i = 0; i < 6; i++) { float t0 = veilleur(i), o = S(13.9f, 14.6f, t); if (t <= t0 || o >= .99f) continue; float a = i / 6f * TAU, k = out((t - t0) / 1.1f), l = ex(t, t0 + .7f, 2) + .8f * fk, y = -19 * (1 - k) + 1.6f * k + .5f * sin(t * 1.1f + i) - 22 * o * o, ev = 1 - S(t0 + .5f, t0 + 1.1f, t), pr = S(TK - 1, TK - .5f, t), x = sin(a) * 35, z = CC + cos(a) * 35;
			Pose p = new Pose(); p.a = ev; Pose.p(p.bd, -1.2f * k - .5f * pr, 0, .55f * k); Pose.p(p.bg, -1.2f * k - .5f * pr, 0, -.55f * k); Pose.p(p.jd, .25f * k, 0, 0); Pose.p(p.jg, .1f * k, 0, 0);
			Pinceau.cercle(w, 1 + i % 4, new Matrix4f().translate(x, y - .6f, z).rotateX(-PI / 2).rotateZ(t * (i % 2 == 1 ? -1 : 1)), Math.max(.03f, 5.5f * k * (1 - o)), 1, .85f * (1 - o)); if (y < -14) continue;
			Corps c = geant(w, M.GARDE_ECHO, x, y, z, a + PI, 6, p, PEAU, j, new float[] {.16f + .2f * l, .14f + .18f * l, .3f + .3f * l}); regard(w, c, 6, 1 - ev, 6 + 7 * l, CYAN, .45f * (1 - ev) + .4f * l, 22, VIOLET); }
	}
	private static float haut(float t) { return 14.6f + .15f * sin(t * 1.4f); }
	/** La bannière violette sous son croissant, et le diadème qui descend du centre de la lune. */
	private static void sacre(Toile w, float t, Jour j, float fk) {
		float r0 = 1 - S(13.9f, 14.6f, t), h = haut(t), kb = t > TB ? back((t - TB) / .6f) * r0 : 0; if (r0 <= .02f) return;
		if (kb > .01f) { banniere(w, M.BANNIERE_ARCANE, h, CC - .3f, t, kb, 1, 1.3f + 1.6f * ex(t, TB + .3f, 2) + 1.6f * ex(t, TK, 1.6f), j, new float[] {.08f, .047f, .17f}); croissant(w, new Matrix4f().translate(0, h - .1f, CC - .38f).scale(4 * cl(kb), 2.1f * cl(kb), 1.5f), j, new float[] {.415f, .4f, .75f}, 1, SEC); }
		if (t <= 11.6f) return; float kd = cl((t - 11.6f) / (TK - 11.6f)), y = t > TK ? h + 1 + .4f * Math.abs(sin((t - TK) * 9)) * exp(-(t - TK) * 6) : L(44, h + 1, kd * kd), z = L(70, CC, out(kd)), s = Math.max(.01f, L(4, 1, kd) * r0); Matrix4f m = new Matrix4f().translate(0, y, z).rotateY(t * 1.2f).scale(s); float[] em = {.35f + .7f * fk, .24f + .6f * fk, .75f + .25f * fk};
		DIADEME.va(w, m, j, em, 1, null, null); POINTES.va(w, m, j, new float[] {.87f, .96f, 1}, 1, null, null); tourner(w, M.VOXEL, new Matrix4f(m).rotateX(-PI / 2), 40, new float[] {.8f, .74f, 1}, em, 1.94f, 0, 2.1f, -.16f, 2.26f, 0, 2.1f, .16f, 1.94f, 0);
		float tr = S(11.6f, 11.9f, t) * (1 - S(TK - .1f, TK, t)); if (tr > .01f) { Vector3f q = V(0, leveLune(t), 150), p = V(0, y, z); trait(w, q, p, 15, 2.5f, .7f, .65f, 1, .035f * tr, .9f, .9f, 1, .07f * tr); trait(w, q, p, 6, 1, .7f, .65f, 1, .1f * tr, .9f, .9f, 1, .2f * tr); trait(w, q, p, 1.5f, .25f, .7f, .65f, 1, .3f * tr, .9f, .9f, 1, .6f * tr); }
	}
}

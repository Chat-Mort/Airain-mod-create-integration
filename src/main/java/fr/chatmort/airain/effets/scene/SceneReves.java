package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneAmelioration.*;
import static fr.chatmort.airain.effets.scene.SceneCapitale.frontiere;
import static fr.chatmort.airain.effets.scene.SceneCapitale.lueurSol;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : les quatre améliorations de la capitale de l'Écho, d'après l'aperçu validé par Liam le 1er janvier 2027 : la floraison, la méduse, les mains du ciel, l'aiguille de lune. */
public final class SceneReves {
	private SceneReves() {}
	private static final float[] PEAU = {.604f, .565f, .847f}, CYAN = {.56f, .91f, 1}, VIOLET = {.63f, .48f, 1}, NUL = {0, 0, 0}, UN = {1, 1, 1};
	/** Une lumière comme dans l'aperçu : force de la lampe, force ambiante, place. */
	private static Jour lampe(float[] c, float dir, float amb, float y, float z) { return new Jour(c, dir / .6f, amb / .65f, y, z); }
	private static void sphere(Toile w, Vector3f p, float r, float sy, float cr, float cg, float cb) { float[] q = new float[18]; for (int i = 0; i < 9; i++) { float a = (i / 8f - .5f) * PI; q[i * 2] = Math.max(0, cos(a)) * r; q[i * 2 + 1] = sin(a) * r * sy; } tourner(w, M.VOXEL, m().translate(p).rotateX(-PI / 2), 14, NUL, new float[] {cr, cg, cb}, q); }
	private static Matrix4f couche(float x, float y, float z, float tour) { return m().translate(x, y, z).rotateX(-PI / 2).rotateZ(tour); }
	private static Matrix4f face(float y, float z, float tour) { return m().translate(0, y, z).rotateY(PI).rotateZ(tour); }

	// ============================================================ 1. LA FLORAISON
	/** L'Écho ne repousse rien : douze pétales se referment sur la cité, une goutte de lune tombe, et la fleur s'ouvre en nouveaux quartiers. */
	public static final class Agrandir extends SceneAmelioration {
		public static final float TV = 1.3f, TB = 2.2f, TG = 4.35f, TQ = 6.35f, TW = 7.35f, TF = 8.3f; public static final float[] TO = {4.5f, 5}; private static final int NU = 8, NV = 18;
		private static final Lot[] CITE = {base(TOURS, BOITE, false), base(FLECHES, FLECHE, false), base(ECLATS, ECLAT, true)}, NEUF; private static final float[][] POL = new float[520][7];
		private static Lot base(Lot l, int forme, boolean o) { List<Piece> r = new ArrayList<>(); for (Piece p : l.p) if (p.f <= 0 || o && p.r < 20) r.add(p); return new Lot(r, forme); }
		private static void ajoute(List<Piece> l, int i, double a, double r, double y, double w, double h, int c, double ex, double ez, double rx, double rz) { Piece p = piece(Math.sin(a) * r + ex, y + h / 2, CC + Math.cos(a) * r + ez, w, h, w, a, c); p.rx = rx; p.rz = rz; p.s = i; l.add(p); }
		private static void fleche(List<Piece> t, List<Piece> f, List<Piece> o, double a, double r, double R, double h, int i) {
			ajoute(t, i, a, r, 0, R * 2.4, .5, 0x17111f, 0, 0, 0, 0); ajoute(t, i, a, r, .4, R * 1.9, h * .35, 0x35285c, 0, 0, 0, 0); ajoute(t, i, a, r, h * .35 + .3, R * 2.2, .3, 0xa98bff, 0, 0, 0, 0); ajoute(t, i, a, r, h * .35 + .5, R * 1.4, h * .4, 0x2b2148, 0, 0, 0, 0); ajoute(t, i, a, r, h * .75 + .5, R * 2, .35, 0x7fe0ff, 0, 0, 0, 0);
			ajoute(f, i, a, r, h * .75 + .8, R * 1.8, h * .6, 0x7a58d8, 0, 0, 0, 0); ajoute(o, i, a, r, h * 1.38 + 1, R * .8, R * 1.5, 0x9fe8ff, 0, 0, 0, 0); for (int k = 0; k < 4; k++) { double b = k / 4.0 * TAU + a, q = R * 1.5; ajoute(f, i, a, r, .3, R * .8, h * (.3 + .2 * hs((float) (k + a * 7))), 0xa98bff, Math.sin(b) * q, Math.cos(b) * q, Math.cos(b) * .3, -Math.sin(b) * .3); }
		}
		static { List<Piece> t = new ArrayList<>(), f = new ArrayList<>(), o = new ArrayList<>(); for (int i = 0; i < 12; i++) { double a = i / 12.0 * TAU; fleche(t, f, o, a, 39, 1.7, 10, i); fleche(t, f, o, a - .13, 45, 1.3, 7.5, i); fleche(t, f, o, a + .13, 45, 1.3, 8.2, i); fleche(t, f, o, a, 52, 1.1, 6, i); } NEUF = new Lot[] {new Lot(t, BOITE), new Lot(f, FLECHE), new Lot(o, ECLAT)};
			for (float[] p : POL) { p[0] = al() * TAU; p[1] = 3 + al() * 22; p[2] = 4 + al() * 26; p[3] = 6 + al() * 22; p[4] = 2 + al() * 7; p[5] = al() * 1.1f; p[6] = al() * 9; } }
		public Agrandir() { super(10.8f, true, "expansion_plans"); }
		private static float attente(float t) { return S(3.2f, 3.7f, t) * (1 - S(4.5f, 5.2f, t)); }
		@Override Jour jour(float t) { float fg = ex(t, TG, 2.6f); return dans(t, TR) ? lampe(FROIDE, .35f + 1.1f * attente(t) + 1.3f * fg + .6f * ex(t, TO[0], 1.8f), .5f, 18, 0) : super.jour(t); }
		@Override public float secousse(float t) { return Math.max(Math.max(.2f * ex(t, TG, 5), .3f * ex(t, TF, 4)), Math.max(.5f * ex(t, TO[0] + 1.4f, 4), .4f * ex(t, TO[1] + 1.4f, 4))) + .05f * S(TB, TB + .2f, t) * (1 - S(3.4f, 3.6f, t)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float fg = ex(t, TG, 2.6f), fo = ex(t, TO[0], 1.8f), fin = S(8.75f, 9.4f, t), kd = attente(t); float[] em = {.13f + .3f * fg + .1f * kd, .1f + .2f * fg + .08f * kd, .24f + .5f * fg + .2f * kd};
			float ol = S(1.5f, 2.4f, t) * (1 - S(8.9f, 9.4f, t)); if (ol > .01f) { SceneCapitaleEcho.boule(w, 0, 46, 170, 30, .5f + t * .015f, 1, ol); halo(w, 0, 46, 173, 140, .56f, .525f, 1, .5f * ol); }
			Bouge re = (p, o) -> { if (p.f > 0) o[0] = .35f * sin(t * 1.3f + (float) p.a * 5); else { o[0] = -26 * (1 - out((t - TV - (float) p.ord * .3f) / .7f)) - 30 * fin * fin; if (o[0] < -25.5f) o[1] = 0; } }; for (Lot l : CITE) l.va(w, null, PLAIN, em, 1, null, re); LUCARNES.fenetres(w, null, 1, null, re);
			for (int i = 0; i < 12; i++) { int k = i < 6 ? 0 : 1; float t0 = TB + i % 6 * .05f + k * .12f, up = out((t - t0) / 1.1f), T = TO[k] + i % 6 * .03f, u = cl((t - T) / 1.4f), ou = u < 1 ? u * u * (3 - 2 * u) : 1 + .05f * sin((t - T - 1.4f) * 9) * exp(-(t - T - 1.4f) * 3); if (t <= t0) continue; float a = (i % 6 + k * .5f) / 6 * TAU, r = k == 1 ? 28.5f : 30;
				petale(w, m().translate(sin(a) * r, -.35f - 36 * (1 - up) - 9 * fin + k * .12f, CC + cos(a) * r).rotateY(a).scale(1 - .7f * fin), k == 1 ? 37 : 33, k == 1 ? 15 : 16.5f, ou, .02f * sin(t * 2 + i) * (1 - ou) + .03f * ex(t, TG, 3) * sin(t * 30), .5f + .35f * kd + 1.1f * fg + .5f * ex(t, T, 2)); }
			if (t > TQ - .1f) { Bouge n = (p, o) -> { float a = t - TQ - .04f * (p.s % 6) - p.s % 2 * .1f; if (a > 0) o[0] = -14 * (1 - back(a / .55f)) - 30 * fin; else o[1] = 0; }; for (Lot l : NEUF) l.va(w, null, PLAIN, em, 1, null, n); }
			for (int i = 0; i < 7; i++) veilleur(w, i, t, fin);
			// la goutte de lune et les deux cercles qui l'attendent
			float gk = cl((t - 3.6f) / (TG - 3.6f)); if (t > 3.5f && t < TG) { Vector3f p = V(0, L(66, 27, gk * gk), CC); sphere(w, p, .8f, 1 + 1.4f * gk, .93f, .94f, 1); halo(w, p.x, p.y, p.z, 11, .78f, .72f, 1, 1); } if (kd > .01f || fg > .01f) halo(w, 0, L(11, 24, fg), CC, 26 * kd + 55 * fg, .725f, .63f, 1, .3f * kd + .8f * fg);
			float kc = S(3.9f, 4.4f, t) * (1 - S(6.4f, 7.2f, t)), d = S(TO[0], 6, t); if (kc > .01f) { magie(w, 0, couche(0, L(31, 9, d), CC, t * .5f), .01f + L(16, 62, d) * kc, .85f * kc); magie(w, 1, couche(0, L(35, 14, d), CC, -t * .7f), .01f + L(10, 38, d) * kc, .85f * kc); }
			for (int i = 0; i < POL.length; i++) { float[] g = POL[i]; float a = t - TO[0] - g[5]; if (a < 0 || a > 3.4f) continue; float q = (1 - exp(-1.1f * a)) / 1.1f, r = g[1] + g[3] * q, y = g[2] + g[4] * q - 1.3f * a * a + .5f * sin(a * 3 + g[6]); if (y < .1f) continue; float b = g[0] + .25f * a, o = S(0, .15f, a) * (1 - S(2.2f, 3.4f, a)) * (.6f + .4f * sin(t * 9 + g[6])), x = sin(b) * r, z = CC + cos(b) * r, l = Math.min(.16f, .05f + .002f * w.oeil.distance(x, y, z)) * 1.3f; int c = i % 4; trace(w, x - l, y, z, x + l, y, z, l, l, c == 0 ? 1 : c == 1 ? .5f : .72f, c == 0 ? .85f : c == 1 ? .9f : .55f, 1, o, o); }
			frontiere(w, t, TF, 1, 12, e.force, .65f, .545f, 1); ondes(e, w, t, 1.3f, .62f, .55f, 1, new float[] {TG, 0, CC, 50}, new float[] {TO[0], 0, CC, 80}, new float[] {TO[0] + 1.45f, 0, CC, 90}, new float[] {TO[1] + 1.45f, 0, CC, 90}, new float[] {TF, 0, CC, 95}, new float[] {TF + .15f, 0, CC, 75});
		}
		private static void veilleur(Toile w, int i, float t, float fin) {
			boolean n = i == 6; float t0 = n ? TW : TQ + .3f + i * .05f; if (t <= t0 || fin >= .98f) return; float k = out((t - t0) / (n ? 1 : .7f)), a = i < 6 ? (i + .5f) / 6 * TAU : 0, r = n ? 66 : 57, sa = S(TW + .8f, TW + 1.2f, t) * (1 - S(TF + .5f, TF + .8f, t)), l = n ? ex(t, TW + .8f, 1.6f) : 0, x = sin(a) * r, y = (n ? -26 : -18) * (1 - k) + 1.6f + .5f * sin(t * 1.5f + i) - 36 * fin, z = CC + cos(a) * r, ta = n ? 12 : 6;
			Pose p = new Pose(); Pose.p(p.bd, -.3f - .9f * sa, 0, .5f * sa); Pose.p(p.bg, -.3f - .9f * sa, 0, -.5f * sa); Pose.p(p.jd, .15f, 0, 0); Pose.p(p.jg, .05f, 0, 0); Pose.p(p.te, -.1f, 0, 0); Corps c = geant(w, M.GARDE_ECHO, x, y, z, a + PI, ta, p, PEAU, PLAIN, new float[] {.2f + .25f * l, .17f + .3f * l, .34f + .5f * l}); regard(w, c, ta, 1, 6 + 8 * l, CYAN, .4f + .5f * l, 22, VIOLET);
			magie(w, 1 + i % 4, couche(x, Math.max(.15f, y - .6f), z, t * (i % 2 == 1 ? .6f : -.6f)), (n ? 26 : 13) * k * (1 - fin), .9f * k * (1 - fin));
		}
		/** Un pétale long de lo, large de 2 × la ; k : 0 bouton fermé, 1 couché sur l'eau. */
		private static void petale(Toile w, Matrix4f mt, float lo, float la, float k, float onde, float lum) {
			Vector3f[][] p = new Vector3f[NV + 1][NU + 1]; float r = 0, y = 0, ds = lo / NV; for (int j = 0; j <= NV; j++) { float v = j / (float) NV, a = L(1.25f + 1.25f * v + .35f * v * v, .05f + .34f * v * v, k) + onde * sin(v * 4), q = la * (float) Math.pow(sin(PI * Math.min(1, .1f + .9f * (float) Math.pow(v, .8))), .75) * (1 - .15f * v); if (Float.isNaN(q)) q = 0;
				for (int c = 0; c <= NU; c++) { float u = c / (float) NU * 2 - 1, cu = u * u * q * L(.5f, .16f, k); p[j][c] = mt.transformPosition(u * q, y + cos(a) * cu, r - sin(a) * cu, new Vector3f()); } r += cos(a) * ds; y += sin(a) * ds; }
			Vector3f[][] n = new Vector3f[NV + 1][NU + 1]; Vector3f x = new Vector3f(), d = new Vector3f(); for (int j = 0; j <= NV; j++) for (int c = 0; c <= NU; c++) { p[j][Math.min(NU, c + 1)].sub(p[j][Math.max(0, c - 1)], x); p[Math.min(NV, j + 1)][c].sub(p[Math.max(0, j - 1)][c], d); Vector3f o = d.cross(x, new Vector3f()); if (o.lengthSquared() < 1e-9f) o.set(0, 1, 0); o.normalize(); if (w.oeil.sub(p[j][c], d).dot(o) < 0) o.negate(); n[j][c] = o; }
			for (int j = 0; j < NV; j++) for (int c = 0; c < NU; c++) for (int i = 0; i < 4; i++) { int a = j + (i > 1 ? 1 : 0), b = c + (i == 1 || i == 2 ? 1 : 0); Vector3f q = p[a][b], o = n[a][b]; w.s(M.PETALE, q.x, q.y, q.z, b / (float) NU, 1 - a / (float) NV, Math.min(1, lumiere(o, 0) + .54f * lum), Math.min(1, lumiere(o, 1) + .48f * lum), Math.min(1, lumiere(o, 2) + .815f * lum), 1); }
		}
	}

	// ============================================================ 2. LA MÉDUSE
	/** Une méduse de lumière sort de l'eau noire, boit le mal des blessés par ses filaments, puis s'éteint en une lune. */
	public static final class Infirmerie extends SceneAmelioration {
		public static final float TS = 2.6f, TM = 7.05f, TP = 8.05f; private static final float ZM = CC + 5; public static final float[] BT = new float[6]; private static final Eclat[] ETI; private static final float[][] PL = new float[200][5];
		static {
			for (int i = 0; i < 6; i++) BT[i] = 3.85f + i * .5f; List<Eclat> l = new ArrayList<>(List.of(gerbe(220, TS, 0, .3f, ZM, 9, 16, .06f, 1.2f))); for (int i = 0; i < 300; i++) { float a = al() * TAU, b = al() * 1.4f - .3f, v = 8 + al() * 14; l.add(new Eclat(TP, 0, 0, 13, ZM, cos(a) * cos(b) * v, sin(b) * v, sin(a) * cos(b) * v, -5, 1.4f + al() * .9f, .08f, 0)); } ETI = l.toArray(new Eclat[0]);
			for (float[] p : PL) { p[0] = (al() - .5f) * 34; p[1] = CC + (al() - .5f) * 30; p[2] = al() * 1.4f; p[3] = .7f + al() * .5f; p[4] = al(); }
		}
		public Infirmerie() { super(10.6f, true, "infirmary_plans"); }
		private static float pouls(float t) { float s = Math.max(0, sin((t - TS) * 3.1f)); return s * s * .8f + 1.2f * ex(t, TP, 3); }
		private static float mal(float t) { return S(4, 6.9f, t) * (1 - S(TP, TP + .25f, t)); }
		private static float haut(float t, int q) { return t < TS ? L(-22, -3, S(1.3f, TS, t)) : L(-3, 11.5f, out((t - TS) / 1.1f)) + .7f * sin((t - TS) * 3.1f - .9f) * S(3.2f, 3.8f, t); }
		/** De combien la méduse soulève le joueur (le même trajet que son geste, Geste.INFIRMERIE_ECHO). */
		private static float porte(float t) { return 1.5f * out((t - 6.7f) / .85f) + .2f * S(7.55f, 7.95f, t) - 1.7f * S(7.95f, 8.9f, t); }
		@Override Jour jour(float t) { return dans(t, TR) ? lampe(mix(new float[] {.72f, .705f, 1}, new float[] {.5f, .88f, .6f}, mal(t) * .5f), .3f + (t > TS ? .5f + .5f * pouls(t) : 0) + ex(t, TP, 1.8f), .4f, Math.max(3, haut(t, 0) - 1), ZM - 3) : super.jour(t); }
		@Override public float secousse(float t) { return Math.max(.3f * ex(t, TS, 4.5f), .4f * ex(t, TP, 4)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float fp = ex(t, TP, 1.8f), pu = pouls(t), fin = S(8.25f, 8.9f, t), yM = haut(t, 0), mal = mal(t), xM = 1.2f * sin(t * .7f) * S(3.5f, 4.5f, t) * (1 - S(7.4f, 8, t)), sous = t < TS ? .45f : 1, E = 1 - .9f * fin;
			if (fin < .99f && t > 1.25f) { float[] vert = {.373f, .816f, .478f}; ombrelle(w, xM, yM, 5.6f * E, 4.4f * E, pu, t, mix(new float[] {.663f, .612f, 1}, vert, mal * .45f), sous * (.62f + .35f * pu + 1.1f * fp)); ombrelle(w, xM, yM, 4.1f * E, 3.3f * E, pu, t + 1, mix(new float[] {.416f, .36f, 1}, vert, mal * .95f), sous * (.62f + .35f * pu + 1.1f * fp) * .8f);
				float[] c = mix(new float[] {.81f, .847f, 1}, new float[] {.25f, .816f, .376f}, mal * .9f); halo(w, xM, yM + 1.4f, ZM, (3.5f + 3 * pu + 12 * fp) * E, c[0], c[1], c[2], .7f * sous); halo(w, xM, Math.max(.4f, yM), ZM - 1, (20 + 5 * pu + 30 * fp) * (t < TS ? S(1.2f, TS, t) : 1) * E, .48f, .4f, 1, .3f + .4f * fp); if (t > TS - .1f) filaments(e, w, t, xM, yM, pu, mal, E); }
			for (int i = 0; i < 4; i++) { float k = S(3 + i * .15f, 3.6f + i * .15f, t) * (1 - fin); if (k > .01f) magie(w, 3 + i % 4, couche(xM, yM + 5.2f + i * 1.3f, ZM, (i % 2 == 1 ? -1 : 1) * t * .6f), new float[] {7, 5, 3.4f, 2}[i] * k * (1 + .15f * pu), .75f * k); }
			if (fin > .05f) SceneCapitaleEcho.croissant(w, m().translate(xM, yM + 1, ZM).rotateY(PI).rotateZ(-.5f).scale(.01f + 3 * fin * (1 - S(9.05f, 9.3f, t))), PLAIN, new float[] {.9f, .92f, 1}, 1, SceneCapitaleEcho.SEC);
			for (int i = 0; i < 56; i++) { int c = i % 7; float x = c < 6 ? PTS[c][0] : 0, z = c < 6 ? PTS[c][1] : 0, t0 = (c < 6 ? BT[c] : TM) + .2f + i / 7 * .085f, u = (t - t0) / 1.1f; if (u <= 0 || u >= 1) continue; float k = u * u * (3 - 2 * u), l = .75f * (1 - .3f * u); w.image(M.FUMEE, L(x, xM, k) + .5f * sin(u * 9 + i), L(1.4f, yM + 1.2f, k), L(z, ZM, k) + .4f * cos(u * 8 + i), l, l, .16f, .55f, .22f, .95f * S(0, .1f, u) * (1 - S(.9f, 1, u))); }
			for (int i = 0; i < 6; i++) { float t1 = BT[i] + .3f, k = t > t1 ? out((t - t1) / .9f) : 0, l = ex(t, t1, 1.8f) + .9f * ex(t, TP + .2f, 2), x = PTS[i][0], z = PTS[i][1]; Pose p = new Pose(); p.a = 1 - k; Pose.p(p.bd, -.3f * k, 0, .45f * k); Pose.p(p.bg, -.3f * k, 0, -.45f * k); Pose.p(p.jd, .2f * k, 0, 0); Pose.p(p.jg, .1f * k, 0, 0);
				Corps c = geant(w, M.GARDE_ECHO, x, k * (.8f + .15f * sin(t * 2 + i)), z, (float) Math.atan2(-x, -4 - z), 1.35f, p, UN, PLAIN, new float[] {.05f + .35f * l, .05f + .45f * l, .1f + .9f * l}); regard(w, c, 1.35f, k, 4 + 6 * l, CYAN, .5f * k + .5f * l, 22, VIOLET); if (k > .01f) magie(w, 3 + i % 4, couche(x, .1f, z, t * (i % 2 == 1 ? .7f : -.7f)), 3.6f * k * (1 + .4f * l), .85f * k); }
			float kj = S(TM - .2f, TM + .3f, t) * (1 - S(8.6f, 9.1f, t)), X = e.lanceur.x, Z = e.lanceur.z; if (kj > .01f) { magie(w, 0, couche(X, .12f, Z, t * .6f), 4.4f * kj, .9f * kj); for (int i = 0; i < 20; i++) { if (e.moi && i % 2 == 1) continue; float a = i / 20f * TAU + t * .9f, r = 1.5f + .4f * sin(i * 2); rune(w, i, X + cos(a) * r, .3f + i % 5 * .6f + porte(t) * .6f, Z + sin(a) * r, .38f, .8f, .75f, 1, kj * .8f); } }
			if (t > TP) for (float[] g : PL) { float a = t - TP - .35f - g[2]; if (a < 0 || a > 1.3f) continue; float y = 15 * (1 - a * g[3] / 1.1f); if (y < .1f) continue; float o = (1 - S(.9f, 1.3f, a)) * .9f, r = g[4] > .5f ? .8f : .6f, v = g[4] > .5f ? .85f : .95f; trace(w, g[0], y + 1, g[1], g[0], y, g[1], .015f, .06f, r, v, 1, 0, o); trace(w, g[0] - .14f, y, g[1], g[0] + .14f, y, g[1], .04f, .04f, r, v, 1, o, o); }
			ondes(e, w, t, 1.3f, .62f, .69f, 1, new float[] {TS - .05f, 0, ZM, 16}, new float[] {TS + .1f, 0, ZM, 24}, new float[] {TM, 0, 0, 7}, new float[] {TP, 0, ZM, 40}, new float[] {TP + .15f, 0, ZM, 30}, new float[] {TP + .3f, 0, ZM, 20}); for (int i = 0; i < 6; i++) onde(e, w, t, BT[i] + .3f, PTS[i][0], PTS[i][1], 6, 1.3f, .62f, .69f, 1);
			eclats(e, w, ETI, t, .9f, .95f, 1, .5f, .5f, 1, .05f);
		}
		/** La cloche de la méduse : elle se contracte avec c et ondule sur son bord. */
		private static void ombrelle(Toile w, float x, float y, float R, float H, float c, float t, float[] co, float f) {
			int nu = 48, nv = 12; for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) for (int q = 0; q < 4; q++) { float u = (i + (q == 1 || q == 2 ? 1 : 0)) / (float) nu, v = (j + (q > 1 ? 1 : 0)) / (float) nv, a = u * TAU, g = v * PI * .56f, r = R * sin(g) * (1 - c * .28f * v * v) * (1 + .05f * v * v * sin(a * 8 + t * 2)), h = H * (cos(g) * (1 + c * .18f)) - (v > .85f ? (v - .85f) * 3 * (1 + .5f * sin(a * 16 + t * 3)) : 0); w.s(M.OMBRELLE, x + cos(a) * r, y + h, ZM + sin(a) * r, u, v, Math.min(1, co[0] * f), Math.min(1, co[1] * f), Math.min(1, co[2] * f), 1); }
		}
		private static void filaments(Etat e, Toile w, float t, float xM, float yM, float pu, float mal, float E) {
			float[] f = mix(new float[] {.62f, .55f, 1}, new float[] {.35f, .9f, .5f}, mal * .8f), b = mix(f, UN, .7f);
			for (int i = 0; i < 22; i++) { int c = i < 12 ? i >> 1 : i < 15 ? 6 : -1; float a = i / 22f * TAU + .2f, r0 = (4.6f - i % 3 * .7f) * (1 - pu * .2f) * E, lg = 7 + 2 * hs(i * 3); Vector3f A = V(xM + cos(a) * r0, yM - .9f, ZM + sin(a) * r0), T = V(A.x * .9f + cos(a) * 1.2f * sin(t * 1.3f + i), Math.max(.3f, yM - lg * S(TS + .2f, TS + 1.4f, t)), A.z + sin(t * 1.1f + i * 2) * .8f), p = new Vector3f(A);
				if (c >= 0) { float t0 = c < 6 ? BT[c] : TM - .25f, k = S(t0 - .35f, t0 + .15f, t) * (1 - S(TP - .1f, TP + .5f, t)); T.lerp(V((c < 6 ? PTS[c][0] : e.lanceur.x) + (i % 2 == 1 ? .3f : -.3f), c < 6 ? 1.9f : 1.1f + porte(t) + i % 3 * .3f, (c < 6 ? PTS[c][1] : e.lanceur.z) - .2f), k); }
				for (int j = 1; j <= 18; j++) { float u = j / 18f, s = sin(u * PI) * (.5f + .3f * sin(i * 2)), l = 1 - u * .5f, z = (u * 3 - t * 2.2f + i * .3f) % 1, pk = exp(-(z < 0 ? z + 1 : z) * 4), o = (.55f + .7f * pk) * E; Vector3f q = A.lerp(T, u, new Vector3f()); q.x += s * sin(t * 2.2f - u * 6 + i) * 1.1f; q.z += s * cos(t * 1.9f - u * 5 + i * 1.7f) * .9f; q.y -= s * .6f;
					if (!e.moi || q.distance(w.oeil) >= 1.1f) { seg(w, p, q, .34f * l, .32f * l, f[0], f[1], f[2], .1f * o, .1f * o); seg(w, p, q, .13f * l, .124f * l, f[0], f[1], f[2], .38f * o, .38f * o); seg(w, p, q, .045f * l, .043f * l, b[0], b[1], b[2], o, o); } p = q; } }
			for (int i = 0; i < 5; i++) { float a = i / 5f * TAU + t * .15f; Vector3f p = V(xM + cos(a) * .8f, yM, ZM + sin(a) * .8f); for (int j = 1; j <= 14; j++) { float u = j / 14f, r = .8f + u * 1.1f, l = (.9f + .35f * sin(j * 2.4f + t * 3)) * (1 - u * .75f); Vector3f q = V(xM + cos(a + u * 1.2f) * r + .5f * sin(t * 1.7f - u * 5 + i) * u, yM - u * 6.5f * S(TS + .1f, TS + 1, t), ZM + sin(a + u * 1.2f) * r + .5f * cos(t * 1.5f - u * 4 + i) * u); seg(w, p, q, l, l, .75f, .6f, 1, .13f * E, .13f * E); seg(w, p, q, l * .25f, l * .25f, .9f, .9f, 1, .3f * E, .3f * E); p = q; } }
		}
	}

	// ============================================================ 3. LES MAINS DU CIEL
	/** Deux mains de lumière tiennent le ciel dans une bulle : elles l'écartent, le pincent, le crispent, puis le relâchent en une lune. */
	public static final class Meteo extends SceneAmelioration {
		public static final float TM = 1.45f, TB = 2.85f, TA = 3.95f, TP = 5.5f, TO = 7.2f, TL = 8.75f; private static final float ZB = CC + 11, Y = 10.5f; public static final float[] EC = {7.4f, 7.85f, 8.25f}; private static final Eclat[] ETI;
		private static final float[] LON = {1.75f, 2, 1.9f, 1.5f}, IM = {.227f, .184f, .5f}, EI = {.114f, .09f, .314f};
		static { List<Eclat> l = new ArrayList<>(List.of(gerbe(120, TM + .05f, -9, .3f, ZB, 4, 12, .06f, 1))); l.addAll(List.of(gerbe(120, TM + .15f, 9, .3f, ZB, 4, 12, .06f, 1))); for (int i = 0; i < 160; i++) { float a = al() * TAU, b = (al() - .5f) * 3; l.add(new Eclat(TB + .3f, 0, 0, Y, ZB, cos(a) * cos(b) * 9, sin(b) * 9, sin(a) * cos(b) * 9, -3, .8f, .06f, 0)); } ETI = l.toArray(new Eclat[0]); }
		public Meteo() { super(11.6f, true, "weather_station_plans"); }
		private static float foudre(float t) { float s = 0; for (float q : EC) if (t > q) s = Math.max(s, Math.max(ex(t, q, 7), .7f * ex(t, q + .13f, 9))); return s; }
		private static float beau(float t) { return S(TA + .15f, TA + 1, t) * (1 - S(TP + .1f, TP + .8f, t)); }
		private static float lache(float t) { return S(TL, TL + .9f, t); }
		@Override float[] haut(float t) { return mix(super.haut(t), hex(0x1c1644), Math.max(foudre(t), Math.max(beau(t), lache(t)))); }
		@Override float[] bas(float t) { return mix(hex(0x1a1440), hex(0x3a2a78), Math.max(foudre(t), Math.max(beau(t), lache(t)))); }
		@Override float etoiles(float t) { return .15f + .85f * Math.max(beau(t), lache(t)); }
		@Override float aurore(float t) { return dans(t, TR) ? 1.1f * Math.max(beau(t), lache(t)) * (1 - .5f * S(9.85f, 10.25f, t)) : 0; }
		@Override Jour jour(float t) { float fe = foudre(t); return dans(t, TR) ? lampe(new float[] {.67f, .705f, 1}, .5f + 1.6f * fe + .5f * beau(t) + .5f * lache(t), .4f + .6f * fe, Y, ZB - 5) : super.jour(t); }
		@Override public float secousse(float t) { return Math.max(Math.max(.2f * ex(t, TB + .3f, 5), .3f * ex(t, TL, 4)), coup(t, EC, 0, .45f, 5)) + .05f * S(TM, TM + .15f, t) * (1 - S(2.3f, 2.6f, t)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float fe = foudre(t), be = beau(t), or = S(TO - .3f, TO + .2f, t) * (1 - S(TL, TL + .4f, t)), plu = S(TP + .25f, TP + .9f, t) * (1 - S(TO + .9f, TL, t)), fin = S(9.85f, 10.25f, t), sec = t >= TL ? S(0, 1, (t - TL) / 1.5f) : 0, cri = S(TO - .05f, TO + .3f, t) * (1 - S(TL - .15f, TL + .3f, t));
			Vector3f[][] bouts = {new Vector3f[5], new Vector3f[5]}; if (t > TM) for (int d = 0; d < 2; d++) main(w, d, t, fe, fin, cri, bouts[d]);
			bulle(w, t, fe, be, or, plu, fin, sec, cri);
			for (int i = 0; i < 2; i++) { float k = S(TB + .2f + i * .15f, TB + .8f + i * .15f, t) * (1 - S(TL, TL + .7f, t)); if (k > .01f) magie(w, i == 0 ? 0 : 1, face(Y, ZB + 4.5f + i * 1.5f, (i == 1 ? -1 : 1) * t * .35f), (i == 1 ? 17 : 25) * k * (1 + .05f * fe), (.5f + .6f * fe) * k); }
			float ks = S(TM, TM + .6f, t) * (1 - S(9.6f, 10, t)); magie(w, 0, couche(0, .08f, ZB, -t * .2f), .01f + 30 * ks, .55f * ks + .4f * fe);
			// les fils tirés entre les doigts et l'eau, puis la pluie qui remonte
			float kf = S(TP, TP + .3f, t) * (1 - S(TO - .5f, TO - .1f, t)); if (kf > .01f) for (Vector3f[] b : bouts) for (int i = 0; i < 5; i++) { Vector3f p = b[i], q = V(p.x * 1.35f, 0, p.z - 2 - i * .8f), u = p; for (int j = 1; j <= 14; j++) { float k = j / 14f; Vector3f v = p.lerp(q, k, new Vector3f()); v.x += .25f * sin(k * 9 + t * 5 + i) * sin(k * PI); seg(w, u, v, .07f, .07f, .6f, .85f, 1, kf * .8f, kf * .8f); u = v; } }
			pluie(e, w, t, 520, 30, plu, -1, .62f, .82f, 1);
			for (int i = 0; i < 3; i++) { float a = t - EC[i]; if (a < 0 || a > .42f) continue; float al = (1 - a / .42f) * ((int) (a * 40) % 3 == 1 ? .5f : 1); int g = (int) (a * 22); for (int k = 0; k < 5; k++) SceneGardien.foudre(w, bouts[1][k], bouts[0][(k * 2 + i) % 5], i * 9 + k * 3 + g, al * .9f, .68f, .45f, 1, 2.2f, .45f, 12); SceneGardien.foudre(w, V((i - 1) * 26, 58, ZB + 26), V((i - 1) * 7, Y + 3.5f, ZB), i * 7 + g, al, .7f, .5f, 1, 7, 1.4f, 18); SceneGardien.foudre(w, V(0, Y - 3.6f, ZB), V((i - 1) * 9, 0, ZB - 3), i * 5 + g + 80, al * .8f, .6f, .8f, 1, 2, .5f, 14); }
			float kr = S(TB, TB + .5f, t) * (1 - S(TL, TL + .8f, t)); if (kr > .01f) for (int i = 0; i < 36; i++) { float a = i / 36f * TAU + t * .3f, r = 8.6f + .5f * sin(i * 3); rune(w, i, cos(a) * r, Y + sin(a) * r, ZB + 4, .95f, .8f, .75f, 1, kr * (.5f + .5f * sin(t * 3 + i))); }
			ondes(e, w, t, 1.2f, .56f, .61f, 1, new float[] {TB + .3f, 0, ZB, 26}, new float[] {TP + .15f, 0, ZB, 34}, new float[] {EC[0], 0, ZB, 30}, new float[] {EC[1], 0, ZB, 30}, new float[] {EC[2], 0, ZB, 30}, new float[] {TL + .1f, 0, ZB, 60}, new float[] {TL + .25f, 0, ZB, 46}); eclats(e, w, ETI, t, .85f, .95f, 1, .45f, .45f, 1, .05f);
		}
		/** La bulle de verre et son petit ciel ; lâchée, elle monte et devient une lune. */
		private static void bulle(Toile w, float t, float fe, float be, float or, float plu, float fin, float sec, float cri) {
			float kb = surgit(t, TB + .05f, .55f), yb = Y + .2f * sin(t * 1.4f) + out(sec) * 34, zb = ZB + sec * 20, rb = 3.9f * (1 + .04f * sin(t * 3) - .1f * cri + .12f * fe) * kb, k0 = rb / 3.9f, kl = S(.35f, 1, sec);
			if (kb > .01f && sec < .99f) { verre(w, yb, zb, rb, (1 + 1.5f * fe) * (1 - S(.5f, 1, sec)) * (1 - fin)); halo(w, 0, yb, zb + 1, (13 + 16 * fe + 8 * be) * kb * (1 - sec), .5f, .55f, 1, .32f + .5f * fe);
				if (sec < .7f) for (int i = 0; i < 3; i++) { float[] c = {i == 0 ? .56f : i == 1 ? .718f : .93f, i == 0 ? .847f : i == 1 ? .608f : .957f, 1}; rond(w, m().translate(0, yb, zb).rotateX(t * (.5f + .2f * i) + i).rotateY(t * (.7f - .3f * i) + i * 2), rb * (1.12f + .11f * i), .04f * rb, 64, c[0], c[1], c[2], .8f * (1 - S(.3f, .7f, sec))); }
				if (kb > .3f && sec < .6f) { float o = Math.max(be, S(TL - .1f, TL + .4f, t)), cr = L(.5f, 1, o) - .2f * or, cg = L(.5f, 1, o) - .25f * or, cb = L(.68f, 1, o) - .1f * or; Matrix4f n = m();
					for (int i = 0; i < 150; i++) { float h = (float) Math.sqrt(i / 150f) * 3, a0 = i * 2.4f, s = .35f + hs(i * 3.3f) * .35f, r = Math.min(3.2f, h + o * 1.9f * (.5f + hs(i * 5.1f))), a = a0 + t * .35f + o * 1.2f, y = Math.min(.5f + (sin(h * 3 + a0) * .5f + .5f) * .7f + hs(i * 7.7f) * .25f, (float) Math.sqrt(Math.max(.05f, 11.5f - r * r)) * .85f), l = s * k0 * (1 - .45f * o) * 1.3f; boite(w, M.VOXEL, n.translation(cos(a) * r * k0, yb + y * k0, zb + sin(a) * r * k0).scale(l, s * .6f * k0, l), cr, cg, cb, .12f + .6f * fe, .12f + .5f * fe, .24f + .8f * fe); }
					sphere(w, V(.9f * k0, yb + 1.9f * k0, zb + .9f), .62f * k0, 1, .957f, .945f, 1); halo(w, .9f * k0, yb + 1.9f * k0, zb + .6f, k0 * (1.5f + 3.5f * o), .8f, .72f, 1, .3f + .6f * o); Vector3f p = new Vector3f(); float r = 3.1f * k0, y = yb - 1.9f * k0; for (int i = 0; i < 40; i += 2) for (int k = 0; k < 4; k++) { float a = (i + k - 1) / 40f * TAU; w.s(M.VOXEL_T, k == 0 ? 0 : cos(a) * r, y, zb + (k == 0 ? 0 : sin(a) * r), 0, 0, .165f, .184f, .48f, .75f); }
					if (plu > .01f) for (int i = 0; i < 44; i++) { float a = i * 2.4f, q = 2.6f * (float) Math.sqrt(i / 44f), v = -1.9f + (t * 1.4f + hs(i)) % 1 * 2.5f; trace(w, cos(a) * q, yb + v, zb + sin(a) * q, cos(a) * q, yb + v + .35f, zb + sin(a) * q, .03f, .01f, .7f, .9f, 1, plu, 0); } } }
			if (kl > .01f) { SceneCapitaleEcho.boule(w, 0, yb, zb, 3.9f + 4.2f * kl, .5f, 1, kl * (1 - fin)); halo(w, 0, yb, zb + 2, 42 * kl, .655f, .61f, 1, .65f * kl * (1 - fin)); }
		}
		/** Le verre : il ne se voit que sur son bord et dans un reflet. */
		private static void verre(Toile w, float y, float z, float r, float o) {
			if (o <= .01f) return; int N = 40, K = 24; Vector3f n = new Vector3f(), v = new Vector3f(), b = new Vector3f(), c = V(0, y, z); w.oeil.sub(c, b).normalize(); Vector3f re = b.mul(.6f, new Vector3f()).fma(-.5f, w.droite).fma(.7f, w.haut).normalize();
			for (int i = 0; i < N; i++) for (int k = 0; k < K; k++) { float am = (i + .5f) / N * TAU, bm = ((k + .5f) / K - .5f) * PI; n.set(sin(am) * cos(bm), sin(bm), cos(am) * cos(bm)); if (w.oeil.sub(n.x * r, y + n.y * r, z + n.z * r, v).dot(n) <= 0) continue;
				for (int q = 0; q < 4; q++) { float a = (i + (q == 1 || q == 2 ? 1 : 0)) / (float) N * TAU, h = ((k + (q > 1 ? 1 : 0)) / (float) K - .5f) * PI; n.set(sin(a) * cos(h), sin(h), cos(a) * cos(h)); float X = n.x * r, Y = y + n.y * r, Z = z + n.z * r; w.oeil.sub(X, Y, Z, v).normalize(); float f = (float) Math.pow(1 - Math.abs(n.dot(v)), 2.6) * 1.3f + .05f, s = .9f * (float) Math.pow(Math.max(0, n.dot(re)), 40); w.s(M.LUM, X, Y, Z, 0, 0, Math.min(1, (.56f * f + s) * o), Math.min(1, (.69f * f + s) * o), Math.min(1, (f + s) * o), 1); } }
		}
		/** Une main de lumière (d = 1 : la droite) : paume, avant-bras, quatre doigts, pouce. bouts reçoit le bout des cinq doigts. */
		private static void main(Toile w, int d, float t, float fe, float fin, float cri, Vector3f[] bouts) {
			float sor = out((t - TM) / 1.15f), ser = S(TB - .25f, TB + .3f, t), ouv = S(TL - .1f, TL + .55f, t), bal = S(TA - .1f, TA + .35f, t) * (1 - S(TA + .9f, TA + 1.5f, t)), pin = S(TP, TP + .3f, t) * (1 - S(TO - .4f, TO, t)), mont = S(TP + .3f, TP + 1.1f, t) * (1 - S(TO - .5f, TO - .05f, t)), x = L(10.5f, 6.3f, ser) + 2.6f * ouv - .5f * cri, y = L(-22, Y - 3.6f, sor) - 1.5f * (1 - ser) - 26 * fin * fin + 1.6f * ouv, z = ZB; int s = d == 1 ? 1 : -1, i = 1 - d;
			if (d == 1) { x += 2.2f * bal; if (t > TA - .1f) z -= 5.5f * sin(cl((t - TA + .1f) / 1.5f) * PI); y += 2.5f * bal; } y += (d == 1 ? 3.2f : 2.2f) * mont + .25f * sin(t * 1.4f + i * 2);
			float c = L(.12f, .52f, ser) + .3f * cri - .5f * ouv - .25f * bal * d + .036f * sin(t * 1.7f + i) * (1 - cri) + .25f * pin + (cri > 0 ? .03f * sin(t * 50 + i) : 0), ec = L(1.5f, .8f, ser) + 1.2f * ouv, po = L(.2f, .9f, ser) - .7f * ouv, op = Math.min(1, .42f + .5f * fe + .25f * ex(t, TB + .3f, 3));
			Matrix4f q = m().translate(s * x, y, z).rotateY(-s * (PI / 2 - 1.75f * (1 - ser) - .25f * bal - .75f * ouv)).rotateZ(s * (-.12f + .25f * (1 - ser) - .45f * ouv)).scale(1.25f).scale(s, 1, 1);
			os(w, q, 4.2f, 4.4f, 1.2f, 0, 2.4f, op); os(w, q, 3, 3.6f, 1.3f, 0, -1.4f, op); os(w, q, 3.5f, .6f, 1.6f, 0, -3.1f, op); os(w, q, 2.7f, 13, 1.25f, 0, -10, op); os(w, q, 3.2f, .4f, 1.5f, 0, -5, op);
			for (int f = -1; f < 2; f += 2) magie(w, d == 1 ? 3 : 5, new Matrix4f(q).translate(0, 2.4f, f * .75f).rotateZ(t * s), 4, 1);
			for (int n = 0; n < 4; n++) { float k = c + (n < 1 ? .35f * pin : 0); Matrix4f g = new Matrix4f(q).translate(-1.6f + n * 1.07f, 4.7f, 0).rotateX(k * 1.05f).rotateZ(-(n - 1.5f) * .13f * ec); for (int a = 0; a < 3; a++) { float h = LON[n] * (a == 0 ? 1 : a == 1 ? .85f : .7f); if (a > 0) g.translate(0, LON[n] * (a == 1 ? 1 : .85f), 0).rotateX(k * (a == 1 ? 1.25f : .8f)); os(w, g, .88f - .07f * a, h * .94f, .95f - .1f * a, 0, h / 2, op); } bouts[n] = g.transformPosition(0, LON[n] * .72f, 0, new Vector3f()); }
			Matrix4f g = new Matrix4f(q).translate(-2.1f, 1.3f, .2f).rotateX(po * .7f).rotateZ(.95f - .35f * po); os(w, g, 1, 2.1f, 1.05f, 0, 1, op); g.translate(0, 2.1f, 0).rotateX(po * .5f).rotateZ(-.3f); os(w, g, .9f, 1.7f, .95f, 0, .85f, op); bouts[4] = g.transformPosition(0, 1.7f, 0, new Vector3f());
		}
		/** Un os de la main : un cœur sombre, une peau de lumière, des arêtes claires. */
		private static void os(Toile w, Matrix4f g, float l, float h, float p, float x, float y, float op) {
			bloc(w, M.VOXEL, g, l, h, p, x, y, 0, IM, EI); lueur(w, M.LUM, en(g, x, y, 0, l * 1.1f, h * 1.03f, p * 1.12f), false, .357f * op, .33f * op, .847f * op, 1);
			Vector3f[] c = new Vector3f[8]; for (int i = 0; i < 8; i++) c[i] = g.transformPosition(x + ((i & 1) == 0 ? -.51f : .51f) * l, y + ((i & 2) == 0 ? -.505f : .505f) * h, ((i & 4) == 0 ? -.51f : .51f) * p, new Vector3f()); for (int i = 0; i < 8; i++) for (int b = 1; b < 8; b <<= 1) if ((i & b) == 0) seg(w, c[i], c[i | b], .035f, .035f, .81f, .886f, 1, .8f, .8f);
		}
	}

	// ============================================================ 4. L'AIGUILLE DE LUNE
	/** L'Écho ne forge pas : une aiguille de lune recoud l'armure et le katana, point par point, devant une harpe de fils. */
	public static final class Forge extends SceneAmelioration {
		public static final float TL = 1.55f, TN = 2.9f, TS = 6.45f, TE = 8.35f; private static final float ZF = CC + 7, FT = TS - .25f - TN; public static final float[] TH = {7.15f, 7.4f, 7.65f, 7.9f};
		private static final float[] CORPS = {.3f, .7f, 1.15f, 1.75f}; private static final Vector3f[] P0 = {V(6.6f, 4, ZF), V(-6.6f, 4, ZF), V(6.4f, 10.4f, ZF), V(-6.4f, 10.4f, ZF), V(0, 7.4f, ZF)};
		/** Un point de couture : où, quand, sur quelle pièce, le combientième et sur combien. */
		private record Point(Vector3f p, float t, int j, int k, int n) {}
		private static final List<Point> CO = new ArrayList<>(); private static final Vector3f[] PTF, FIL = new Vector3f[221]; private static final Eclat[] ETI;
		private static float avance(float t) { return S(0, 1, (t - TN) / FT) * .35f + cl((t - TN) / FT) * .65f; }
		static {
			List<Vector3f> p = new ArrayList<>(); List<int[]> a = new ArrayList<>(); p.add(V(-13, 15, ZF - 4)); int[] ord = {3, 2, 4, 1, 0}; float[][] lon = {{3.1f, 3.2f}, {1.6f, 1.5f}, {0, 0}, {-1.6f, -1.6f}, {-3.1f, -3.1f}}, cou = {{-1.2f, .9f}, {.2f, -.3f}, {1.3f, .8f}};
			for (int j : ord) { float[][] q = j == 4 ? lon : cou; for (int k = 0; k < q.length; k++) { p.add(V(P0[j].x + q[k][0], P0[j].y + q[k][1], ZF + (k % 2 == 1 ? 1.5f : -1.6f))); a.add(new int[] {p.size() - 1, j, k, q.length}); } } p.add(V(13, 2, ZF - 5)); PTF = p.toArray(new Vector3f[0]);
			for (int[] q : a) { float u = q[0] / (float) (PTF.length - 1), x = TN, y = TS; for (int i = 0; i < 24; i++) { float n = (x + y) / 2; if (avance(n) < u) x = n; else y = n; } Vector3f o = new Vector3f(PTF[q[0]]); o.z = ZF - .4f; CO.add(new Point(o, x, q[1], q[2], q[3])); } for (int i = 0; i < 221; i++) FIL[i] = courbe(PTF, i / 220f);
			List<Eclat> l = new ArrayList<>(); for (Point c : CO) for (int i = 0; i < 16; i++) l.add(new Eclat(c.t, 0, c.p.x, c.p.y, c.p.z, (al() - .5f) * 6, (al() - .3f) * 5, -al() * 4, -4, .5f + al() * .3f, .05f, 0)); for (int i = 0; i < 260; i++) { Vector3f o = P0[i % 5]; float r = i % 5 == 4 ? 3.4f : 1.6f, x = (al() * 2 - 1) * r, y = i % 5 == 4 ? x + (al() - .5f) : (al() * 2 - 1) * r; l.add(new Eclat(TS, 0, o.x + x, o.y + y, ZF - .3f, (al() - .5f) * 9, (al() - .3f) * 9, -al() * 7, -5, .7f + al() * .5f, .055f, 0)); }
			for (int i = 0; i < 4; i++) l.addAll(List.of(gerbe(24, TH[i] + .25f, 0, CORPS[i], 0, 2.4f, 2.6f, .03f, .6f))); l.addAll(List.of(gerbe(70, TE, -.4f, 1.3f, .5f, 4, 4, .04f, .8f))); ETI = l.toArray(new Eclat[0]);
		}
		public Forge() { super(10.6f, true, "garrison_forge_plans"); }
		@Override Jour jour(float t) { return dans(t, TR) ? lampe(new float[] {.725f, .72f, 1}, .6f + 1.1f * ex(t, TS, 2.4f), .55f, 8, -7) : super.jour(t); }
		@Override public float secousse(float t) { return Math.max(.35f * ex(t, TS, 5), .08f * ex(t, TE, 6)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float fs = ex(t, TS, 2.4f), kc = surgit(t, TL, .7f), fc = 1 - S(TS + .3f, TS + 1, t), ff = 1 - S(TS + .15f, TS + .6f, t); if (e.objet != null) for (int j = 0; j < 5; j++) piece(e, w, j, t, fs);
			if (fc > .01f) { float[][] c = {{27, 2.6f, .25f}, {20, 2.9f, -.3f}, {13, 3.2f, .5f}}; for (int i = 0; i < 3; i++) { float k = surgit(t, TL + i * .12f, .7f); if (k > .01f) magie(w, i, face(7.6f, ZF + c[i][1], c[i][2] * t), c[i][0] * k * (1 + .5f * (1 - fc)), (.42f + .6f * fs) * fc); } magie(w, 0, couche(0, .08f, ZF, t * .2f), .01f + 20 * kc * fc, .4f * fc); if (kc > .01f) harpe(w, t, fc); }
			float u = avance(t), n = u * 220, se = S(TS - .2f, TS + .05f, t), g = 1 + 2 * fs; if (t > TN && ff > .01f) for (int i = 1; i <= Math.ceil(n) && i <= 220; i++) { Vector3f a = new Vector3f(FIL[i - 1]), b = i <= n ? new Vector3f(FIL[i]) : FIL[i - 1].lerp(FIL[i], n - i + 1, new Vector3f()); a.z = L(a.z, ZF - .25f, se); b.z = L(b.z, ZF - .25f, se); float x = (i / 18f - t * 3) % 1, q = (.55f + .45f * exp(-(x < 0 ? x + 1 : x) * 3)) * ff; seg(w, a, b, .3f * g, .3f * g, .55f, .75f, 1, .1f * q, .1f * q); seg(w, a, b, .11f * g, .11f * g, .55f, .75f, 1, .5f * q, .5f * q); seg(w, a, b, .04f * g, .04f * g, 1, 1, 1, q, q); }
			if (t > TN - .05f && t < TS) { Vector3f p = courbe(PTF, u), d = pente(PTF, u); p.fma(1.2f, d); aiguille(w, m().translate(p).rotate(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z)).scale(1.35f)); halo(w, p.x, p.y, p.z, 4.5f, .81f, .88f, 1, 1); }
			if (ff > .01f) for (Point c : CO) { if (t < c.t) continue; float a = Math.min(1, (.5f + .9f * ex(t, c.t, 3) + .8f * fs) * ff); for (int s = -1; s < 2; s += 2) trait(w, V(c.p.x - .5f * s, c.p.y - .5f, c.p.z - .5f), V(c.p.x + .5f * s, c.p.y + .5f, c.p.z - .5f), .09f, .09f, .7f, .85f, 1, a, .9f, .95f, 1, a); }
			if (fs > .02f) halo(w, 0, 7.4f, ZF + 1, 34 * fs, .863f, .84f, 1, .85f * fs); halo(w, 0, 7.4f, ZF + 2, 24 * kc * fc, .56f, .486f, 1, .16f * fc);
			for (Point c : CO) onde(e, w, t, c.t, c.p.x, ZF, 7, 1, .62f, .55f, 1); ondes(e, w, t, 1, .62f, .55f, 1, new float[] {TS, 0, ZF, 40}, new float[] {TS + .15f, 0, ZF, 28}, new float[] {TE, 0, 0, 14}); for (float q : TH) onde(e, w, t, q + .25f, 0, 0, 6, 1, .62f, .55f, 1); eclats(e, w, ETI, t, .9f, .95f, 1, .5f, .45f, 1, .05f);
		}
		/** Une pièce en cinq éclats, que chaque point de couture rapproche ; elle a son reflet dans l'eau noire. */
		private static void piece(Etat e, Toile w, int j, float t, float fs) {
			boolean ar = j == 4; float th = ar ? TE - .3f : TH[j], a = S(1.15f + j * .05f, 2.5f + j * .05f, t), b = S(th - .1f, th + (ar ? .3f : .25f), t); if (b >= 1) return; float X = e.lanceur.x, Z = e.lanceur.z; Vector3f B = ar ? V(X - .42f, 1.9f, Z + .3f) : V(X, CORPS[j], Z), p = (ar ? V(X - .4f, 1.1f, Z + .4f) : new Vector3f(B)).lerp(P0[j], a); p.y += 2 * sin(a * PI) * (1 - b); p.lerp(B, b);
			Puzzle g = tenue(e, j, true); float px = (ar ? .54f : .25f) * g.pas; Vector3f[] c = new Vector3f[5], dv = new Vector3f[5]; Quaternionf[] q = new Quaternionf[5]; float[] h = new float[5];
			for (int i = 0; i < 5; i++) { float td = TS, x = i + j * 7.3f; for (Point o : CO) if (o.j == j && i * o.n / 5 == o.k) td = o.t; float u = t < td ? 1 : 1 - back((t - td) / .35f), sp = S(1.2f, 1.9f, t) * u, k = sp * (1 + .1f * sin(t * 2 + i * 2)); c[i] = g.centre(i).mul(px); dv[i] = V(c[i].x * (.55f + hs(x * 1.7f) * .4f) + (hs(x * 2.3f) - .5f) * .8f, c[i].y * (.55f + hs(x * 3.1f) * .4f) + (hs(x * 4.7f) - .5f) * .8f, (hs(x * 5.9f) - .5f) * 1.6f).mul(k); q[i] = new Quaternionf().rotateZ((hs(x * 6.1f) - .5f) * 1.7f * sp + .12f * sin(t * 1.3f + i) * sp); h[i] = ex(t, td, 3); }
			Vector3f v = new Vector3f(); Puzzle.Voxel f = (i, o) -> { int s = g.b[i]; v.set(g.x[i] * px - c[s].x, g.y[i] * px - c[s].y, 0).rotate(q[s]); o[0] = v.x + c[s].x + dv[s].x; o[1] = v.y + c[s].y + dv[s].y; o[2] = dv[s].z; o[4] = Math.min(1, .38f * h[s] + .5f * fs * (g.k[i] > 0 ? 1 : .4f) + b * .7f); };
			Matrix4f mt = m().translate(p.x, p.y + .16f * sin(t * 1.6f + j * 1.3f) * a, p.z).rotateY(.1f * sin(t + j) + b * 3).scale(L(.24f, 1, a) * L(1, ar ? .2f : .24f, b)); g.va(w, mt, px, .85f, .92f, 1, q, f); if (w.oeil.y > 0) { w.op = .22f; g.va(w, m().scale(1, -1, 1).mul(mt), px, .85f, .92f, 1, q, f); w.op = 1; }
		}
		private static void harpe(Toile w, float t, float fc) {
			for (int i = 0; i < 33; i++) { float x = (i - 16) * .72f, h = (float) Math.sqrt(Math.max(0, 12.6f * 12.6f - x * x)) * .97f, d = TL + .3f + Math.abs(i - 16) * .025f, k = S(d, d + .5f, t), yh = 7.6f + h, yb = Math.max(.05f, 7.6f - h), v = 2 * ex(t, TS, 3); for (Point c : CO) if (Math.abs(c.p.x - x) < 1.4f) v = Math.max(v, ex(t, c.t, 4)); float vb = .1f * v * sin(t * 70 + i), a = Math.min(1, (.4f + 3.2f * Math.abs(vb)) * fc); Vector3f p = V(x, yh, ZF + 2.3f);
				for (int j = 1; j <= 8; j++) { Vector3f q = V(x + vb * sin(j / 8f * PI), L(yh, yb, j / 8f * k), ZF + 2.3f); seg(w, p, q, .028f, .028f, .62f, .68f, 1, a, a); p = q; } }
		}
		private static void aiguille(Toile w, Matrix4f g) {
			float[] c = {.91f, .9f, 1}, em = {.48f, .47f, .816f}; fut(w, M.VOXEL, g, 6, .16f, 0, 2.6f, 1, c, em); bloc(w, M.VOXEL, g, .16f, 2.4f, .16f, 0, .3f, 0, c, em); tourner(w, M.VOXEL, new Matrix4f(g).translate(0, -1.1f, 0), 18, c, em, .25f, 0, .34f, -.09f, .43f, 0, .34f, .09f, .25f, 0);
			SceneCapitaleEcho.croissant(w, new Matrix4f(g).translate(-.2f, -.2f, -.06f).rotateZ(PI / 2).scale(.95f, 1.25f, 1), PLAIN, em, 1, SceneCapitaleEcho.SEC);
		}
	}
}

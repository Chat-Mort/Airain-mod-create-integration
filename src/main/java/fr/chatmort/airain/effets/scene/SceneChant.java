package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : les trois chants du solium, d'après l'aperçu validé par Liam le 31 décembre 2026. L'origine est au pied du solium, qui regarde vers +z. */
public final class SceneChant {
	private SceneChant() {}

	/** La note tient : la Prêtresse a les bras ouverts. */
	public static final float TC = 2.8f;
	private static final Eclat[] NOTE = gerbe(110, TC, 0, 2, .4f, 6, 8, .035f, .7f);
	interface Trace { void en(float k, Vector3f o); }
	private static void filet(Toile w, Trace f, float a, float b, int n, float l, float r, float g, float bl, float al) {
		if (al <= .01f || b <= a) return; Vector3f p = new Vector3f(), q = new Vector3f(); f.en(a, p); for (int i = 1; i <= n; i++) { f.en(L(a, b, i / (float) n), q); seg(w, p, q, l, l, r, g, bl, al, al); p.set(q); }
	}
	/** La portée : cinq lignes qui s'enroulent autour de lui. */
	private static void portee(float k, int j, Vector3f o) { float a = -1.2f + k * TAU * 1.7f, r = 1.9f + 2.6f * k; o.set(sin(a) * r, .55f + 3.4f * k + j * .17f + .12f * sin(k * 14 + a), cos(a) * r); }
	/** Un cercle de magie droit, face à +z, de diamètre d. */
	private static void rosace(Toile w, int n, float x, float y, float z, float d, float rot, float op) { cercle(w, n, new Matrix4f().translate(x, y, z).rotateZ(rot), d / 2, 1, op); }

	// ------------------------------------------------------------ Morgana, en lumière : pièce, largeur, hauteur, profondeur, centre, pivot
	private static final float[][] MORGANA = {{0, 8, 8, 8, 0, 28, 0, 0, 24}, {0, 9, 1.4f, 9, 0, 31.5f, 0, 0, 24}, {0, 1.4f, 4, 1.4f, 0, 34, 4, 0, 24}, {0, 1, 2.6f, 1, -3, 33.4f, 3.6f, 0, 24}, {0, 1, 2.6f, 1, 3, 33.4f, 3.6f, 0, 24}, {0, 7, 15, 2.4f, 0, 23.5f, -5, 0, 24}, {1, 8, 12, 4, 0, 18, 0, 0, 0},
		{2, 10, 5, 6, 0, 9.5f, 0, 0, 0}, {2, 13, 5, 8, 0, 4.5f, 0, 0, 0}, {2, 16, 4, 10, 0, 0, 0, 0, 0}, {3, 3, 12, 3, 5.5f, 16, 0, 5.5f, 22}, {4, 3, 12, 3, -5.5f, 16, 0, -5.5f, 22}, {3, 5, 6, 4, 5.5f, 11.5f, 0, 5.5f, 22}, {4, 5, 6, 4, -5.5f, 11.5f, 0, -5.5f, 22}};
	private static final int[] ARETES = {0, 1, 1, 3, 3, 2, 2, 0, 4, 5, 5, 7, 7, 6, 6, 4, 0, 4, 1, 5, 2, 6, 3, 7};
	private static void morgana(Etat e, Toile w, float t, float D, float f, float ap) {
		float kM = S(1.1f, TC, t) * (1 - S(D - 2.2f, D - .6f, t)) * ap, br = S(1.6f, TC, t), bas = 1.6f * (1 - S(1.1f, TC, t)), z = -Math.min(3.6f, Math.max(.2f, e.arriere - 1.4f)); if (kM < .01f) return;
		float op = .17f * kM * (1 + 1.1f * f + .12f * sin(t * 6)) + .01f, tr = Math.min(1, .55f * kM * (1 + .6f * f)); Matrix4f m = new Matrix4f(); Vector3f[] c = new Vector3f[8]; for (int i = 0; i < 8; i++) c[i] = new Vector3f();
		for (float[] b : MORGANA) { m.translation(0, -bas + .12f * sin(t * 1.3f) - .2f, z).scale(4.1f).translate(b[7] / 16, b[8] / 16, 0);
			switch ((int) b[0]) { case 0 -> m.rotateZ(.04f * sin(t * 1.1f)).rotateX(-.12f - .18f * br + .04f * sin(t * 2.1f)); case 2 -> m.rotateZ(.02f * sin(t * 1.6f)); case 3 -> m.rotateZ(.35f + 1.15f * br + .05f * sin(t * 1.7f)).rotateX(-.25f); case 4 -> m.rotateZ(-.35f - 1.15f * br - .05f * sin(t * 1.7f)).rotateX(-.25f); default -> {} }
			m.translate((b[4] - b[7]) / 16, (b[5] - b[8]) / 16, b[6] / 16).scale(b[1] / 16, b[2] / 16, b[3] / 16); lueur(w, M.LUM, m, false, .35f * op, .36f * op, .91f * op, 1);
			for (int i = 0; i < 8; i++) m.transformPosition((i & 1) - .5f, (i >> 1 & 1) - .5f, (i >> 2) - .5f, c[i]); for (int i = 0; i < 24; i += 2) seg(w, c[ARETES[i]], c[ARETES[i + 1]], .022f, .022f, .66f, .75f, 1, tr, tr); }
		for (int i = -1; i < 2; i += 2) halo(w, i * .5f, 7.15f - bas, z + 1.2f, .9f + 1.6f * f, .81f, .9f, 1, .95f * S(TC - .5f, TC - .1f, t) * kM);
		float ka = S(1.7f, TC + .1f, t) * kM; rosace(w, 0, 0, 6.7f, Math.max(z - 1.1f, .6f - e.arriere), 8.6f * ka, -t * .16f, (.6f + .5f * f) * ka);
	}

	/** L'ouverture : eau noire, cercles, souffles, portée de runes, la Prêtresse géante. ap : présence de Morgana. */
	static void chant(Etat e, Toile w, float D, float ap) {
		float t = e.t, f = ex(t, TC, 2.6f), fin = 1 - S(D - 1.5f, D - .2f, t), ke = out((t - .2f) / 1.6f); Vector3f p = new Vector3f();
		if (ke * fin > .01f) tapis(e, w, M.EAU, 0, 0, 8.5f * ke, 0, .04f, 1, 1, 1, q -> ke * fin);
		for (int i = 0; i < 5; i++) { float a = (t * .5f + i / 5f) % 1; choc(e, w, 0, 0, .5f + a * 15, .48f, .55f, 1, .35f * (1 - a) * S(.5f, 1.5f, t) * fin); }
		for (int i = 0; i < 3; i++) { float s = out((t - .4f - .25f * i) / .6f); cercleAuSol(e, w, i, 0, 0, 5.5f * s * (1 + .12f * S(TC, TC + .4f, t)), (i % 2 == 1 ? -1 : 1) * t * (i == 0 ? .15f : i == 1 ? .26f : .45f), .08f + .01f * i, s * Math.min(1, .7f + .6f * f) * fin); }
		// la voix : des cercles qui sortent de la bouche et s'ouvrent
		if (t < TC + 1.2f) for (int i = 0; i < 6; i++) { float a = (t - .5f - i * .36f) / 1.5f; if (a > 0 && a < 1) cercle(w, 3 + i % 4, new Matrix4f().translate(0, 1.5f + a * 1.5f, .5f + a * 5.5f).rotateX(-.25f).rotateZ(t * (i % 2 == 1 ? 1.2f : -1.2f) + i), .1f + 1.7f * a, 1, .9f * S(0, .12f, a) * (1 - S(.6f, 1, a)) * (e.moi ? S(0, .3f, a) : 1)); }
		float kp = S(.7f, TC - .1f, t), ef = S(TC + .1f, TC + 1.3f, t), al = (1 - ef) * S(.7f, 1, t);
		if (al > .01f) { for (int j = 0; j < 5; j++) { int n = j; filet(w, (k, o) -> portee(k, n, o), ef * .9f * kp, kp, 80, .022f, .55f, .65f, 1, al * .8f); }
			for (int i = 0; i < 40; i++) { float k = (i / 40f + t * .035f) % 1; if (k >= kp) continue; portee(k, i * 7 % 5, p); boolean v = i % 3 == 0; rune(w, i * 5 + 2, p.x, p.y + .06f * sin(t * 7 + i) + ef * 3 * hs(i), p.z, .42f + .25f * f, v ? .72f : .62f, v ? .61f : .86f, 1, al * S(0, .05f, k) * S(0, .05f, kp - k + .02f)); } }
		morgana(e, w, t, D, f, ap);
		nappe(e, w, 0, 0, 20, .35f, .29f, 1, .25f * S(.3f, 1.3f, t) * fin + .4f * f); halo(w, 0, 1.4f, .5f, 2.4f + .4f * sin(t * 8), .54f, .49f, 1, (e.moi ? .05f : .4f) * S(.3f, 1, t) * fin);
		ondes(e, w, t, .6f, .55f, 1, TC, 0, 0, 22, TC + .13f, 0, 0, 18); etincelles(w, NOTE, t, 0, 0, 0, .85f, .85f, 1, .45f, .4f, 1, .05f); eclair(w, 0, 2.6f, .9f, 15 * f, .78f, .75f, 1, f * (e.moi ? .4f : .9f));
	}
	private static float voileC(float t, float D, float k) { return k * S(.2f, 1.4f, t) * (1 - S(D - 1.6f, D, t)); }

	// ============================================================ 5. CHANT DES ÂMES
	public static final float TF = 8, AMES_T = 3.3f, AMES_PAS = .076f;
	static final class Ames implements Scene {
		static final float D = 10.4f, PZ = 5.4f, PY = 3.1f, TT = 1.5f, TU = 1.05f; static final int N = 30;
		/** départ, x, z, écart, hauteur, phase */
		private static final float[][] AM = new float[N][6]; private static final Eclat[] E = gerbe(130, TF, 0, 1.6f, .4f, 8, 6, .035f, .8f);
		static { for (int i = 0; i < N; i++) { float a = al() * TAU, r = 8 + al() * 5; AM[i] = new float[] {AMES_T + i * AMES_PAS, sin(a) * r, PZ + 3 + Math.abs(cos(a)) * r * .7f, (al() - .5f) * 1.6f, (al() - .5f) * 1.6f, al() * TAU}; } }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return voileC(t, D, .55f); }
		@Override public float secousse(float t) { return coups(t, new float[] {TC, .3f, 5}, new float[] {TF, .34f, 4.5f}); }
		private static void entre(float[] q, float k, Vector3f o) { k = cl(k); float e = S(0, 1, k), r = (1 - e) * 1.4f, a = q[5] + k * 8, d = (float) Math.pow(1 - e, 1.5); o.set(q[1] * d + q[3] * e + cos(a) * r * S(0, .3f, k), L(.1f, PY + q[4], S(0, .7f, k)) + sin(a) * r * .5f * S(0, .3f, k), L(q[2], PZ, e)); }
		private static void sort(float[] q, float k, float s, Vector3f o) { k = cl(k); float e = k * k * (2 - k), b = sin(k * PI); o.set(L(q[3], 0, e) + s * 2.4f * b, L(PY + q[4], 1.25f, e) + (.8f + q[4] * .4f) * b, L(PZ, .35f, e)); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, TF, 2.6f), ar = 0, pas = 0; for (float[] q : AM) { ar = Math.max(ar, ex(t, q[0] + TT + TU, 9)); pas = Math.max(pas, ex(t, q[0] + TT, 10)); } chant(e, w, D, 1); Vector3f p = new Vector3f(), v = new Vector3f(), r = new Vector3f(); Matrix4f m = new Matrix4f();
			// le passage : trois cercles dressés, un cœur noir, une lueur
			float k = back((t - TC) / .6f) * (1 - S(7.5f, TF, t)); if (k > .01f) { m.translation(0, PY, PZ - .2f).scale(1.5f * k); for (int i = 0; i < 24; i++) for (int c = 0; c < 4; c++) { float a = (i + (c == 2 ? 1 : c == 3 ? 1 : 0)) / 24f * TAU, d = c == 1 || c == 2 ? 1 : 0; m.transformPosition(cos(a) * d, sin(a) * d, 0, p); w.s(M.OMBRE, p.x, p.y, p.z, .5f, .5f, .015f, .008f, .05f, .75f); }
				halo(w, 0, PY, PZ, (3.4f + 1.8f * pas) * k, .72f, .63f, 1, (.3f + .6f * pas) * cl(k)); float[] d = {6, 5.2f, 4.4f}, tr = {.3f, .5f, .9f}; for (int i = 0; i < 3; i++) rosace(w, i, 0, PY, PZ - .05f * i, k * d[i] * (1 + .05f * pas), (i % 2 == 1 ? -1 : 1) * t * tr[i], Math.min(1, .75f + .4f * pas) * cl(k)); }
			for (int i = 0; i < N; i++) { float[] q = AM[i]; float a = (t - q[0]) / TT, b = (t - q[0] - TT) / TU;
				if (a > 0 && a < 1.18f) { entre(q, a, p); if (a < 1) { entre(q, a - .02f, v); halo(w, p.x, p.y, p.z, 1.5f * S(0, .1f, a), .81f, .77f, 1, .35f); float s = 1 - .35f * S(.8f, 1, a), o = .4f * S(0, .1f, a); v.sub(p).negate(); m.translation(p); if (v.lengthSquared() > 1e-8f) m.rotateTowards(v.normalize(), new Vector3f(0, 1, 0)); m.scale(s);
						lueur(w, M.LUM, en(m, 0, 0, 0, .34f, .36f, .3f), false, .54f * o, .56f * o, o, 1); lueur(w, M.LUM, en(m, 0, -.3f, -.12f, .24f, .3f, .2f), false, .54f * o, .56f * o, o, 1); lueur(w, M.LUM, en(m, 0, -.55f, -.28f, .14f, .26f, .12f), false, .54f * o, .56f * o, o, 1); }
					v.set(p); for (int j = 1; j < 16; j++) { float h = a - j * .022f; if (h < 0) break; entre(q, h, r); float o = (1 - j / 16f) * (a > 1 ? 1 - (a - 1) / .18f : 1); seg(w, v, r, .07f * o, .065f * o, .5f, .47f, 1, .75f * o, .75f * o); v.set(r); } }
				// chacune se dédouble en deux éclats d'expérience
				if (b > 0 && b < 1.2f) for (int s = -1; s < 2; s += 2) { sort(q, b, s, p); if (b < 1) { float o = pres(e, w, p); halo(w, p.x, p.y, p.z, .85f + .2f * sin(t * 20 + i), .72f, 1, .35f, o); seg(w, p, v.set(p).add(0, .001f, .08f), .09f, .09f, .9f, 1, .5f, o, o); } v.set(p); for (int j = 1; j < 13; j++) { float h = b - j * .03f; if (h < 0) break; sort(q, h, s, r); float o = (1 - j / 13f) * (b > 1 ? 1 - (b - 1) / .2f : 1) * pres(e, w, r); seg(w, v, r, .07f * o, .06f * o, .6f, 1, .25f, .9f * o, .8f * o); v.set(r); } } }
			// le passage se referme en couronne, puis la vague de runes
			float kc = S(7.7f, TF + .1f, t) * (1 - S(D - 1.6f, D - .6f, t)); cercle(w, 2, aPlat(0, 2.35f, 0, t), L(2.5f, 1.3f, S(7.7f, TF + .1f, t)) * kc, 1, .9f * kc);
			float b = t - TF; if (b > 0 && b < 1.7f) for (int i = 0; i < 44; i++) { float a = i / 44f * TAU + (i % 2 == 1 ? .3f : -.3f) * b, d = .8f + b * (10 + i % 3 * .6f); boolean x = i % 3 == 0; rune(w, i * 3 + 1, sin(a) * d, .7f + i % 3 * .6f + .2f * sin(t * 6 + i), cos(a) * d, .65f, x ? .72f : .62f, x ? .61f : .86f, 1, 1 - S(.8f, 1.7f, b)); }
			ondes(e, w, t, .6f, .55f, 1, TF, 0, 0, 24, TF + .14f, 0, 0, 18); if (!e.moi || b > .14f) etincelles(w, E, t, 0, 0, 0, .9f, 1, .7f, .5f, .6f, 1, .05f); eclair(w, 0, 1.3f, .6f, 3 * ar + 13 * f, .85f, 1, .69f, Math.max(.5f * ar, f) * (e.moi ? .3f : 1));
		}
	}

	// ============================================================ 6. CHANT DE CROISSANCE
	/** La graine touche l'eau (TG), trois battements, puis la floraison (FL). */
	public static final float TG = 3.65f, FL = 6.95f; public static final float[] BAT = {3.7f, 4.75f, 5.8f};
	static final class Croissance implements Scene {
		static final float D = 11;
		/** Branches : départ, bout, direction, largeur, battement. Feuilles : place, taille, instant, éclosion, couleur, angle. */
		private static final java.util.List<float[]> BR = new ArrayList<>(); private static final float[][] FE, FI = new float[60][5], PE = new float[130][6], CI; private static final Eclat[][] E = {gerbe(60, TG, 0, .2f, 0, 4, 6, .035f, .6f), gerbe(50, BAT[0], 0, 1, 0, 5, 9, .035f, .8f), gerbe(50, BAT[1], 0, 1, 0, 5, 9, .035f, .8f), gerbe(50, BAT[2], 0, 1, 0, 5, 9, .035f, .8f)};
		private static final float[][] TEINTES = {{.56f, .91f, 1}, {.72f, .61f, 1}, {1, .62f, .88f}, {.5f, .82f, 1}, {.85f, .69f, 1}}, FLEURS = {{1, .62f, .88f}, {.56f, .91f, 1}, {1, .88f, .54f}}, BLE = {{.31f, .66f, .23f}, {.49f, .78f, .29f}, {.88f, .69f, .25f}};
		private static void pousse(Vector3f p, Vector3f v, float l, float g, int n, int e, java.util.List<Vector3f> bouts) {
			Vector3f q = new Vector3f(v).mul(l).add(p); BR.add(new float[] {p.x, p.y, p.z, q.x, q.y, q.z, v.x, v.y, v.z, g, Math.min(2, e)}); if (n == 0 || g < .12f) { bouts.add(new Vector3f(q)); bouts.add(new Vector3f(p).lerp(q, .5f)); if (n == 0) return; }
			int m = n > 4 ? 2 : al() < .4f ? 3 : 2; for (int i = 0; i < m; i++) { float a = i / (float) m * TAU + al() * 1.6f; pousse(q, new Vector3f(v).add(cos(a) * .75f, .12f + al() * .2f, sin(a) * .75f + (n > 3 ? .22f : .06f)).normalize(), l * (.72f + al() * .16f), g * .7f, n - 1, e + n % 2, bouts); }
		}
		static {
			var b = new ArrayList<Vector3f>(); pousse(new Vector3f(), new Vector3f(0, 1, 0), 3.5f, .95f, 6, 0, b); FE = new float[Math.min(620, b.size() * 4)][];
			for (int i = 0; i < FE.length; i++) { Vector3f c = b.get((int) (i * 7L % b.size())); FE[i] = new float[] {c.x + (al() - .5f) * 1.9f, c.y + (al() - .4f) * 1.4f, c.z + (al() - .5f) * 1.9f, .28f + al() * .38f, BAT[2] + .3f + al() * .7f, al(), i % 5, al() * 3}; }
			for (int i = 0; i < 60; i++) { float a = al() * TAU, r = 2.2f + al() * 8.5f; FI[i] = new float[] {cos(a) * r, sin(a) * r, FL + .1f + r * .06f, .14f + al() * .12f, i % 3}; }
			for (int i = 0; i < PE.length; i++) PE[i] = new float[] {(al() - .5f) * 15, -4 + al() * 13, FL + al() * 2.4f, 9 + al() * 3, al() * 6, 2.1f + al() * 1.2f};
			var l = new ArrayList<float[]>(); for (int x = -8; x <= 8; x++) for (int z = 1; z <= 9; z++) { float r = (float) Math.hypot(x, z); if (r > 9.6f || Math.abs(x) < 1.5f && z < 9 || al() < .12f) continue; float[] c = new float[3 + 6 * 5]; c[0] = x; c[1] = z; c[2] = r; for (int i = 0; i < 6; i++) { c[3 + i * 5] = x + (i % 3 - 1) * .3f + (al() - .5f) * .2f; c[4 + i * 5] = z + (i / 3 - .5f) * .46f + (al() - .5f) * .1f; c[5 + i * 5] = .8f + al() * .35f; c[6 + i * 5] = al() * 3; c[7 + i * 5] = al() * 6; } l.add(c); } CI = l.toArray(new float[0][]);
		}
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return voileC(t, D, .5f) * (1 - .6f * S(BAT[0], FL, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {TC, .25f, 5}, new float[] {TG, .1f, 8}, new float[] {BAT[0], .14f, 5}, new float[] {BAT[1], .19f, 5}, new float[] {BAT[2], .24f, 5}, new float[] {FL, .22f, 4}); }
		private static void graine(float h, float az, Vector3f o) { h = cl(h); o.set(1.6f * sin(h * PI), L(4.2f, .1f, h * h) + 1.2f * sin(h * PI), L(1.2f, az, S(0, 1, h))); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, az = -Math.min(2.6f, Math.max(1.1f, e.arriere)), f = ex(t, FL, 2.4f), fl = ex(t, FL, 1.6f), fin = 1 - S(D - 1.3f, D - .2f, t); for (int i = 0; i < 3; i++) f = Math.max(f, ex(t, BAT[i], 3.2f) * (.55f + .12f * i)); chant(e, w, D, 1 - S(3.3f, 4.2f, t));
			Matrix4f m = new Matrix4f(); Vector3f p = new Vector3f(), q = new Vector3f(), v = new Vector3f(); float kg = (t - TC) / (TG - TC);
			if (t > TC && t < TG + .3f) { graine(kg, az, p); if (t < TG) { halo(w, p.x, p.y, p.z, 1.1f, .75f, .94f, 1, 1); halo(w, p.x, p.y, p.z, 3.4f + .6f * sin(t * 20), .5f, .85f, 1, 1); } q.set(p); for (int j = 1; j < 22; j++) { float h = Math.min(1, kg) - j * .02f; if (h < 0) break; graine(h, az, v); seg(w, v, q, .12f * (1 - j / 22f), .12f * (1 - j / 22f), .5f, .95f, 1, 1 - j / 22f, 1 - j / 22f); q.set(v); } }
			// l'arbre de lumière : à chaque battement, tout grandit d'une taille
			float ta = .34f * out((t - BAT[0]) / .75f) + .28f * out((t - BAT[1]) / .75f) + .38f * out((t - BAT[2]) / .75f), s = ta * (.5f + .5f * fin); float[] em = c(.14f + .35f * f, .17f + .45f * f, .5f + .4f * f);
			if (t > BAT[0] && fin > .01f) { for (int i = 0; i < BR.size(); i++) { float[] b = BR.get(i); float k = b[10] == 0 ? out((t - BAT[0]) / .5f) : out((t - BAT[(int) b[10]] - .05f * (i % 4)) / .6f); if (k <= 0) continue; p.set(b[0], b[1], b[2]).mul(s); q.set(L(b[0], b[3], k), L(b[1], b[4], k), L(b[2], b[5], k)).mul(s); float l = p.distance(q), g = b[9] * s * 1.05f * k * fin;
					m.translation((p.x + q.x) / 2, (p.y + q.y) / 2, az + (p.z + q.z) / 2).rotate(new org.joml.Quaternionf().rotationTo(0, 1, 0, b[6], b[7], b[8])).scale(g, l + g * .4f, g); float n = .9f + .1f * (i % 3); boite(w, M.VOXEL, m, .42f * n, .45f * n, .84f * n, em[0], em[1], em[2]); }
				if (t > BAT[2]) for (int i = 0; i < FE.length; i++) { float[] b = FE[i]; float k = back((t - b[4]) / .35f); if (k <= 0) continue; k = Math.max(.01f, b[3] * k * (1 + .55f * back((t - FL - b[5] * .25f) / .3f)) * fin); float[] c = TEINTES[(int) b[6]];
					m.translation(b[0] + .06f * sin(t * 1.7f + i), b[1] * (.5f + .5f * fin) + .05f * sin(t * 2 + i * 2), az + b[2]).rotateXYZ(b[7], b[7] * 1.7f, b[7] * .6f).scale(k); boite(w, M.VOXEL, m, c[0] * .85f, c[1] * .85f, c[2] * .85f, .1f + .35f * fl, .07f + .3f * fl, .2f + .3f * fl); }
				for (int i = 0; i < 4; i++) { float h = i * 1.57f + t * 2, r = .8f * ta; filet(w, (k, o) -> o.set(sin(k * 9 + h) * r, k * 7.5f * ta, az + cos(k * 9 + h) * r), 0, 1, 26, .035f, .5f, 1, .9f, S(BAT[0], BAT[0] + .3f, t) * fin * .7f); } }
			for (int i = 0; i < 5; i++) { float a = i / 5f * TAU, l = 9 + 7 * ex(t, FL, 2), o = (.2f * S(BAT[2], BAT[2] + .8f, t) + .5f * ex(t, FL, 2)) * fin; float[] c = TEINTES[i]; halo(w, cos(a) * 3.2f, 10.6f + sin(i * 3) * .9f, az + 1 + sin(a) * 2.2f, l, c[0], c[1], c[2], o); }
			// les champs : trois hauteurs, trois couleurs, sur le vrai terrain
			if (t > BAT[0]) for (float[] c : CI) { float y = e.sol.y(c[0], c[1]); if (Float.isNaN(y) || Math.abs(y) > 2.2f) continue; float r = c[2] * .035f, kt = S(BAT[0] + r - .15f, BAT[0] + r + .1f, t); if (kt * fin < .02f) continue; float n = .85f + .3f * hs(c[0] * 7 + c[1]); boite(w, M.VOXEL, m.translation(c[0], y - .43f + .5f * kt * fin - .02f, c[1]).scale(.98f, .1f, .98f), .35f * n, .25f * n, .165f * n, .02f, .02f, .02f);
				float e0 = back((t - BAT[0] - r) / .35f), e1 = back((t - BAT[1] - r) / .35f), e2 = back((t - BAT[2] - r) / .35f), hh = (.3f * Math.max(0, e0) + .4f * Math.max(0, e1) + .35f * Math.max(0, e2)) * fin, g = cl(e2); float[] k = mix(mix(BLE[0], BLE[1], cl(e1)), BLE[2], g);
				for (int i = 0; i < 6; i++) { int o = 3 + i * 5; float h = hh * c[o + 2], b = .09f * sin(t * 2 + c[o] * .7f + c[o + 4] * .2f); if (h < .01f) continue; m.translation(c[o], y + .06f + h / 2, c[o + 1]).rotateXYZ(b, c[o + 3], b).scale(.055f, h, .055f); boite(w, M.VOXEL, m, k[0], k[1], k[2], .05f + .2f * f, .1f + .3f * f, .04f + .1f * f);
					if (g > .02f) { m.translation(c[o] + b * h * .5f, y + .06f + h, c[o + 1] - b * h * .4f).rotateXYZ(b, c[o + 3], b).scale(.11f * g, .34f * g, .11f * g); boite(w, M.VOXEL, m, .91f, .72f, .29f, .13f, .08f, .01f); } } }
			for (float[] o : FI) { float k = back((t - o[2]) / .3f) * fin, y = haut(e, o[0], o[1]); if (t < o[2] || k <= 0) continue; float[] c = FLEURS[(int) o[4]]; boite(w, M.VOXEL, m.translation(o[0], y + .35f + .2f * k, o[1]).rotateY(o[0]).scale(o[3] * k * 1.5f, o[3] * .7f * k, o[3] * k * 1.5f), c[0], c[1], c[2], .22f, .14f, .3f); }
			if (t > FL) for (float[] o : PE) { float a = t - o[2], y = o[3] - o[5] * a; if (a <= 0 || y < .05f) continue; m.translation(o[0] + .5f * sin(a * 2 + o[4]), y, o[1] + .4f * cos(a * 1.6f + o[4])).rotate(axe(a * 3 + o[4], .55f, .77f, .33f)).scale(.17f, .03f, .17f); boite(w, M.VOXEL, m, 0, 0, 0, 1, .75f, .93f); }
			ondes(e, w, t, .5f, .94f, .78f, TG, 0, az, 14, BAT[0], 0, az, 26, BAT[0] + .12f, 0, az, 20, BAT[1], 0, az, 26, BAT[1] + .12f, 0, az, 20, BAT[2], 0, az, 26, BAT[2] + .12f, 0, az, 20, FL, 0, 0, 28);
			for (Eclat[] l : E) etincelles(w, l, t, 0, 0, az, .8f, 1, .95f, .3f, .8f, .7f, .05f); eclair(w, 0, 2.4f, az + 1.4f, 15 * f, .66f, .94f, .88f, .8f * f * (e.moi ? .6f : 1));
		}
	}

	// ============================================================ 7. CHANT DE RÉSONANCE
	/** Les trois notes, la source qui se dédouble (TS2), la pluie (TE). */
	public static final float[] NOTES = {3.55f, 4.05f, 4.55f}; public static final float TS2 = 6.6f, TE = 7.7f;
	static final class Resonance implements Scene {
		static final float D = 10.4f; private static final float[][] DP = {{-4.6f, 4.4f, 4.6f, .9f}, {4.6f, 4.4f, 4.6f, -.9f}, {0, -6.4f, 8.4f, 0}}; private static final Vector3f C = new Vector3f(0, 3.6f, 5);
		private static final Eclat[] E = gerbe(190, TE, 0, 3.6f, 5, 9, 5, .04f, .9f); private static final Motte[] MO = new Motte[60]; private static final float[][] GO = new float[150][5];
		static { for (int i = 0; i < 60; i++) { float[] p = DP[i % 3]; float a = al() * TAU; MO[i] = new Motte(2.9f + i % 3 * .1f, p[0] + cos(a) * .5f, .1f, p[1] + sin(a) * .5f, cos(a) * 3, 2 + al() * 4, sin(a) * 3, .08f + al() * .13f, al() * 9, 1 + al() * .4f, 1); }
			for (int i = 0; i < 150; i++) { float a = al() * TAU, r = 2 + al() * 8; GO[i] = new float[] {TE + al() * .25f, cos(a) * r, 5 + sin(a) * r * .8f, i % 2 == 1 ? 1 : -1, 2 + al() * 3}; } }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return voileC(t, D, .55f); }
		@Override public float secousse(float t) { return coups(t, new float[] {TC, .25f, 5}, new float[] {NOTES[0], .16f, 6}, new float[] {NOTES[1], .16f, 6}, new float[] {NOTES[2], .16f, 6}, new float[] {TS2, .22f, 5}, new float[] {TE, .4f, 4.5f}); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, TE, 2.6f), fs = ex(t, TS2, 3), fin = 1 - S(D - 1.3f, D - .2f, t), jo = S(4.9f, 5.3f, t) * (1 - S(TE - .1f, TE, t)); chant(e, w, D, 1 - .75f * S(3, 3.8f, t)); Matrix4f m = new Matrix4f(), q = new Matrix4f(); Vector3f A = new Vector3f(), B = new Vector3f(), u = new Vector3f(), v = new Vector3f();
			for (int i = 0; i < 3; i++) { float[] d = DP[i]; float h = 2.9f + i * .1f, k = back((t - h) / .45f) * fin, H = d[2], en = ex(t, NOTES[i], 1.1f) + .35f * jo, b = ex(t, NOTES[i], 4), z = i == 2 ? -Math.min(6.4f, Math.max(2.2f, e.arriere - .8f)) : d[1]; if (k <= .02f) continue;
				float[] co = {.54f, .48f, .94f}, em = c(.2f + .7f * b + .15f * jo, .14f + .6f * b + .15f * jo, .55f + .45f * b + .2f * jo); float sol = Math.min(0, haut(e, d[0], z)); m.translation(d[0], sol - H * 1.1f * (1 - k), z).rotateY(d[3]); w.op = .93f;
				fut(w, M.VOXEL, m, 6, .32f, .2f, .8f, -.05f, co, em);
				// le coude du diapason, puis ses deux branches qui vibrent
				for (int j = 0; j < 6; j++) { float a0 = PI + j / 6f * PI, a1 = a0 + PI / 6, x0 = cos(a0) * .62f, y0 = sin(a0) * .62f, x1 = cos(a1) * .62f, y1 = sin(a1) * .62f; q.set(m).translate((x0 + x1) / 2, 1.25f + (y0 + y1) / 2, 0).rotateZ((a0 + a1) / 2).scale(.46f, .4f, .46f); boite(w, M.VOXEL, q, co[0], co[1], co[2], em[0], em[1], em[2]); }
				for (int s = -1; s < 2; s += 2) { q.set(m).translate(s * .62f, 1.2f, 0).rotateZ(s * (.012f + .05f * en * sin(t * (58 + i * 9)))); tourner(w, M.VOXEL, new Matrix4f(q).rotateX(-PI / 2), 6, co, em, 0, 0, .27f, 0, .2f, H - 1.2f, 0, H - .7f); } w.op = 1;
				halo(w, d[0], H * .62f, z, (3 + 7 * b) * Math.max(0, k), .66f, .6f, 1, (.22f + .7f * b) * cl(k)); cercleAuSol(e, w, 3 + i, d[0], z, 1.3f * k * (1 + .2f * b), t * (i % 2 == 1 ? -.8f : .8f), .11f, cl(k) * (.7f + .4f * b));
				for (int j = 0; j < 5; j++) { float a = t - NOTES[i] - j * .16f; if (a > 0 && a < 1.1f) rond(w, q.translation(d[0], H * .62f, z).rotateX(PI / 2 + .25f * sin(j * 2 + i)).rotateY(.2f * cos(j * 3)), .6f + a * 3, .03f, 40, .66f, .72f, 1, (1 - a / 1.1f) * .75f); }
				// l'onde stationnaire jusqu'au centre
				float ko = S(NOTES[i] + .25f, NOTES[i] + .75f, t) * (1 - S(TE - .1f, TE + .1f, t)); if (ko > .01f) { A.set(d[0], H * .62f, z); C.sub(A, v); u.set(-v.z, 0, v.x).normalize(); float ph = sin(t * (26 + i * 5)) > 0 ? 1 : .75f; float[][] cl3 = {{.75f, .65f, 1}, {.4f, .75f, 1}, {1, .95f, 1}};
					for (int s = 0; s < 3; s++) { float am = .42f * (1 - s * .32f) * (.35f + .65f * Math.abs(sin(t * 9))) * (1 + .5f * b), dep = s > 0 ? PI : 0; filet(w, (x, o) -> { float a = sin(x * PI) * am * sin(x * PI * 7 + dep) * ph; o.set(A.x + v.x * x + u.x * a * .3f, A.y + v.y * x + a, A.z + v.z * x + u.z * a * .3f); }, 0, ko, 54, .05f - .012f * s, cl3[s][0], cl3[s][1], cl3[s][2], .9f); } } }
			// la sphère de source gonfle à chaque note, puis se sépare en deux
			float r0 = 0; for (int i = 0; i < 3; i++) r0 += (i == 2 ? .44f : .38f) * S(NOTES[i] + .6f, NOTES[i] + 1.1f + (i == 2 ? .1f : 0), t); float dv = t > TS2 ? Math.max(0, back((t - TS2) / .7f)) : 0, pre = S(5.7f, TS2, t) * (1 - S(TS2 + .1f, TS2 + .8f, t)), ec = 1 - S(TE - .06f, TE + .05f, t), an = t > TS2 ? (t - TS2) * 1.2f : 0;
			if (r0 > .02f && ec > .01f) for (int i = 0; i < (t > 5.7f ? 2 : 1); i++) { float s = i == 1 ? 1 : -1, x = t > 5.7f ? s * (.35f * pre * S(5.9f, TS2, t) + 1.75f * dv) : 0, X = C.x + x * cos(an), Y = C.y + .1f * sin(t * 2.3f + i * 2), Z = C.z + x * sin(an);
				source(w, X, Y, Z, r0 * (1 + .35f * pre) * (1 - .12f * pre) * ec, r0 * (1 - .18f * pre) * ec, r0 * ec, t + i * 3, .4f + 1.8f * pre + 1.2f * S(TE - .4f, TE, t), t < TS2 && t > 5.7f ? .62f : 1); halo(w, X, Y, Z, 4.6f * r0 + 3 * fs, .35f, .55f, 1, .45f + .4f * fs);
				if (t > TS2) cercle(w, 1 + i, m.translation(X, Y, Z).rotateX(-PI / 2 + .35f * s).rotateZ(t * 2 * s), 2 * S(TS2, TS2 + .4f, t), 1, .85f * ec); }
			// la pluie de source, puis les ruisseaux qui rejoignent les diapasons
			for (int i = 0; i < GO.length; i++) { float[] o = GO[i]; float a = t - o[0], k = a / .95f; if (a <= 0) continue;
				if (k < 1) { goutte(e, o, k, A); goutte(e, o, k - .07f, B); w.ruban(B, A, .02f, .075f, 0, 0, 0, .6f, .9f, 1); } else { float[] d = DP[i % 3]; float dz = i % 3 == 2 ? -Math.min(6.4f, Math.max(2.2f, e.arriere - .8f)) : d[1], h = S(0, 1, (k - 1) / 1.3f); if (h >= 1) continue; ruisseau(e, o, d[0], dz, h, i, A); for (int j = 1; j < 7; j++) { ruisseau(e, o, d[0], dz, h - j * .035f, i, B); seg(w, B, A, .06f * (1 - j / 7f), .07f * (1 - (j - 1) / 7f), .4f, .75f, 1, (1 - j / 7f) * fin, (1 - (j - 1) / 7f) * fin); A.set(B); } } }
			for (Motte d : MO) if (motte(d, t, 0, 0, 0, m)) boite(w, M.VOXEL, m, .02f, .015f, .05f, .06f, .045f, .18f);
			ondes(e, w, t, .54f, .61f, 1, 2.95f, -4.6f, 4.4f, 6, 3.05f, 4.6f, 4.4f, 6, 3.15f, 0, -6.4f, 6, NOTES[0], -4.6f, 4.4f, 14, NOTES[1], 4.6f, 4.4f, 14, NOTES[2], 0, -6.4f, 14, TS2, 0, 5, 16, TE, 0, 5, 28, TE + .13f, 0, 5, 20);
			etincelles(w, E, t, 0, 0, 0, .8f, .95f, 1, .3f, .5f, 1, .05f); eclair(w, C.x, C.y, C.z, 17 * f + 7 * fs, .72f, .82f, 1, Math.max(f, .8f * fs));
		}
		private static void goutte(Etat e, float[] o, float k, Vector3f r) { k = cl(k); r.set(L(o[3] * 1.75f, o[1], k), L(C.y, haut(e, o[1], o[2]) + .08f, k) + o[4] * 2.4f * k * (1 - k), L(C.z, o[2], k)); }
		private static void ruisseau(Etat e, float[] o, float x, float z, float k, int i, Vector3f r) { k = cl(k); float X = L(o[1], x, k) + .35f * sin(k * 9 + i), Z = L(o[2], z, k) + .35f * cos(k * 7 + i) * (1 - k); r.set(X, haut(e, X, Z) + .13f, Z); }
		/** Une sphère d'eau lumineuse : vagues de couleur et bord clair. */
		private static void source(Toile w, float x, float y, float z, float rx, float ry, float rz, float t, float v, float o) {
			int A = 30, B = 18; float[][] c = new float[(A + 1) * (B + 1)][6]; Vector3f n = new Vector3f(), d = new Vector3f();
			for (int j = 0; j <= B; j++) for (int i = 0; i <= A; i++) { float a = i / (float) A * TAU, b = (j / (float) B - .5f) * PI, px = cos(a) * cos(b), py = sin(b), pz = sin(a) * cos(b), g = 1 + v * .09f * sin(py * 9 + t * 22) + .03f * sin(px * 6 + t * 4); float[] q = c[j * (A + 1) + i]; q[0] = x + px * g * rx; q[1] = y + py * g * ry; q[2] = z + pz * g * rz;
				d.set(w.oeil).sub(q[0], q[1], q[2]).normalize(); float s = n.set(px, py, pz).dot(d), k = (float) Math.pow(1 - Math.min(1, Math.abs(s)), 1.6), bl = .5f + .5f * sin(py * 7 + 3 * sin(px * 3 + t * 2) + t * 5), h = .35f + .25f * bl; q[3] = Math.min(1, (L(.12f, .35f, bl) * h + .84f * k) * o); q[4] = Math.min(1, (L(.2f, .85f, bl) * h + .9f * k) * o); q[5] = Math.min(1, (L(.85f, 1, bl) * h + 1.2f * k) * o); }
			for (int j = 0; j < B; j++) for (int i = 0; i < A; i++) { int s = j * (A + 1) + i; float am = (i + .5f) / A * TAU, bm = ((j + .5f) / B - .5f) * PI; if (d.set(w.oeil).sub(c[s][0], c[s][1], c[s][2]).dot(cos(am) * cos(bm), sin(bm), sin(am) * cos(bm)) < 0) continue; for (int k : new int[] {s, s + 1, s + A + 2, s + A + 1}) w.s(M.LUM, c[k][0], c[k][1], c[k][2], 0, 0, c[k][3], c[k][4], c[k][5], 1); }
		}
	}
}

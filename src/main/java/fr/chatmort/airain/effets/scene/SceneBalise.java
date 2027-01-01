package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la balise consacrée, d'après l'aperçu validé par Liam le 1er janvier 2027. Six ailes de lames et de vitrail se déplient autour du phare, l'orage
 * se lève, quatre lances de foudre tombent sur quatre ombres, puis les ailes se referment. La tour (la vraie) est en (0, 0, ZT).
 */
public final class SceneBalise extends SceneAmelioration {
	public static final float ZT = 8, YP = 5.9f, TP = 1.05f, TA = 1.9f, TR1 = 3.1f, TO = 3.9f, TD = 6.9f, TF = 7.7f; public static final float[] TW = {2, 2.4f, 2.8f}, TL = {5.15f, 5.5f, 5.85f, 6.2f};
	private static final float[][] EN = {{-7.5f, 4.2f}, {7.5f, 4.2f}, {-5.4f, 14.5f}, {5.4f, 14.5f}, {-11, 9}, {11, 9}, {-2.4f, 17.5f}, {2.4f, 17.5f}}, AIL = {{.18f, .62f, 10.5f}, {.8f, 1.25f, 11.5f}, {1.5f, 2.25f, 9}}, VC = {{1, .816f, .416f}, {1, .54f, .235f}, {.88f, .255f, .227f}, {1, .624f, .353f}, {1, .94f, .753f}, {.56f, .816f, 1}}, PLU = new float[60][5];
	private static final float[] OR = {1, .9f, .66f}; private static final Eclat[] ETI;
	static {
		List<Eclat> l = new ArrayList<>(); l.addAll(List.of(gerbe(50, TP, 0, .6f, ZT - 1.6f, 4, 5, .035f, .6f))); l.addAll(List.of(gerbe(120, TA, 0, YP, ZT, 8, 7, .05f, .9f))); for (int i = 0; i < 4; i++) { l.addAll(List.of(gerbe(100, TL[i], EN[i][0], .5f, EN[i][1], 8, 10, .06f, .9f))); for (int n = 0; n < 70; n++) { float a = al() * TAU, v = 6 + al() * 12; l.add(new Eclat(TD, 0, EN[i][0], 1 + al() * 9, EN[i][1], cos(a) * v, al() * 5, sin(a) * v, -6, .6f + al() * .6f, .07f, 0)); } }
		l.addAll(List.of(gerbe(90, TF + .55f, 0, YP, ZT, 5, 4, .045f, .8f))); ETI = l.toArray(new Eclat[0]); for (float[] p : PLU) { p[0] = al() * TAU; p[1] = 2 + al() * 9; p[2] = 6 + al() * 6; p[3] = al() * 2; p[4] = al() * 9; }
	}
	public SceneBalise() { super(10, false, "sacred_netherite_plate"); }
	@Override public float voile(float t) { return .9f * S(.95f, 1.18f, t) * (1 - S(1.24f, 1.6f, t)) + .95f * S(TR + .1f, TR + .37f, t) * (1 - S(TR + .43f, TR + .9f, t)) + .2f * S(1.6f, 2.2f, t) * (1 - S(7.6f, 8.6f, t)); }
	@Override float vide(float t) { return S(1.04f, 1.2f, t) * (1 - S(TR + .4f, TR + .54f, t)); }
	private static final float[] H0 = hex(0x0c1026), H1 = hex(0x161428), B0 = hex(0x2b3358), B1 = hex(0x3a2c40);
	private static float orage(float t) { return S(TO - .3f, TO + .5f, t) * (1 - S(TD + .2f, TD + 1.2f, t)); }
	@Override float[] haut(float t) { return mix(H0, H1, orage(t)); }
	@Override float[] bas(float t) { return mix(B0, B1, orage(t)); }
	@Override float etoiles(float t) { return 1 - .8f * orage(t); }
	@Override Jour jour(float t) { float fl = fort(t, 7, TL), l = S(TA, TA + .4f, t); return new Jour(new float[] {1, .835f, .54f}, .35f * l + 2.2f * fl + 2.4f * ex(t, TD, 3) + 1.5f * ex(t, TA, 3) + .8f * ex(t, TF + .55f, 3), .15f * l + .4f * fl, YP + 1, ZT - 3); }
	@Override public float secousse(float t) { return Math.max(Math.max(.12f * ex(t, TA, 6), .5f * ex(t, TD, 4.5f)), Math.max(.22f * ex(t, TF + .55f, 5), coup(t, TL, 0, .4f, 5.5f))); }

	@Override void ouverture(Etat e, Toile w, float t) {}
	@Override void fermeture(Etat e, Toile w, float t) {
		float fa = ex(t, TA, 3), fl = fort(t, 7, TL), fd = ex(t, TD, 3), ff = ex(t, TF + .55f, 3), L1 = S(TA, TA + .4f, t) * (1 - S(9.3f, 10, t));
		// la plaque sacrée, puis la ligne d'or qui monte en vrille
		if (t < TP + .25f && e.objet != null) { float k = S(0, 1, (t - .3f) / (TP - .3f)); Vector3f p = V(e.lanceur.x - .34f, e.lanceur.y + 1.3f, e.lanceur.z + .6f).lerp(V(0, .75f, ZT - 1.6f), k); p.y += 1.6f * sin(k * PI); objet(w, e.objet.apply("airain:" + plan), m().translate(p).rotateY(k * 9).scale(L(.8f, 1.5f, k) * (1 - S(TP, TP + .25f, t))), .05f, 1, .15f, .17f, .2f); halo(w, p.x, p.y, p.z, 1.5f, .81f, .91f, 1, .55f * pres(e, w, p)); }
		float u = S(TP, TA, t), al = 1 - S(TA + .1f, TA + .7f, t); if (u > 0 && al > .01f) for (int o = 0; o < 2; o++) { Vector3f p = null; for (int i = 0; i <= 60 * u; i++) { float k = i / 60f, r = L(2.1f, .75f, k), a = k * 16 + o * PI; Vector3f q = V(sin(a) * r, .15f + k * (YP - .1f), ZT - cos(a) * r); if (p != null) { seg(w, p, q, .3f, .3f, 1, .72f, .25f, .14f * al, .14f * al); seg(w, p, q, .1f, .1f, 1, .72f, .25f, .6f * al, .6f * al); seg(w, p, q, .04f, .04f, 1, 1, .85f, al, al); } p = q; } }
		if (orage(t) > .01f && dans(t, 9)) SceneSiege.nuages(e, w, t, .92f * orage(t), .02f + .4f * S(TD, TD + 1, t), .55f + 2.2f * fl, .6f + 2.2f * fl, .95f + 2.6f * fl);
		ailes(w, t, fl, fd); rosace(w, t, fl, fd);
		// le feu du phare
		if (L1 > .01f) { halo(w, 0, YP, ZT - .4f, 1.8f * L1 + 6 * fa + 4 * fl + 5 * fd + 3 * ff, 1, .95f, .784f, .9f); halo(w, 0, YP, ZT - .2f, 6 * L1 + 12 * fa + 10 * fl + 16 * fd + 5 * ff, 1, .72f, .29f, .4f * L1); }
		for (int i = 0; i < 8; i++) ombre(w, i, t); for (int i = 0; i < 4; i++) lance(w, i, t);
		float kd = (t - TD) / .95f; if (kd > 0 && kd < 1) dome(w, 1 + 27 * out(kd), .75f * (1 - S(.3f, 1, kd)));
		if (t > 2.4f && t < 8.6f) for (float[] g : PLU) { float a = (t * .5f + g[3]) % 2, y = g[2] + 4 - a * 4.2f, x = sin(g[0] + a) * g[1], z = ZT + cos(g[0] + a) * g[1] * .7f, o = S(0, .3f, a) * (1 - S(1.5f, 2, a)) * .8f * S(2.4f, 3.2f, t) * (1 - S(7.8f, 8.6f, t)), s = .2f * sin(a * 6 + g[4]); if (y > .1f) trait(w, V(x - .16f, y - s, z), V(x + .16f, y + s, z), .01f, .07f, 1, .8f, .4f, o, 1, .95f, .75f, o); }
		// la veille : l'anneau d'or autour du phare
		float ka = surgit(t, TF + .5f, .5f) * (1 - S(9.6f, 10, t)); if (ka > .01f) for (int q = 0; q < 2; q++) { int s = q == 0 ? 1 : -1; Matrix4f m = m().translate(0, YP, ZT).rotateX(PI / 2 + .16f * s * sin(t * .9f)).rotateY(.16f * s * cos(t * .9f)).scale(ka); rond(w, m, q == 0 ? 1.5f : 1.85f, q == 0 ? .1f : .06f, 48, 1, q == 0 ? .875f : .95f, q == 0 ? .54f : .81f, 1); }
		if (ka > .5f) for (int i = 0; i < 6; i++) { float a = i / 6f * TAU + t * .8f, x = sin(a) * 1.68f, y = YP + .12f * sin(t * 2 + i), z = ZT + cos(a) * 1.68f; trace(w, x, y - .3f, z, x, y + .3f, z, .07f, .07f, 1, .94f, .7f, .9f * ka, .9f * ka); }
		ondes(e, w, t, 1, 1, .816f, .44f, new float[] {TP, 0, ZT, 12}, new float[] {TA, 0, ZT, 18}, new float[] {TW[0] + .35f, 0, ZT, 24}, new float[] {TW[1] + .35f, 0, ZT, 24}, new float[] {TW[2] + .35f, 0, ZT, 24}, new float[] {TD, 0, ZT, 40}, new float[] {TD + .14f, 0, ZT, 30}, new float[] {TF + .55f, 0, ZT, 18}); for (int i = 0; i < 4; i++) onde(e, w, t, TL[i], EN[i][0], EN[i][1], 14, 1, 1, .816f, .44f);
		eclats(e, w, ETI, t, 1, .95f, .75f, 1, .6f, .15f, .05f);
	}
	@Override void jouer(Etat e, Toile w, float t) { float fl = fort(t, 7, TL), k = S(TA, TA + .6f, t) * (1 - S(TF + .3f, TF + 1, t)); sceauEn(e, w, 0, ZT, 5.4f, k, t * .4f, .85f * k, .3f * fl); float kr = monte(t); if (kr > .01f) plat(w, M.ROSACE, m().translate(0, .05f, ZT).rotateX(-PI / 2).rotateZ(-t * .35f), 8.5f * kr, .4f * kr + .4f * fl); }

	private static float monte(float t) { return surgit(t, TR1, .6f) * (1 - S(TF, TF + .45f, t)); }
	private static void plat(Toile w, M m, Matrix4f t, float r, float a) { Vector3f p = new Vector3f(); for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; t.transformPosition(x * r, y * r, 0, p); w.s(m, p.x, p.y, p.z, .5f + x / 2, .5f - y / 2, 1, 1, 1, Math.min(1, a)); } }
	private static void rosace(Toile w, float t, float fl, float fd) { float k = monte(t); if (k <= .01f) return; plat(w, M.ROSACE, m().translate(0, YP + .2f, ZT + 1.5f).rotateY(PI).rotateZ(t * .35f), 5.25f * k, .8f + .6f * fl + .5f * fd); rg(w, m().translate(0, YP + .2f, ZT + 1.6f).rotateZ(-t * .35f).scale(k * 1.08f), 36, .13f, 4.1f, .25f, 0, .5f * fl + .6f * fd, cl(k)); }

	private static final float[] LAME = {0, 0, .34f, .5f, .4f, .72f, .16f, 1, 0, 1.04f, -.2f, .7f, -.2f, .2f}, VITRE = {.02f, .16f, .24f, .5f, .27f, .7f, .1f, .92f, -.1f, .66f, -.1f, .26f};
	/** Trois paires d'ailes : neuf lames en éventail chacune, avec leur vitrail. */
	private static void ailes(Toile w, float t, float fl, float fd) {
		float fer = S(TF, TF + .5f, t), fa = ex(t, TA, 3); if (fer >= .999f) return; float[] em = {.34f + .4f * fl + .5f * fd + .25f * fa, .21f + .3f * fl + .35f * fd + .15f * fa, .06f + .2f * fl + .15f * fd}; Vector3f p = new Vector3f();
		for (int q = 0; q < 3; q++) { float t0 = TW[q]; if (t <= t0) continue; float o = back((t - t0) / .75f), b = .05f * sin(t * 1.7f - q * .6f) * o + .1f * fd - .07f * fl, k = o * (1 - fer);
			for (int s = -1; s < 2; s += 2) { Matrix4f g = m().translate(s * .5f, YP + new float[] {.7f, .1f, -.7f}[q] * (1 - fer), ZT + .9f + q * .22f).rotateY(s * (.22f * (1 - fer) + .5f * (1 - o)));
				for (int i = 0; i < 9; i++) { float v = i / 8f, l = AIL[q][2] * (.55f + .45f * sin((.18f + .72f * (1 - v)) * PI)), a = L(PI - .05f - i * .012f, L(AIL[q][0], AIL[q][1], v) + b * (1 + i * .1f), k), h = l * L(.3f, 1, cl(o * 1.2f)) * L(1, .5f, fer), x = 1.9f * s * L(1, .4f, fer);
					Matrix4f m = new Matrix4f(g).translate(0, 0, i * .035f).rotateZ(-s * a); float[] c = new float[14]; for (int n = 0; n < 7; n++) { int z = s > 0 ? n : 6 - n; c[n * 2] = LAME[z * 2] * x; c[n * 2 + 1] = LAME[z * 2 + 1] * h; } decoupe(w, m, .063f, OR, em, c);
					float ph = ((t * .9f - i * .09f - q * .15f) % 1 + 1) % 1, op = Math.min(1, .35f + .35f * exp(-ph * 5) + .5f * ex(t, t0 + .35f, 3) + .6f * fl + .5f * fd); float[] vc = VC[(i + q * 2) % 6];
					for (int f = -1; f < 2; f += 2) for (int n = 1; n < 5; n++) for (int z = 0; z < 4; z++) { int y = z == 0 ? 0 : z == 1 ? n : n + 1; m.transformPosition(VITRE[y * 2] * x, VITRE[y * 2 + 1] * h, f * .085f, p); w.s(M.LUM, p.x, p.y, p.z, 0, 0, vc[0] * op, vc[1] * op, vc[2] * op, 1); } } } }
	}
	/** Une silhouette rouge : la vision d'un assaillant, pas un vrai ennemi. */
	private static void ombre(Toile w, int i, float t) {
		float ap = S(TO + i * .06f, TO + .5f + i * .06f, t), m = i < 4 ? TL[i] : TD + .16f; boolean mo = t > m; float k = mo ? 1 - out((t - m) / .45f) : 1; if (ap <= .02f || k <= .02f) return; float x = EN[i][0], z = EN[i][1], n = (float) Math.hypot(x, z - ZT), r = 3.6f * (1 - S(TO + .2f, 5.4f + i * .1f, t)) + (mo ? 4 * (1 - k) : 0); x += x / n * r; z += (z - ZT) / n * r;
		Matrix4f b = m().translate(x, mo ? 1.5f * (1 - k) : 0, z).rotateY((float) Math.atan2(-EN[i][0], ZT - EN[i][1])).scale(1.25f * ap * Math.max(.02f, k)); float j = mo ? 0 : .5f * sin(t * 6 + i), l = mo ? k : 0; float[] c = {.34f, .1f, .09f}, e = {.3f + .7f * l, .05f + .5f * l, .03f + .3f * l};
		partie(w, M.VOXEL, b, 8, 12, 4, 0, 18, 0, c, e, 1); partie(w, M.VOXEL, b, 8, 8, 8, 0, 28, 0, c, e, 1); for (int s = -1; s < 2; s += 2) { partie(w, M.VOXEL, new Matrix4f(b).translate(s * .375f, 1.375f, 0).rotateX(-1.45f), 4, 12, 4, 0, -5, 0, c, e, 1); partie(w, M.VOXEL, new Matrix4f(b).translate(s * .125f, .75f, 0).rotateX(s * j), 4, 12, 4, 0, -6, 0, c, e, 1); partie(w, M.VOXEL, b, 1.6f, 1.2f, .3f, s * 2, 28.5f, 4.1f, new float[] {0, 0, 0}, new float[] {1, .55f, .3f}, 1); }
		halo(w, x, 1.5f, z, 3.4f * ap * k, 1, .227f, .165f, .5f);
	}
	/** Une lance de foudre tombe du ciel sur la silhouette i. */
	private static void lance(Toile w, int i, float t) {
		float q = TL[i], x = EN[i][0], z = EN[i][1]; if (t <= q - .16f || t >= TD) return; float u = (t - q + .16f) / .16f, y = u < 1 ? L(42, -.3f, u * u) : -.3f, op = Math.min(1, .5f * (.75f + .25f * sin(t * 40 + i)) + .5f * ex(t, q, 4)); Matrix4f g = m().translate(x, y, z).rotateX(.12f * (z > ZT ? -1 : 1)).rotateY(t * 3).rotateZ(-x * .012f); float[] n = {0, 0, 0}, b = {1, .965f, .855f};
		for (int k = 0; k < 2; k++) { float s = k == 0 ? 1 : 2.1f; if (k == 0) { fut(w, M.VOXEL, g, 6, 0, .34f, 2.6f, 0, n, b); fut(w, M.VOXEL, g, 6, .1f, .1f, 9, 2.1f, n, b); fut(w, M.VOXEL, g, 6, .3f, 0, 1, 10.9f, n, b); } else { Vector3f p0 = g.transformPosition(0, 0, 0, new Vector3f()), p1 = g.transformPosition(0, 2.6f, 0, new Vector3f()), p2 = g.transformPosition(0, 11.9f, 0, new Vector3f()); seg(w, p0, p1, .05f, .7f, 1, .76f, .29f, op, op); seg(w, p1, p2, .35f, .1f, 1, .76f, .29f, op, op * .5f); } }
		for (int k = 0; k < 3; k++) bloc(w, M.VOXEL, g, 1.5f - .35f * k, .14f, .14f, 0, 2.9f + k * .5f, 0, n, b);
		float a = t - q; if (a >= 0 && a < .5f) { float al = (1 - a / .5f) * ((int) (a * 40) % 3 == 1 ? .5f : 1); int gr = (int) (a * 24) + i * 13; foudre(w, V(0, YP + .3f, ZT), V(x, 10.5f, z), gr, al, 1, .75f, .3f, 2.4f, .6f, 14); foudre(w, V(x * 1.6f, 62, z + 6), V(x, 11, z), gr + 7, al, 1, .85f, .55f, 6, 1.3f, 14); }
		if (a > .1f) for (int k = 0; k < 2; k++) { int f = (int) (t * 14); foudre(w, V(x, .4f + hs(k + i) * 6, z), V(x + (hs(k * 3 + i + f) - .5f) * 4, .1f, z + (hs(k * 5 + i + f) - .5f) * 4), f + k * 9 + i, .55f, 1, .8f, .35f, .8f, .25f, 7); }
	}
	/** Le dôme de lumière qui balaie tout. */
	private static void dome(Toile w, float r, float a) { int N = 48, K = 14; for (int i = 0; i < N; i++) for (int k = 0; k < K; k++) for (int c = 0; c < 4; c++) { float u = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) N, v = (k + (c > 1 ? 1 : 0)) / (float) K, h = v * PI / 2, q = r * cos(h); w.s(M.MUR_B, sin(u * TAU) * q, sin(h) * r * .62f, ZT + cos(u * TAU) * q, u * 20, 1 - v, 1, .85f, .54f, a); } }
}

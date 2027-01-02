package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.gerbe;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;
import static fr.chatmort.airain.effets.scene.SceneTrone.ondes;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : le premier battement du Cœur d'airain (aperçu validé) : il s'assemble en géant, bat, et des centaines d'yeux lui répondent. Origine : le joueur, tourné vers +z ; joué dans le vide. */
public final class SceneBattement implements Scene {
	public static final float D = 11.2f, T0 = .95f, TV = 2.65f, TC = 3.45f, TE = 3.95f, TM = 9.25f;
	public static final float[] TT = {1.5f, 1.75f, 2, 2.25f}, BA = {4.6f, 5.55f, 6.4f, 7.2f, 7.95f, 8.65f};
	private static final float Z = 9, SE = 5, Y = 5.6f;
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	private static final float[] HAUT = teinte(0x0a0708), BAS = teinte(0x2e1c14);
	@Override public Ciel ciel(float t) { float v = S(.1f, .7f, t) * (1 - S(D - .7f, D - .1f, t)), b = coup(t) * S(BA[0] - .03f, BA[0] + .08f, t); return new Ciel(v, HAUT, BAS, .5f * v, 0, v, new float[] {.1f + .5f * b, .06f + .3f * b, .03f + .08f * b}); }
	@Override public float secousse(float t) { float s = .4f * ex(t, T0, 5); for (float q : TT) s = Math.max(s, .1f * ex(t, q + .2f, 8)); s = Math.max(s, .55f * ex(t, TC, 5)); for (int i = 0; i < BA.length; i++) s = Math.max(s, (.34f - .03f * i) * ex(t, BA[i], 7)); return s; }
	private static float coup(float t) { float b = 0; for (float q : BA) b = Math.max(b, Math.max(ex(t, q, 5), .7f * ex(t, q + .27f, 5))); return b; }

	private static final Eclat[] E; private static final Bouffee[] VAP = new Bouffee[26]; private static final float[][] YEUX = new float[150][]; private static final Vector3f[][] VEINES = new Vector3f[22][13]; private static final float[] ONDES;
	static {
		List<Eclat[]> l = new ArrayList<>(); l.add(gerbe(110, T0, 0, .3f, Z, 9, 8, .07f, .8f)); for (int i = 0; i < 4; i++) l.add(gerbe(26, TT[i] + .2f, (i % 2 == 1 ? 1 : -1) * 1.15f, 1.3f, Z + (i > 1 ? 1 : -1) * 1.15f, 4, 5, .05f, .5f));
		l.add(gerbe(170, TC, 0, Y + 2.6f, Z, 11, 6, .07f, 1)); for (int i = 0; i < 3; i++) l.add(gerbe(90, BA[i], 0, 1, Z, 12, 9, .06f, .9f)); l.add(gerbe(40, 10.4f, -.3f, 1.1f, .6f, 1.5f, 2, .025f, .5f)); E = SceneTrone.joindre(l);
		Random R = new Random(21);
		for (int i = 0; i < 26; i++) VAP[i] = new Bouffee(i < 12 ? T0 : TC, 0, 0, i < 12 ? .4f : Y + 1.6f, Z, (R.nextFloat() - .5f) * 14, R.nextFloat() * 2.5f, (R.nextFloat() - .5f) * 14, 3.5f, 1.5f + R.nextFloat(), .79f, .7f, .6f, .22f);
		for (int i = 0; i < 150; i++) { float a = (R.nextFloat() - .5f) * 5.2f, r = i < 30 ? 20 + R.nextFloat() * 8 : 26 + R.nextFloat() * 60; YEUX[i] = new float[] {sin(a) * r * 1.1f, 1.6f + R.nextFloat() * 1.2f + (r > 50 ? R.nextFloat() * 5 : 0), Z + cos(a) * r, 7.2f + (r - 18) / 75 * 1.3f, (.35f + R.nextFloat() * .25f) * Math.max(1, r / 26)}; }
		for (int i = 0; i < 22; i++) { float a = i / 22f * TAU + R.nextFloat() * .15f, x = sin(a) * 2.6f, z = Z + cos(a) * 2.6f; VEINES[i][0] = V(x, .07f, z); for (int j = 1; j < 13; j++) { float b = a + (R.nextFloat() - .5f) * 1.2f; x += sin(b) * 2.3f; z += cos(b) * 2.3f; VEINES[i][j] = V(x, .07f, z); } }
		ONDES = new float[(3 + BA.length * 2) * 4]; int n = 0; float[][] o = new float[3 + BA.length * 2][]; o[n++] = new float[] {T0, 0, Z, 20}; o[n++] = new float[] {TC, 0, Z, 22}; for (float b : BA) { o[n++] = new float[] {b, 0, Z, 46}; o[n++] = new float[] {b + .27f, 0, Z, 34}; } o[n] = new float[] {10.4f, 0, .4f, 5}; for (int i = 0; i < o.length; i++) System.arraycopy(o[i], 0, ONDES, i * 4, 4);
	}
	private static float chute(float t, float a, float d) { float u = (t - a + d) / d; return u <= 0 ? 1 : u >= 1 ? 0 : 1 - u * u; }
	private static final float[][] GOLEM = {{0, -4, -12, -5.5f, 8, 10, 8}, {0, -1, -5, -7.5f, 2, 4, 2}, {5, -9, -2, -6, 18, 12, 11}, {5, -4.5f, 10, -3, 9, 5, 6}, {1, -13, -2.5f, -3, 4, 30, 6}, {2, 9, -2.5f, -3, 4, 30, 6}, {3, -3.5f, -3, -3, 6, 16, 5}, {4, -3.5f, -3, -3, 6, 16, 5}};

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, b = coup(t), vi = S(BA[0] - .03f, BA[0] + .08f, t), fin = S(TM, TM + 1.1f, t), s = L(SE, .42f, fin); Matrix4f m = new Matrix4f();
		// le montage, puis le géant qui rentre dans la paume
		if (t > T0 - .6f && t < TM + 1.25f) { Coeur.Montage mo = new Coeur.Montage(); float n = Float.NaN;
			mo.bas = t > T0 - .45f ? 2.4f * chute(t, T0, .45f) : n; for (int i = 0; i < 4; i++) { float k = chute(t, TT[i] + .2f, .5f); mo.tige[i] = t > TT[i] - .3f ? 3.4f * k : n; mo.vis[i] = k * 7; } mo.verre = t > TV - .6f ? 3 * chute(t, TV + .3f, .9f) : n; mo.haut = t > TC - .3f ? 5 * chute(t, TC, .3f) : n; mo.roue = t > TC; mo.feu = vi > 0;
			Vector3f p = V(0, Y, Z).lerp(V(-.37f, 1.12f, .72f), fin); p.y += sin(fin * PI) * 1.5f; float g = 1 - S(TM + 1.1f, TM + 1.25f, t);
			Coeur.dessiner(w, m.translation(p).rotateY(vi > 0 ? (t - BA[0]) * .25f + fin * 5 : 0).scale(Math.max(.01f, s * g)), Coeur.VIF, t, b * 1.1f, vi, mo); float l = (10 + 24 * b) * vi * (s / SE); halo(w, p.x, p.y, p.z, l, 1, .54f, .165f, .22f + .4f * b); }
		if (t > TE && t < BA[0] + .1f) { float y = L(Y + 2.4f, Y, S(TE, BA[0], t)), l = .9f + .3f * sin(t * 40); halo(w, 0, y, Z, l, 1, .88f, .63f, 1); halo(w, 0, y, Z, l * 3, 1, .6f, .2f, .5f); }
		nappe(e, w, 0, Z, 26, 1, .62f, .25f, .14f * S(.1f, .7f, t) * (1 - S(3.5f, 4, t)) + (.25f + .6f * b) * vi * (1 - fin));
		// les roues sorties de terre
		float[][] r = {{30, .14f, 3.4f, .35f}, {40, .155f, 5.6f, .3f}, {52, .17f, 8.1f, .26f}};
		for (int i = 0; i < 3; i++) { float k = (t > BA[i] ? back((t - BA[i]) / .5f) : 0) * (1 - S(TM - .2f + .1f * i, TM + .4f + .1f * i, t)); if (k > .01f) rouage(w, m.translation(0, L(-.7f, .12f + .1f * (2 - i), k), Z).rotateX(-PI / 2).rotateZ((i % 2 == 1 ? -1 : 1) * (t * .25f + .5f * b)), (int) r[i][0], r[i][1], r[i][2], r[i][3], 0, .1f + .9f * b, cl(k * 2)); }
		for (int i = 0; i < 6; i++) { float a = i / 6f * TAU + .3f, h = BA[2] + .1f + i * .05f, k = (t > h ? back((t - h) / .45f) : 0) * (1 - S(TM - .2f, TM + .3f, t)); if (k > .01f) rouage(w, m.translation(sin(a) * 11.4f, .14f, Z + cos(a) * 11.4f).rotateX(-PI / 2).rotateZ(-t * 1.2f).scale(k), 14, .14f, .6f, .4f, 5, .1f + .9f * b, 1); }
		// les veines de lumière
		if (vi > 0 && fin < .9f) for (int i = 0; i < 22; i++) for (int q = 0; q < BA.length + 1; q++) { float a = (t - (q == BA.length ? BA[0] + .27f : BA[q])) * 26 - hs(i) * 2; if (a < 0 || a > 46) continue;
			for (int j = 1; j < 13; j++) { float d = j * 2.3f, k = (a > d - 2 ? exp(-Math.abs(a - d) * .16f) : 0) * (1 - fin); if (k < .03f) continue; Vector3f A = VEINES[i][j - 1], B = VEINES[i][j]; seg(w, A, B, .5f, .5f, 1, .6f, .15f, .12f * k, .12f * k); seg(w, A, B, .16f, .16f, 1, .6f, .15f, .6f * k, .6f * k); seg(w, A, B, .06f, .06f, 1, .9f, .6f, k, k); } }
		// les yeux, puis les silhouettes des gardiens
		float ye = S(7.1f, 7.4f, t) * (1 - S(TM, TM + .5f, t)); if (ye > 0) { Vector3f A = new Vector3f(), B = new Vector3f();
			for (float[] q : YEUX) { float k = (t > q[3] ? back((t - q[3]) / .25f) : 0) * ye * (.55f + .9f * b); if (k < .02f) continue; float an = (float) Math.atan2(q[0], q[2] - Z), dx = cos(an) * .64f * q[4], dz = -sin(an) * .64f * q[4];
				for (int g = -1; g < 2; g += 2) { A.set(q[0] + g * dx - .12f, q[1], q[2] + g * dz); B.set(A).add(.24f, 0, 0); seg(w, A, B, .5f * q[4], .5f * q[4], 1, .45f, .1f, .4f * k, .4f * k); seg(w, A, B, .16f * q[4] + .03f, .16f * q[4] + .03f, 1, .9f, .6f, k, k); } } }
		for (int i = 0; i < 5; i++) { float k = S(7.2f + i * .12f, 7.7f + i * .12f, t) * (1 - S(TM, TM + .5f, t)), a = (i - 2) * .62f; if (k < .01f) continue; Pose p = new Pose(); p.a = .9f * (1 - S(7.4f + i * .12f, 8.3f + i * .12f, t)); p.te[0] = -.1f;
			Corps c = new Corps(sin(a) * 16, 0, Z + cos(a) * 13, a + PI, 1.35f, p); float o = w.op; w.op = k; for (float[] g : GOLEM) bloc(w, M.VOXEL, c.m[(int) g[0]], g[4], g[5], g[6], g[1] + g[4] / 2, g[2] + g[5] / 2, g[3] + g[6] / 2, c(.34f, .23f, .12f), c(.22f * b * k, .1f * b * k, .02f)); w.op = o;
			regard(w, c, 1.35f, k, 7 * (.8f + b), c(1, .48f, .125f), .7f * k * (.4f + b), 12, BRAISE); }
		ondes(e, w, t, 1, .72f, .3f, ONDES); for (Bouffee d : VAP) bouffee(w, d, t, 0, 0, 0); etincelles(w, E, t, 0, 0, 0, 1, .92f, .65f, 1, .5f, .1f, .05f);
	}
}

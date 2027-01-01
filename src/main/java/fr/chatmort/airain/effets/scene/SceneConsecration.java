package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Voxels;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la consécration d'un piédestal par la plaque de netherite sacrée, d'après l'aperçu validé par Liam le 1er janvier 2027. La plaque éclate en
 * soixante-douze morceaux de verre qui bâtissent une rosace ; sa lumière se couche au sol, puis elle se replie dans le piédestal.
 * Jouée dans le vrai décor. Le joueur est vers l'origine et regarde vers +z ; le piédestal est en (0, 0, Z0), son dessus à la hauteur e.coeur.
 */
public final class SceneConsecration implements Scene {
	public static final float D = 9.6f, TC = 1.7f, TL = 4.35f, TS = 6.4f, TF = 7.25f, Z0 = 4;
	private static final float RZ = 6.6f;
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .45f * S(1.2f, 2.2f, t) * (1 - S(7, 7.8f, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {TC, .1f, 7}, new float[] {TL, .14f, 5}, new float[] {TF, .3f, 5}); }

	/** Ce que fait le vrai trophée, posé par le jeu : {hauteur, tour complet (0 à 1), éclat d'or}. */
	public static float[] trophee(float t) { return new float[] {t > TF + .05f ? .55f * back((t - TF - .05f) / .6f) * (1 - S(8.6f, D, t)) : 0, t > TF ? S(TF, TF + 1.3f, t) : 0, ex(t, TF, 2.8f)}; }

	/** Un morceau de vitrail : son anneau, son angle, sa couleur, son contour, l'instant où il se pose, son vol. */
	private static final class Verre { int k; float A, r, t, w, ux, uy, uz; float[] c, xy; final Vector3f ax = new Vector3f(); }
	private static final Verre[] ROS = new Verre[72]; private static final Eclat[] ETI = new Eclat[90], FIN; private static final float[][] POU = new float[70][5];
	static {
		float[][] V = {Cite.teinte(0xffcf5a), Cite.teinte(0xff8a3c), Cite.teinte(0xe0413a), Cite.teinte(0x6fb8ff), Cite.teinte(0xfff0c0), Cite.teinte(0xc98bff)}; Random R = new Random(5); int n = 0;
		for (int i = 0; i < 8; i++) n = verre(R, n, .62f, 1.5f, i / 8f, (i + 1) / 8f, V[i % 2 == 1 ? 0 : 4], 0);
		for (int i = 0; i < 16; i++) n = verre(R, n, 1.58f, 2.6f, i / 16f, (i + 1) / 16f, V[new int[] {2, 1, 3, 1}[i % 4]], 1);
		for (int i = 0; i < 16; i++) n = verre(R, n, 2.68f, 3.5f, (i + .5f) / 16, (i + 1.5f) / 16, V[i % 2 == 1 ? 5 : 3], 2);
		for (int i = 0; i < 32; i++) n = verre(R, n, 3.58f, 4.3f, i / 32f, (i + 1) / 32f, V[i % 4 == 0 ? 2 : i % 2 == 1 ? 0 : 1], 3);
		for (int i = 0; i < ETI.length; i++) ETI[i] = new Eclat(TC, 0, 0, 3, Z0, (R.nextFloat() - .5f) * 9, (R.nextFloat() - .3f) * 7, (R.nextFloat() - .5f) * 9, -8, .6f + R.nextFloat() * .4f, .04f, 0);
		FIN = gerbe(160, TF, 0, 1, Z0, 6, 6, .045f, .9f); for (float[] p : POU) { p[0] = (R.nextFloat() - .5f) * 8; p[1] = R.nextFloat(); p[2] = R.nextFloat(); p[3] = .1f + R.nextFloat() * .2f; p[4] = R.nextFloat() * 6; }
	}
	private static int verre(Random R, int i, float r0, float r1, float a0, float a1, float[] c, int k) {
		Verre v = ROS[i] = new Verre(); a0 *= TAU; a1 *= TAU; v.k = k; v.c = c; v.A = (a0 + a1) / 2; v.r = (r0 + r1) / 2; int m = k == 3 ? 32 : 16; v.t = TC + .1f + k * .5f + i * 7 % m / (float) m * .42f; v.w = (R.nextFloat() - .5f) * 16; v.ax.set(R.nextFloat() - .5f, R.nextFloat() - .5f, R.nextFloat() - .5f).normalize(); v.ux = (R.nextFloat() - .5f) * 7; v.uy = 2 + R.nextFloat() * 4; v.uz = (R.nextFloat() - .6f) * 5;
		// le contour : bord intérieur, puis bord extérieur droit ou en ogive
		float d0 = .035f / r0, d1 = .035f / r1, x0 = cos(v.A) * v.r, y0 = sin(v.A) * v.r; int n = 7; float[] q = new float[(3 + n) * 2]; float[][] p = new float[3 + n][]; p[0] = new float[] {r0, a1 - d0}; p[1] = new float[] {r0, v.A}; p[2] = new float[] {r0, a0 + d0}; for (int j = 0; j < n; j++) { float u = j / (float) (n - 1), e = 1 - Math.abs(2 * u - 1); p[3 + j] = new float[] {k % 2 == 1 ? r1 * L(.93f, 1, e * (2 - e)) : r1, L(a0 + d1, a1 - d1, u)}; }
		for (int j = 0; j < p.length; j++) { q[j * 2] = cos(p[j][1]) * p[j][0] - x0; q[j * 2 + 1] = sin(p[j][1]) * p[j][0] - y0; } v.xy = q; return i + 1;
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, top = e.coeur, mont = top - 1.02f, fc = ex(t, TC, 4.5f), fl = ex(t, TL, 2), ff = ex(t, TF, 2.8f), L1 = S(TL - .05f, TL + .3f, t) * (1 - S(TS + .1f, TF - .1f, t)), ire = S(TS, TF - .05f, t);
		plaque(e, w, t, 3 + mont, fc);
		float py = L(4.7f + mont, top, (float) Math.pow(ire, 1.5)), pz = L(RZ, Z0, (float) Math.pow(ire, 1.5)), tourne = .06f * Math.max(0, t - TL) + 4.5f * ire * ire;
		if (t > TC && t < TF) { Matrix4f b = new Matrix4f().translate(0, py, pz).rotateZ(tourne).scale(Math.max(.01f, 1 - .86f * (float) Math.pow(ire, 1.4))); rosace(w, t, b, ire, L1, fl, mont); }
		if (L1 > .01f) { halo(w, 0, py, pz - .5f, (13 + 6 * fl) * L1, 1, .89f, .63f, .55f * L1); halo(w, 0, py, pz - .2f, (3 + 3 * fl) * L1, 1, .96f, .85f, .9f * L1); }
		// sa lumière traverse l'air et se couche sur le sol, sur toi et sur tes amis
		float po = S(TL, TL + .5f, t) * (1 - S(TS, TS + .5f, t));
		if (po > .01f) { projetee(e, w, 9.4f * (1.05f + .05f * sin(t)), 15 * po, 3.2f - 7.4f * po, .62f * po * (1 + .5f * fl)); float l = .55f * (e.moi ? .6f : 1), al = .055f * po * (1 + fl);
			for (Verre v : ROS) { if (v.k == 0 || v.k == 3 && Math.round(v.A * 10) % 2 == 1) continue; float a = v.A + tourne; trait(w, V(cos(a) * v.r, 4.7f + mont + sin(a) * v.r, RZ - .1f), V(cos(a) * v.r * 1.05f, .1f, -4.4f - sin(a) * v.r * 1.5f), l, l * 1.5f, v.c[0], v.c[1], v.c[2], al * 1.7f, v.c[0], v.c[1], v.c[2], al * .3f); }
			for (float[] g : POU) { float q = g[1] + t * g[3] * .3f, y = .3f + (q - (float) Math.floor(q)) * 5, x = g[0] + .3f * sin(t + g[4]), z = L(5.5f, -5, g[2]), a = po * (.4f + .4f * sin(t * 2 + g[4])); seg(w, V(x - .02f, y, z), V(x + .02f, y, z), .045f, .045f, 1, .9f, .65f, a, a); } }
		// l'effet renforcé, et le halo de vitrail qui reste derrière le trophée
		float re = S(TF, TF + .4f, t) * (1 - S(8.7f, D - .1f, t)); if (re > .01f) { float[] tr = trophee(t); float ty = top + tr[0] + .28f; plan(w, new Matrix4f().translate(0, ty, Z0 + .5f).rotateZ(-t * .4f), (2.3f * re + 1.5f * ff) / 2, .75f * re); halo(w, 0, top + .5f, Z0 + .1f, 7 * ff + 2 * re, 1, .81f, .48f, cl(.4f * re + .8f * ff)); }
		float[][] on = {{TC, Z0, 10}, {TL, RZ, 16}, {TF, Z0, 18}, {TF + .15f, Z0, 12}, {TF + .3f, Z0, 8}}; for (float[] o : on) { float a = t - o[0]; if (a > 0 && a < 1.1f) choc(e, w, 0, o[1], a * o[2], 1, .875f, .6f, 1 - a / 1.1f); }
		eclats(e, w, ETI, t, 1, .95f, .8f, 1, .6f, .2f, .05f); eclats(e, w, FIN, t, 1, .95f, .8f, 1, .6f, .2f, .05f);
	}
	/** La plaque monte au-dessus du piédestal, tourne de plus en plus vite, et l'étoile qu'elle contient la brise. */
	private static void plaque(Etat e, Toile w, float t, float y, float fc) {
		if (t < TC) { float k = out((t - .45f) / .75f), d = (float) Math.atan2(-e.lanceur.x, Z0 - e.lanceur.z), c = cos(d), s = sin(d); Vector3f p = V(e.lanceur.x - .34f * c + .65f * s, e.lanceur.y + 1.3f, e.lanceur.z + .34f * s + .65f * c).lerp(V(0, y, Z0), k); p.y += .3f * sin(k * PI);
			Voxels o = e.objet == null ? null : e.objet.apply("airain:sacred_netherite_plate"); float u = S(1, TC, t), g = L(.8f, 1.5f, k) * (1 + .15f * S(1.4f, TC, t) * sin(t * 60)); objet(w, o, new Matrix4f().translate(p).rotateY(t < .45f ? 0 : (t - .45f) * (t - .45f) * 9).scale(g), .05f, 1, .1f + .3f * u, .12f + .3f * u, .16f + .35f * u); halo(w, p.x, p.y, p.z, 1.6f * g, .81f, .91f, 1, (.3f + .6f * u) * pres(e, w, p)); }
		float l = 9 * fc + (t < TC ? 2.5f * S(1.1f, TC, t) : 0); if (l > .1f) halo(w, 0, y, Z0, l, .91f, .965f, 1, 1);
	}
	private static final float[] BAGUES = {.56f, 1.54f, 2.64f, 3.54f, 4.42f}, EPAIS = {.09f, .06f, .06f, .07f, .16f};
	private static void rosace(Toile w, float t, Matrix4f b, float ire, float L1, float fl, float mont) {
		float er = .22f + .35f * L1, eg = .11f + .2f * L1, eb = .03f + .05f * L1; float[] em = {er, eg, eb}; Matrix4f m = new Matrix4f(); Vector3f p = new Vector3f(), q = new Vector3f(), n = new Vector3f(), a = new Vector3f(), h = new Vector3f();
		for (Verre v : ROS) { float t0 = v.t - .62f, u = out((t - TC) / (t0 - TC + .3f)), k = S(0, 1, (t - t0) / .62f), pf = ex(t, v.t, 5);
			if (ire > 0) { float g = v.A + ire * 1.4f * (v.k + 1) * .4f; m.set(b).translate(cos(g) * v.r, sin(g) * v.r, .02f * v.k).rotateZ(ire * 2.2f); }
			else { float dz = Z0 - RZ; p.set(L(v.ux * u * .55f, cos(v.A) * v.r, k), L(3 - 4.7f + v.uy * u * .55f, sin(v.A) * v.r, k), L(dz + v.uz * u * .55f, 0, k) - 1.6f * sin(k * PI)); m.set(b).translate(p).rotate(v.w * (1 - k) * ((t - TC) * .5f + .3f), v.ax).scale(L(.35f, 1, k)); }
			float g = .5f + .75f * L1 + 1.1f * pf + .5f * fl, o = .72f + .2f * L1, cr = Math.min(1, v.c[0] * g), cg = Math.min(1, v.c[1] * g), cb = Math.min(1, v.c[2] * g); float[] xy = v.xy; int N = xy.length / 2;
			for (int i = 1; i + 1 < N; i += 2) for (int c = 0; c < 4; c++) { int j = c == 0 ? 0 : Math.min(N - 1, i + c - 1); m.transformPosition(xy[j * 2], xy[j * 2 + 1], 0, q); w.s(M.OMBRE, q.x, q.y, q.z, .5f, .5f, cr, cg, cb, o); }
			// le plomb doré qui le sertit
			m.transformDirection(n.set(0, 0, 1)).normalize(); m.transformPosition(0, 0, 0, q); float s = w.oeil.sub(q, h).dot(n) > 0 ? 1 : -1; n.mul(s); float r = Math.min(1, lumiere(n, 0) + er), G = Math.min(1, lumiere(n, 1) + eg), B = Math.min(1, lumiere(n, 2) + eb);
			for (int i = 0; i < N; i++) { int j = (i + 1) % N; float x0 = xy[i * 2], y0 = xy[i * 2 + 1], x1 = xy[j * 2], y1 = xy[j * 2 + 1], dx = x1 - x0, dy = y1 - y0, l = (float) Math.hypot(dx, dy); if (l < 1e-4f) continue; dx /= l; dy /= l; for (int c = 0; c < 4; c++) { boolean f = c == 1 || c == 2; float e = c > 1 ? .035f : -.035f; m.transformPosition((f ? x1 + dx * .03f : x0 - dx * .03f) - dy * e, (f ? y1 + dy * .03f : y0 - dy * .03f) + dx * e, s * .035f, a); w.s(M.AIRAIN, a.x, a.y, a.z, f ? l : 0, e > 0 ? .07f : 0, r, G, B, 1); } }
			if (pf > .05f && t < TL) { m.transformPosition(0, 0, 0, q); q.z -= .05f; seg(w, V(q.x, q.y - .5f * pf, q.z), V(q.x, q.y + .5f * pf, q.z), .1f, .1f, 1, .9f, .6f, pf * .7f, 0); seg(w, V(q.x - .5f * pf, q.y, q.z), V(q.x + .5f * pf, q.y, q.z), .1f, .1f, 1, .9f, .6f, pf * .7f, 0); } }
		for (int i = 0; i < 5; i++) { float k = i > 0 ? S(TC + .3f + i * .5f, TC + .75f + i * .5f, t) : S(TC + .1f, TC + .5f, t); if (k < .01f) continue; float s = i < 4 ? back(k) : L(1.5f, 1, k), R = BAGUES[i], d = EPAIS[i]; tourner(w, M.AIRAIN, new Matrix4f(b).scale(Math.max(.01f, s)), 48, LAITON, em, R - d, 0, R, -d, R + d, 0, R, d, R - d, 0); }
		if (t > TC + 2.5f) { float s = L(1.5f, 1, S(TC + 2.5f, TC + 2.8f, t)); for (int i = 0; i < 16; i++) { float g = i / 16f * TAU; bloc(w, M.AIRAIN, new Matrix4f(b).scale(s).rotateZ(g), .28f, .28f, .6f, 4.42f, 0, 0, LAITON, em); } }
		if (t > TC + .3f) for (int i = 0; i < 24; i += 2) for (int c = 0; c < 4; c++) { float g = (i + c - 1) / 24f * TAU, R = c == 0 ? 0 : .5f; b.transformPosition(cos(g) * R, sin(g) * R, 0, q); w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, .35f + .65f * L1, .3f + .66f * L1, .2f + .7f * L1, 1); }
	}
	/** Les couleurs de la rosace couchées sur le vrai sol : largeur l, longueur h, centrées en (0, z). */
	private static void projetee(Etat e, Toile w, float l, float h, float z, float a) {
		int n = 14, m = 22; for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) { float mid = e.sol.y((i + .5f - n / 2f) / n * l, z + ((j + .5f) / m - .5f) * h); if (Float.isNaN(mid)) continue;
			for (int c = 0; c < 4; c++) { float u = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) n, v = (j + (c > 1 ? 1 : 0)) / (float) m; w.s(M.ROSACE, (u - .5f) * l, mid + .06f, z + (v - .5f) * h, u, 1 - v, a, a, a, 1); } }
	}
	private static void plan(Toile w, Matrix4f m, float l, float a) { Vector3f p = new Vector3f(); for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; m.transformPosition(x * l, y * l, 0, p); w.s(M.ROSACE, p.x, p.y, p.z, .5f + x / 2, .5f - y / 2, a, a, a, 1); } }
}

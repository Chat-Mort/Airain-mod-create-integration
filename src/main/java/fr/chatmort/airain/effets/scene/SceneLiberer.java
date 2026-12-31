package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le choix final, fin Écho. La note du diapason empile une tour de cercles jusqu'à une éclipse, les sept chaînes du Cœur cèdent, il se brise,
 * les âmes s'envolent ; Ada vient chercher Elias, le ciel se referme sur eux et le diadème se pose.
 * L'origine est au pied du résonateur, le joueur est du côté +z ; d'après l'aperçu validé par Liam le 31 décembre 2026.
 */
public final class SceneLiberer implements Scene {
	public static final float N0 = .55f, T1 = 1.4f, T2 = 3.9f, T4 = 7.6f, T5 = 9, T6 = 13.1f;
	/** Les sept chaînes cèdent. */
	public static final float[] CH = {5.3f, 5.72f, 6.08f, 6.38f, 6.62f, 6.8f, 6.94f};
	/** Instant où le diadème touche le front. */
	public static final float DIADEME = T6 + 1.7f;
	private static final float CI = 52, DUREE = 19.8f, SOMBRE = 16.4f;
	private static final int NE = 9, NL = 17, NA = 300;
	private static final float[] RY = {5.6f, 4.2f, 7, 4.6f, 8, 5.2f, 8.8f, 6.2f, 10.5f};
	private static final int[] ET = {0, 3, 1, 4, 2, 5, 0, 6, 1}, ET2 = {2, 6, 3, 5, 4, 3, 1, 4, 2};
	private static float hy(int i) { return 5.2f + i * 4.7f; }
	/** L'instant où la note i pose son cercle. */
	public static float note(int i) { return T1 + .75f + i * .26f; }

	@Override public float duree() { return DUREE; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .55f * S(.4f, 1.2f, t) * (1 - S(T6, T6 + 1.4f, t)); }
	@Override public float champ(float t) { return t > T4 ? .12f * exp(-(t - T4) * 2.5f) : 0; }
	@Override public float secousse(float t) {
		float s = coups(t, new float[] {N0, .07f, 9}, new float[] {T4, .42f, 3}, new float[] {T6, .3f, 2.6f});
		for (int i = 0; i < NE; i++) if (t > note(i)) s = Math.max(s, .04f * exp(-(t - note(i)) * 9));
		for (float c : CH) if (t > c) s = Math.max(s, .12f * exp(-(t - c) * 8));
		return s;
	}
	@Override public Ciel ciel(float t) {
		float F = t - T6, I = t - T4, j = S(0, 1.6f, F), sort = 1 - S(SOMBRE, DUREE, t), v = S(.3f, 1.8f, t) * sort, fin = S(.2f, 1.8f, F);
		float a = (.3f * S(.6f, 2, t) + (I > 0 ? 1.3f * exp(-I * 3) : 0) + .35f * S(T4, T4 + 1, t) * (1 - fin) + .4f * S(0, 1.2f, F) + (F > 0 ? 1.1f * exp(-F * 2.5f) : 0)) * sort;
		return new Ciel(v, teinte(0x0a0d22, 0x0d1c3c, j), teinte(0x20274a, 0x2a5a78, j), v, (.62f * fin + .12f * S(T4, T4 + 3, t) * (1 - S(0, .2f, F))) * sort, v, new float[] {a * .5f, a * .8f, a * .95f});
	}

	// ------------------------------------------------------------ ce qui est tiré au sort, une fois pour toutes
	/** Départ, angle, taille, durée, rayon, sens, écart, teinte, part-il du Cœur ?, rayon de départ. */
	private static final float[][] AD = new float[NA][], CD = new float[7 * NL][], MD = new float[256][], RU = new float[130][];
	private static final int[] AMES = {0xa9ecff, 0xcbb6ff, 0xe9fbff, 0x8fc4ff};
	private static final float[][] AMET = new float[4][];
	private static final Eclat[] EB = new Eclat[320]; private static final Eclat[][] EC = new Eclat[7][46];
	static {
		Random r = new Random(7);
		for (int i = 0; i < 4; i++) AMET[i] = teinte(AMES[i]);
		for (int i = 0; i < NA; i++) { float k = (float) Math.pow(i / (float) NA, .85), y0 = r.nextFloat() < .7f ? 1 : 0;
			AD[i] = new float[] {T4 + .03f + k * k * 4.2f * (i % 7 != 0 ? .42f : 1) + r.nextFloat() * .15f, r.nextFloat() * TAU, .75f + r.nextFloat() * .75f, 2 + r.nextFloat() * .9f, 2.2f + r.nextFloat() * 4.6f, r.nextFloat() < .5f ? -1 : 1, r.nextFloat() * 9, i % 4, y0, y0 > 0 ? .2f : 3 + r.nextFloat() * 8}; }
		for (int i = 0; i < CD.length; i++) CD[i] = new float[] {(r.nextFloat() - .5f) * 7, 2 + r.nextFloat() * 6, (r.nextFloat() - .5f) * 7, r.nextFloat() * 14 - 7, .06f + r.nextFloat() * .05f};
		for (int i = 0; i < MD.length; i++) { float a = r.nextFloat() * TAU, s = 1.5f + r.nextFloat() * 4; MD[i] = new float[] {cos(a) * s, 1.5f + r.nextFloat() * 3.5f, sin(a) * s, r.nextFloat() * 10 - 5}; }
		for (int i = 0; i < RU.length; i++) RU[i] = new float[] {(r.nextFloat() - .5f) * 34, (r.nextFloat() - .5f) * 34, T6 + .35f + r.nextFloat() * 1.6f, 12 + r.nextFloat() * 14, 2.6f + r.nextFloat() * 2, .5f + r.nextFloat() * .55f, r.nextFloat() * 6};
		for (int i = 0; i < EB.length; i++) { float a = r.nextFloat() * TAU, b = (float) Math.asin(r.nextFloat() * 2 - 1), v = 5 + r.nextFloat() * 16; EB[i] = new Eclat(T4, 0, 0, 0, 0, cos(a) * cos(b) * v, sin(b) * v + 2, sin(a) * cos(b) * v, -2, .8f + r.nextFloat() * 1.6f, .06f, 1.1f); }
		for (int c = 0; c < 7; c++) for (int i = 0; i < 46; i++) { float a = r.nextFloat() * TAU; EC[c][i] = new Eclat(CH[c], 0, 0, 0, 0, cos(a) * 6 * r.nextFloat(), 1 + r.nextFloat() * 7, sin(a) * 6 * r.nextFloat(), -19, .4f + r.nextFloat() * .6f, .045f, 0); }
	}
	/** Où est l'âme d, « a » secondes après son départ. */
	private static Vector3f ame(float[] d, float a, float hc, Vector3f o) {
		float k = cl(a / d[3]), e = k * k * (1.6f - .6f * k), r = L(d[9], d[4] + 1.6f * sin(k * 9 + d[6]), S(0, .35f, k)) * (1 - S(.72f, 1, k) * .93f) + .25f, A = d[1] + d[5] * k * 7.5f;
		return o.set(cos(A) * r, L(d[8] > 0 ? hc : .2f, CI - .5f, e) + .25f * sin(k * 20 + d[6]), sin(A) * r);
	}
	/** Les cercles s'éteignent de bas en haut. */
	private static float eteint(float t, float y) { return 1 - S(0, .35f, t - T6 - .5f - y / CI * .9f); }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, hc = e.coeur, I = t - T4, F = t - T6, no = t - N0, ecl = I > 0 ? exp(-I * 3) : 0; Matrix4f m = new Matrix4f(), q = new Matrix4f();
		if (t > 16.8f) return;                                                                // seules les aurores restent encore un peu
		// le résonateur vibre
		{ float n = no > 0 ? exp(-no * 2) : 0; lueur(w, M.LUM, m.identity().translate(0, hc - 1.55f, 0).scale(1.02f), false, .25f * n + .15f * ecl, .4f * n + .3f * ecl, .7f * n + .4f * ecl, 1); }
		note(e, w, t, no, hc);
		cercles(e, w, t, I, ecl, hc);
		eclipse(w, t, F);
		coeur(e, w, t, I, ecl, hc);
		chaines(e, w, t, hc);
		for (int c = 0; c < 7; c++) { float a = c / 7f * TAU + .2244f, b = (.25f + hs(c * 3.1f) * .4f) * .5f; etincelles(w, EC[c], t, cos(a) * 6.2f * b, L(hc, .05f, b), sin(a) * 6.2f * b, 1, .85f, .5f, 1, .45f, .1f, .05f); }
		etincelles(w, EB, t, 0, hc, 0, .88f, .98f, 1, .45f, .4f, 1, .09f);
		ames(w, t, hc);
		if (t > 8.2f && t < T6) retrouvailles(e, w, t, hc);
		// les runes qui neigent
		for (int i = 0; i < RU.length; i++) { float[] d = RU[i]; float a = t - d[2], y = d[3] - d[4] * a * 4; if (a <= 0 || y < -.2f) continue; float x = d[0] + .5f * sin(t * 1.4f + d[6]), z = d[1], Y = Math.max(.15f, y), pr = S(3, 8, w.oeil.distance(x, Y, z));
			rune(w, i, x, Y, z, d[5] * 1.5f, i % 3 == 0 ? .76f : .62f, i % 3 == 0 ? .65f : .86f, 1, S(0, .3f, a) * S(-.2f, 1.2f, y) * .9f * pr); }
		diademe(e, w, t, F);
	}

	/** La note : sphères, anneaux au sol, et l'air tendu comme des cordes. */
	private static void note(Etat e, Toile w, float t, float no, float hc) {
		float[] n = {N0, N0 + .16f, N0 + .34f, T4, T6};
		for (int i = 0; i < 5; i++) { float a = t - n[i], v = i < 3 ? 13 : i == 3 ? 34 : 46, l = i < 3 ? 1 : 1.3f; if (a > 0 && a < l) w.image(M.ANNEAU_B, 0, i == 4 ? CI : hc, 0, a * v * 2, a * v * 2, .56f, .85f, 1, .8f * (1 - a / l)); }
		float[] o = {N0, N0 + .14f, N0 + .28f, T4, T4 + .2f, T6 + .5f, T1};
		for (int i = 0; i < 7; i++) { float a = t - o[i]; if (a > 0 && a < 1.6f) onde(e, w, a * (i > 2 && i < 6 ? 30 : 16), .07f, .56f, .86f, 1, .95f * (1 - a / 1.6f)); }
		if (no <= 0 || no >= 2.2f) return;
		float k = S(0, .15f, no) * (1 - S(1.1f, 2.2f, no));
		for (int j = 0; j < 30; j++) { float a = j / 30f * TAU, r = 5.4f + (j % 3) * 1.5f, x = cos(a) * r, z = sin(a) * r, ca = cos(a), sa = sin(a), f = sin(t * 46 + j); int mo = 2 + j % 4;
			trainee(w, (u, p) -> { float v = .34f * k * sin(u * PI * mo) * f; p.set(x - sa * v, u * 9, z + ca * v); }, 0, 1, 22, .045f, j % 2 == 1 ? .5f : .72f, j % 2 == 1 ? .9f : .5f, 1, k * .95f); }
	}

	/** Le grand cercle au sol, les neuf étages de la tour, les petits cercles qui l'entourent et son faisceau. */
	private static void cercles(Etat e, Toile w, float t, float I, float ecl, float hc) {
		Matrix4f m = new Matrix4f(); float bas = eteint(t, 0);
		for (int i = 0; i < 3; i++) { float a = S(T1 + i * .12f, T1 + .8f + i * .12f, t), r = 11 * (1 + .06f * ecl), rot = (i == 0 ? .25f : i == 1 ? -.4f : .6f) * t, op = bas * Math.min(1, .85f + ecl * .7f), dy = .05f + i * .008f; if (a <= 0 || bas <= 0) continue;
			if (a < 1) cercle(w, i, aPlat(0, dy, 0, rot), r, a, op); else cercleAuSol(e, w, i, 0, 0, r, -rot, dy, op); }
		{ float o = (.5f * S(T1, T1 + 1, t) + .7f * ecl) * bas; if (o > .01f) tapis(e, w, M.HALO_B, 0, 0, 13, 0, .04f, .35f, .3f, 1, x -> o); }
		Vector3f p = new Vector3f();
		for (int i = 0; i < NE; i++) { float n = t < note(i) ? 0 : back((t - note(i)) / .34f), h = hy(i), o = eteint(t, h), pa = 0, fl = t > note(i) ? exp(-(t - note(i)) * 4) : 0; if (n < .01f || o <= 0) continue;
			if (I > 0 && I < 6) { for (int j = 0; j < NA; j += 6) { float a = t - AD[j][0]; if (a > 0 && a < AD[j][3]) pa += Math.max(0, 1 - Math.abs(ame(AD[j], a, hc, p).y - h) / 2.2f); } pa = cl(pa * .5f); }
			for (int j = 0; j < 2; j++) { float s = j == 0 ? 1 : -1.7f, r = RY[i] * (j == 0 ? 1 : .52f) * n * (1 + pa * .1f), y = h + (j == 0 ? 0 : .5f) * (i % 2 == 1 ? 1 : -1) + .12f * sin(t * 1.7f + i), f = t * .5f + i * 1.9f;
				m.identity().translate(0, y, 0).rotate(axe(.1f, cos(f), 0, sin(f))).rotateX(-PI / 2).rotateZ(s * (i % 2 == 1 ? -1 : 1) * (t * .55f + i));
				cercle(w, j == 0 ? ET[i] : ET2[i], m, r, 1, o * Math.min(1, .62f + fl * .8f + pa * .95f)); } }
		for (int i = 0; i < 16; i++) { float n = t < T1 + .6f + i * .07f ? 0 : back((t - T1 - .6f - i * .07f) / .3f), a = i / 16f * TAU + t * .22f * (i % 2 == 1 ? 1 : -1), h = i % 2 == 1 ? 1.6f + .4f * sin(t * 1.3f + i) : L(9, 30, i / 2 / 8f), r = i % 2 == 1 ? 9.8f : 8.6f, o = eteint(t, h); if (n <= 0 || o <= 0) continue;
			cercle(w, 3 + i % 4, m.identity().translate(cos(a) * r, h, sin(a) * r).rotateY(PI / 2 - a + PI).rotateX(i % 2 == 1 ? -.5f : -.15f).rotateZ(t * .8f), 1.35f * n, 1, o * .85f * S(5, 15, w.oeil.distance(cos(a) * r, h, sin(a) * r))); }
		float h = L(0, CI, S(T1 + .6f, T2 + .3f, t)), k = eteint(t, 26), g = 1 + .1f * sin(t * 30) + ecl * .5f;
		if (h > .1f && k > 0) { tube(w, m.identity().translate(0, hc, 0).rotateY(-2 * t).scale(g, 1, g), .7f, .7f, h * 1.6f, 2, .75f, .92f, 1, .3f * k * (1 + ecl * 2)); tube(w, m.identity().translate(0, hc, 0).rotateY(t).scale(g, 1, g), 1.7f, 1.7f, h * 1.6f, 4, .48f, .36f, 1, .24f * k * (1 + ecl * 2)); }
	}

	/** L'éclipse au sommet, toujours tournée vers celui qui regarde ; elle se referme et le ciel éclate. */
	private static void eclipse(Toile w, float t, float F) {
		float o = 1 - S(.1f, .6f, F);
		if (t > T2 && o > 0) { float ro = 8.5f * back((t - T2) / .9f) * (1 - S(-.35f, .05f, F) * .96f), l = ro * 5.2f * (1 + .03f * sin(t * 2.3f)), n = 1 - S(-.05f, .05f, F); Matrix4f f = faceOeil(w, 0, CI, 0);
			w.image(M.ECLIPSE, 0, CI, 0, l, l, 1, 1, 1, o); w.image(M.HALO_B, 0, CI, 0, ro * 7, ro * 7, .56f, .72f, 1, .4f * o);
			for (int i = 0; i < 2; i++) cercle(w, i, new Matrix4f(f).translate(0, 0, -.2f).rotateZ(t * (i == 1 ? -.2f : .12f)), ro * (i == 1 ? 1.75f : 2.2f), 1, .9f * o);
			if (n > .01f) { Vector3f p = new Vector3f(); float r = ro * .98f; for (int i = 0; i < 32; i++) for (int c = 0; c < 4; c++) { float a = (i * 2 + (c == 0 ? 0 : c == 1 ? 1 : 2)) / 64f * TAU, d = c == 3 ? 0 : r; f.transformPosition(cos(a) * d, sin(a) * d, .1f, p); w.s(M.NOIR, p.x, p.y, p.z, .5f, .5f, .004f, .004f, .03f, n); } } }
		if (F <= -.05f) return;
		float v = exp(-Math.max(0, F) * 1.7f); if (v > .01f) w.image(M.HALO_B, 0, CI, 0, v * 120, v * 120, .95f, .98f, 1, v);
		if (F > 0 && F < 1.8f) { Vector3f p = new Vector3f(), q = new Vector3f(); for (int i = 0; i < 90; i++) { float a = hs(i) * TAU, b = (hs(i + 31) - .5f) * PI, r = (20 + hs(i + 7) * 34) * out(F / 1.8f), x = cos(a) * cos(b), y = sin(b), z = sin(a) * cos(b), r0 = Math.max(0, r - 4);
			q.set(x * r, CI + y * r - F * F * 2.2f, z * r); p.set(x * r0, q.y - y * 4, z * r0); float v2 = (1 - F / 1.8f) * S(5, 16, q.distance(w.oeil)); w.ruban(p, q, .02f, .2f, 0, 0, 0, .85f * v2, .97f * v2, v2); } }
	}

	/** Le Cœur tremble, se fissure de lumière, puis vole en éclats. */
	private static void coeur(Etat e, Toile w, float t, float I, float ecl, float hc) {
		float fe = S(CH[6] + .05f, T4, t), tr = .03f * fe; for (float c : CH) if (t > c) tr = Math.max(tr, .12f * exp(-(t - c) * 9));
		Voxels o = e.objet == null ? null : e.objet.apply("kubejs:coeur_eteint"); Matrix4f m = new Matrix4f();
		if (I < 0) { objet(w, o, m.translate(tr * sin(t * 83), hc + .08f * sin(t * 1.6f) + tr * sin(t * 71), tr * sin(t * 67)).rotateY(t * .8f * (1 - fe) + 4 * fe).scale(1 + .12f * fe), .07f, 1.6f, .06f + .3f * fe, .1f + .4f * fe, .14f + .5f * fe);
			w.image(M.HALO_B, 0, hc, 0, 2.1f, 2.1f, .44f, .85f, 1, .2f + .2f * sin(t * 3) + .6f * fe); }
		float l = 2.6f + 1.6f * fe + ecl * 34; w.image(M.HALO_B, 0, hc, 0, l, l, .75f, .92f, 1, I < 0 ? .35f + .45f * fe : .95f * ecl + .25f * (1 - S(3, 5, I)));
		Vector3f p = new Vector3f(0, hc, 0), q = new Vector3f();
		if (fe > 0 && I < 0) for (int i = 0; i < 22; i++) { float a = hs(i) * TAU, b = (hs(i + 9) - .5f) * PI, d = (.5f + 2.6f * hs(i + 4)) * S(hs(i + 2) * .7f, 1, fe); q.set(cos(a) * cos(b) * d, hc + sin(b) * d, sin(a) * cos(b) * d); seg(w, p, q, .09f, 0, .8f, .97f, 1, 1, 0); }
		if (o != null && I > 0 && I < 2.6f) for (int i = 0; i < o.n && i < MD.length; i++) { float[] d = MD[i]; float s = .085f * (1 - S(1.8f, 2.6f, I));
			m.identity().translate((o.u[i] + o.v[i]) * .70711f * .07f + d[0] * I, Math.max(.05f, hc + (o.u[i] - o.v[i]) * .70711f * .07f + d[1] * I - 5 * I * I), d[2] * I).rotate(axe(d[3] * I, AX.x, AX.y, AX.z)).scale(s);
			boite(w, M.VOXEL, m, o.cr[i], o.cv[i], o.cb[i], .12f, .2f, .29f); }
	}

	/** Sept chaînes d'airain retiennent le Cœur ; elles vibrent puis cèdent l'une après l'autre. */
	private static void chaines(Etat e, Toile w, float t, float hc) {
		float dis = 1 - S(1.6f, 2.4f, t - CH[6]); if (t < 4.75f || dis <= .01f) return;
		Matrix4f m = new Matrix4f(); Vector3f y1 = new Vector3f(0, 1, 0), dir = new Vector3f(); Quaternionf q = new Quaternionf();
		for (int c = 0; c < 7; c++) { float an = c / 7f * TAU + .2244f, ax = cos(an) * 6.2f, az = sin(an) * 6.2f, g = e.sol.y(ax, az), ap = S(4.75f + c * .05f, 5.15f + c * .05f, t), b = t - CH[c]; if (Float.isNaN(g)) g = 0;
			float ay = g + .3f, te = b < 0 ? .05f * sin(t * 38 + c * 2) * S(CH[c] - .35f, CH[c], t) : 0; q.rotationTo(y1, dir.set(-ax, hc - g, -az).normalize());
			if (ap > .01f) boite(w, M.AIRAIN, m.identity().translate(ax, g + .2f * ap, az).rotateY(c).scale(.8f * ap * dis, .5f * ap * dis, .8f * ap * dis), 1, 1, 1, .5f, .33f, .1f);
			for (int j = 0; j < NL; j++) { float u = (j + .6f) / NL, s = S(u * .8f, u * .8f + .2f, ap) * dis; float[] d = CD[c * NL + j]; if (s <= .01f || b > 2.6f) continue;
				float x = L(ax, 0, u * .95f) + te * sin(u * PI * 3), y = L(ay, hc, u * .95f) - sin(u * PI) * .35f * (b < -.35f ? 1 : .3f) + te, z = L(az, 0, u * .95f);
				m.identity(); if (b > 0) { x += d[0] * b * .7f; z += d[2] * b * .7f; float gs = e.sol.y(x, z); y = Math.max((Float.isNaN(gs) ? g : gs) + d[4], y + d[1] * b - 11 * b * b); }
				m.translate(x, y, z).rotate(q).rotateY(j % 2 == 1 ? PI / 2 : 0); if (b > 0) m.rotate(axe(d[3] * Math.min(b, .9f), AX.x, AX.y, AX.z));
				maillon(w, m.scale(s), .85f, .63f, .25f, .62f, .4f, .12f); } }
	}

	private static void ames(Toile w, float t, float hc) {
		Vector3f p = new Vector3f(), q = new Vector3f(), o = new Vector3f();
		for (float[] d : AD) { float a = t - d[0]; if (a <= 0 || a >= d[3]) continue; ame(d, a, hc, o);
			float k = a / d[3], al = .62f * S(0, .08f, k) * (1 - S(.93f, 1, k)) * S(3.5f, 9, o.distance(w.oeil)), s = d[2] * (1 + .6f * S(.4f, 1, k)); if (al < .005f) continue; float[] c = AMET[(int) d[7]];
			w.image(M.AMES, o.x, o.y, o.z, s, s * 1.5f, c[0], c[1], c[2], al); p.set(o);
			for (int j = 1; j <= 7; j++) { float f = 1 - (j - 1) / 7f, g = 1 - j / 7f; ame(d, Math.max(0, a - j * .05f), hc, q); w.ruban(p, q, .075f * s * f, .075f * s * g, c[0] * .62f * f * al, c[1] * .62f * f * al, c[2] * .62f * f * al, c[0] * .37f * g * al, c[1] * .37f * g * al, .62f * g * al); p.set(q); } }
	}

	// ------------------------------------------------------------ Elias et Ada
	/** Peau, buste, bras, jambes, cheveux, yeux, lueur. */
	private static final float[][] ELIAS = couleurs(0xcfe6ee, 0x6f93a8, 0x7f9fb2, 0x46607a, 0x5b6f80, 0x2b8fd0, 0x174a66), ADA = couleurs(0xe6d6ee, 0xa987c8, 0xb795d2, 0x6d5490, 0x7a4f8f, 0x8a3fd8, 0x3a1a66);
	private static float[][] couleurs(int... c) { float[][] r = new float[c.length + 5][]; for (int i = 0; i < 5; i++) { r[c.length + i] = teinte(c[i]); for (int k = 0; k < 3; k++) r[c.length + i][k] = r[c.length + i][k] * .34f + teinte(c[6])[k] * .7f; } for (int i = 0; i < c.length; i++) r[i] = teinte(c[i]); return r; }
	private static final float[] BLANC = {.96f, .96f, 1}, ZERO = {0, 0, 0};
	/** Un personnage : pieds en p, tourné de « ry » (0 = regarde vers +z). */
	private static void corps(Toile w, float[][] c, boolean ada, Vector3f p, float ry, float ech, float tete, float bras, float jd, float jg, float op) {
		if (op < .02f || ech < .02f) return;
		op = Math.min(1, op); Matrix4f g = new Matrix4f().translate(p).rotateY(ry).scale(ech * .9375f), m = new Matrix4f(g).translate(0, 1.5f, 0); float[] l = c[6];
		partie(w, M.ETOFFE, m, 8, 12, 4, 0, -6, 0, c[1], c[8], op); if (ada) partie(w, M.ETOFFE, m, 9.5f, 11, 6.4f, 0, -15, 0, c[1], c[8], op);
		for (int i = -1; i < 2; i += 2) { partie(w, M.ETOFFE, new Matrix4f(g).translate(i * .375f, 1.375f, 0).rotateX(bras), 4, 12, 4, 0, -6, 0, c[2], c[9], op); partie(w, M.ETOFFE, new Matrix4f(g).translate(i * .125f, .75f, 0).rotateX(i > 0 ? jd : jg), 3.9f, 12, 3.9f, 0, -6, 0, c[3], c[10], op); }
		m.rotateX(tete);
		partie(w, M.ETOFFE, m, 8, 8, 8, 0, 4, 0, c[0], c[7], op); partie(w, M.ETOFFE, m, 8.6f, 2.6f, 8.6f, 0, 7, 0, c[4], c[11], op); partie(w, M.ETOFFE, m, 8.6f, 6, 3, 0, 4.6f, -2.9f, c[4], c[11], op); if (ada) partie(w, M.ETOFFE, m, 8.8f, 12, 2.4f, 0, 1, -3.6f, c[4], c[11], op);
		for (int i = -1; i < 2; i += 2) { partie(w, M.ETOFFE, m, 2, 1, .16f, i * 2, 4, 4.05f, BLANC, l, op); partie(w, M.ETOFFE, m, 1, 1, .32f, i * 1.5f, 4, 4.06f, c[5], ZERO, op); }
	}
	private static void envol(float E, float cote, float[] o) { float x = cl(E / 1.95f), g = PI + E * E * 2.6f + cote, r = .75f * (1 + .8f * sin(x * PI)) * .56f; o[0] = cos(g) * r; o[1] = x * x * (CI - 1.5f); o[2] = sin(g) * r; }

	/** Elias sort du Cœur, Ada vient le chercher, et ils partent ensemble en se tenant les mains. */
	private static void retrouvailles(Etat e, Toile w, float t, float hc) {
		// si celui qui choisit est tout près, ils se retrouvent un peu plus loin, à côté du résonateur : il les voit en entier
		float pres = 1 - S(2.4f, 3.6f, (float) Math.hypot(e.lanceur.x, e.lanceur.z - .95f)), dx = -1.3f * pres, dz = -1.5f * pres;
		float a = t - 8.25f, b = t - 9.35f, k = S(0, .9f, a), j = S(0, 1.15f, b), op = 1 - S(T6 - .45f, T6 - .1f, t), v = Math.max(0, t - 11), pr = S(10.35f, 10.95f, t), mx = dx, my = .35f, mz = .95f + dz, gr = 1 + 1.5f * S(.7f, 1.6f, v);
		Vector3f pe = new Vector3f(0, hc, 0).lerp(new Vector3f(-1.05f + dx, .35f, 1 + dz), k), pa = new Vector3f(4, 13, -5).lerp(new Vector3f(.95f + dx, .35f, .85f + dz), out(j)); pa.x += sin(j * PI) * 2.2f; pa.z += sin(j * PI) * 1.2f;
		pe.lerp(new Vector3f(mx - .42f, my, mz), pr); pa.lerp(new Vector3f(mx + .42f, my, mz), pr);
		float ye = cl((float) Math.atan2(e.lanceur.x + 1.05f - dx, Math.max(.3f, e.lanceur.z - 1 - dz)), -1.2f, 1.2f), re = L(ye, PI / 2, S(9.7f, 10.2f, t)), ra = L(-.4f, -PI / 2, S(.6f, 1, j));
		if (v > 0) { float[] o = new float[3]; float s = 1 - S(0, 1, v); envol(v, 0, o); pe.set(mx * s + o[0], my + o[1], mz * s + o[2]); envol(v, PI, o); pa.set(mx * s + o[0], my + o[1], mz * s + o[2]); re = PI / 2 - v * v * 2.6f; ra = -PI / 2 - v * v * 2.6f; }
		pe.y += .06f * sin(t * 2.2f); pa.y += .06f * sin(t * 2.2f + 1.4f);
		float ma = S(10.2f, 10.8f, t), f = .2f * sin(t * 1.5f), oe = S(0, .4f, a) * op * (a > 0 ? 1 : 0), oa = S(0, .4f, b) * op * (b > 0 ? 1 : 0);
		w.image(M.HALO_B, pe.x, pe.y + 1.1f, pe.z, 3.4f * gr, 3.4f * gr, .44f, .82f, 1, .34f * oe); w.image(M.HALO_B, pa.x, pa.y + 1.1f, pa.z, 3.4f * gr, 3.4f * gr, .71f, .55f, 1, .34f * oa);
		corps(w, ELIAS, false, pe, re, S(-.1f, .6f, a) * gr, .35f * S(9, 9.3f, t) * (1 - S(9.55f, 9.8f, t)) - .25f * S(11, 11.5f, t), -1.25f * ma, f, -f + .25f * S(0, 1, v), .92f * oe);
		corps(w, ADA, true, pa, ra, .96f * gr, 0, -1.25f * ma - .5f * (1 - j) * (b > 0 ? 1 : 0), f, -f + .25f * S(0, 1, v), .92f * oa);
		// leurs mains se touchent
		float con = exp(-Math.abs(t - 10.95f) * 3); Vector3f p = new Vector3f(mx, 1.5f, mz), q = new Vector3f();
		if (con > .05f) for (int i = 0; i < 16; i++) { float g = i / 16f * TAU + t, l = 1.7f * con; q.set(p.x + cos(g) * l, p.y + sin(g) * l, p.z); seg(w, p, q, .06f, 0, .95f, .98f, 1, con, 0); }
		if (v > 0 && op > 0) for (int i = 0; i < 2; i++) { float c = i * PI; float[] o = new float[3]; trainee(w, (u, s) -> { envol(Math.max(0, v - u * .42f), c, o); s.set(o[0], 1.2f + o[1], o[2]); }, 1, 0, 26, .3f, i == 0 ? .4f : .72f, i == 0 ? .85f : .5f, 1, .95f * op); }
	}

	/** Le diadème descend dans sa traîne et se pose sur le front ; le vrai prend sa place juste après. */
	private static void diademe(Etat e, Toile w, float t, float F) {
		float a = F - .55f, k = S(0, 1.15f, a); if (a <= 0 || a > 1.25f || e.moi && k >= .995f) return;
		float fx = -sin(e.cap), fz = -cos(e.cap), x = e.lanceur.x + fx * .29f, z = e.lanceur.z + fz * .29f, y = e.lanceur.y + L(9, 1.8f, k), s = L(3, 1.27f, k), l = .6f * 30 / 16 * s;
		Voxels o = e.objet == null ? null : e.objet.apply("airain:echo_diadem"); float v = .25f * (1 - k) + .5f * exp(-Math.abs(a - 1.15f) * 4) + .08f;
		if (o != null) objet(w, o, new Matrix4f().translate(x, y, z).rotateY(PI + e.cap + (1 - k) * 7).scale(s), .6f / 32 * o.px, 1.6f, v, v * 1.3f, v * 1.4f);
		w.image(M.HALO_B, x, y, z, l, l, .5f, .9f, 1, .7f * (1 - k) + .8f * exp(-Math.abs(a - 1.15f) * 4) + .12f);
		for (int j = 0; j < 8; j++) { float g = j / 8f * TAU - t * 2; trainee(w, (u, p) -> { float r = (.25f + u * .9f) * s * .5f; p.set(x + cos(g + u * 2) * r, y + .1f + u * 4, z + sin(g + u * 2) * r); }, 1, 0, 8, .05f, j % 2 == 1 ? .5f : .75f, j % 2 == 1 ? .9f : .55f, 1, .7f * (1 - S(1.1f, 1.3f, a))); }
	}
}

package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;
import fr.chatmort.airain.gardien.CouronneGeo;

/**
 * 2.0 : le choix final, fin Empire. L'étoile entre dans la machine, le Cœur bat, un train d'engrenages s'ouvre au sol, douze arcs dentés
 * forment une sphère, un soleil d'airain s'y allume et son onde rallume les lampes de l'Empire ; les automates s'agenouillent et la couronne se pose.
 * L'origine est au pied de la machine, qui regarde vers +z ; d'après l'aperçu validé par Liam le 31 décembre 2026.
 */
public final class SceneRallumer implements Scene {
	public static final float T1 = 1.7f, T2 = 4.3f, T3 = 6.35f, T4 = 7.05f, T5 = 9.1f, T6 = 12.2f;
	/** Instant où la couronne touche la tête. */
	public static final float COURONNE = T5 + 2;
	/** Les battements du Cœur ; le premier allume la machine. */
	public static final float[] BT = {.95f, 1.7f, 2.3f, 2.8f, 3.2f, 3.55f, 3.85f, 4.12f, 4.36f, 4.6f, 4.84f, 5.08f, 5.32f, 5.56f, 5.8f, 6.04f, 12.6f, 13.2f, 13.8f};
	private static final float NCY = 1, NCZ = .45f, HAUT = 13.2f, MO = .2f;
	private static final float[] RIEN = {0, 0, 0};

	/** L'instant où l'arc i s'enclenche. */
	public static float clac(int i) { return T2 + .46f + i * .135f; }

	@Override public float duree() { return 17.4f; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .62f * S(0, .8f, t) * (1 - S(T4 - .02f, T4 + .12f, t)) + .25f * S(T3, T3 + .15f, t) * (1 - S(T4 - .02f, T4, t)); }
	@Override public float champ(float t) { return -.12f * S(T3, T4, t) * (1 - S(T4, T4 + .08f, t)) + (t > T4 ? .15f * exp(-(t - T4) * 2.5f) : 0); }
	@Override public float secousse(float t) {
		float s = coups(t, new float[] {T4, .75f, 2.6f});
		for (int i = 1; i < 16; i++) if (t > BT[i]) s = Math.max(s, (.03f + .006f * i) * exp(-(t - BT[i]) * 9));
		for (int i = 0; i < 12; i++) if (t > clac(i)) s = Math.max(s, .06f * exp(-(t - clac(i)) * 10));
		return s;
	}
	private static final int NUIT_H = 0x0a0d20, NUIT_B = 0x232b4e, AUBE_H = 0x38549c, AUBE_B = 0xffa04e;
	@Override public Ciel ciel(float t) {
		float I = t - T4, j = S(0, 1.6f, I), v = S(.3f, 2, t) * (1 - S(14, 17.2f, t)), a = .32f * j * (1 - S(13.6f, 17, t)) + (I > 0 ? 1.1f * exp(-I * 2.4f) : 0);
		return new Ciel(v, teinte(NUIT_H, AUBE_H, j), teinte(NUIT_B, AUBE_B, j), 1 - j, 0, v * (1 - j), new float[] {a, a * .82f, a * .55f});
	}

	private static float bat(float t) { float s = 0; for (float b : BT) if (t >= b) s = Math.max(s, exp(-(t - b) * 6)); return s; }
	/** De combien le mécanisme a tourné : un à-coup par battement, le gel, puis le plein régime. */
	private static float rot(float t) {
		float a = 0; for (int i = 1; i < 16; i++) if (t > BT[i]) a += .22f * back((t - BT[i]) / .24f);
		return t > T4 ? a + (t - T4) * 1.5f * (1 - S(T6, T6 + 1.6f, t) * .5f) : a;
	}

	// ------------------------------------------------------------ ce qui est tiré au sort, une fois pour toutes
	/** Roues verticales du fond : angle, distance, dents. */
	private static final float[][] VG = {{-2.35f, 17.5f, 30}, {-1.95f, 19.5f, 39}, {-1.45f, 21, 45}, {-.95f, 19.5f, 33}, {-.5f, 17.5f, 27}};
	/** Les trois anneaux de la sphère : dents, module, rayon intérieur, épaisseur, axe, vitesse. */
	private static final float[][] AN = {{60, .125f, 6.55f, .7f, .25f, 1, .1f, 1}, {48, .13f, 5.35f, .6f, 1, .15f, .3f, -1.35f}, {36, .14f, 4.25f, .5f, .3f, .2f, 1, 1.8f}};
	private static final Eclat[] E1 = new Eclat[312], E2 = new Eclat[420], E3 = new Eclat[60], E4 = new Eclat[70];
	/** Lampes : x, z, hauteur du poteau, distance. */
	private static final float[][] LA = new float[90][], VD = new float[90][], POU = new float[150][];
	static {
		Random r = new Random(7);
		for (int i = 0; i < E1.length; i++) { float a = r.nextFloat() * TAU, q = 5.5f + r.nextFloat() * 2; E1[i] = new Eclat(clac(i / 26), 0, cos(a) * q, sin(a) * q, (r.nextFloat() - .5f) * 3, (r.nextFloat() - .5f) * 14, (r.nextFloat() - .2f) * 11, (r.nextFloat() - .5f) * 14, -19, .35f + r.nextFloat() * .6f, .06f, .8f); }
		for (int i = 0; i < E2.length; i++) { float a = r.nextFloat() * TAU, b = (float) Math.asin(r.nextFloat() * 2 - 1), v = 10 + r.nextFloat() * 26; E2[i] = new Eclat(T4, 0, 0, 0, 0, cos(a) * cos(b) * v, sin(b) * v + 4, sin(a) * cos(b) * v, -11, .9f + r.nextFloat() * 1.6f, .09f, .7f); }
		for (int i = 0; i < E3.length; i++) { float a = r.nextFloat() * TAU; E3[i] = new Eclat(.42f, 0, 0, NCY, NCZ, cos(a) * 3 * r.nextFloat(), 1 + r.nextFloat() * 3, 1 + r.nextFloat() * 4, -19, .3f + r.nextFloat() * .4f, .03f, 0); }
		for (int i = 0; i < E4.length; i++) { float a = r.nextFloat() * TAU; E4[i] = new Eclat(COURONNE + .02f, 0, cos(a) * .3f, 1.95f, sin(a) * .3f, cos(a) * 3 * r.nextFloat(), 1.5f + r.nextFloat() * 3, sin(a) * 3 * r.nextFloat(), -6, .5f + r.nextFloat() * .8f, .035f, 0); }
		for (int i = 0; i < 90; i++) { float a = r.nextFloat() * TAU, d = 16 + (float) Math.pow(r.nextFloat(), .8) * 105; LA[i] = new float[] {cos(a), sin(a), 1.2f + r.nextFloat() * 2.4f, d}; }
		for (int i = 0; i < 90; i++) VD[i] = new float[] {i < 54 ? 1.8f + i / 54f * 4.4f : T4 + .02f + r.nextFloat() * .5f, r.nextFloat() * TAU, i < 54 ? 12.6f : 2 + r.nextFloat() * 9, 2 + r.nextFloat() * 3, 1 + r.nextFloat() * 1.7f, .9f + r.nextFloat() * .8f, (r.nextFloat() - .5f) * 2};
		for (int i = 0; i < 150; i++) POU[i] = new float[] {r.nextFloat() * TAU, 2 + r.nextFloat() * 24, r.nextFloat() * 13, .25f + r.nextFloat() * .5f, r.nextFloat() * 9};
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, I = t - T4, A = rot(t), b = bat(t), nb = t > T3 ? 0 : b, k = e.place, SO = Math.max(3.2f, HAUT * k), jour = S(0, 1.6f, I);
		boolean gel = t > T3 && t < T4;
		if (t > 14.4f) { lampes(e, w, t, I); return; }                                      // le ciel et les lampes s'éteignent en dernier
		float ch = cl(nb * .45f + (I > 0 ? .9f * exp(-I * 1.6f) : 0)) + (t < T4 ? .6f * S(T1, T1 + .8f, t) * (gel ? .4f : 1) : .45f), re = 1 - S(T6 + .7f, T6 + 2, t);
		etoile(e, w, t);
		mecanisme(e, w, t, A, nb, ch, re, jour, gel);
		pistons(e, w, t, I, A, ch, re);
		sphere(w, t, I, SO, k, gel);
		soleil(w, t, I, SO, k, b);
		// l'onde qui court sur le paysage
		if (I > 0 && I < 3.2f) { float R = I * 46; for (int i = 0; i < 3; i++) onde(e, w, Math.max(.05f, R - i * 4.5f) * 1.1f, .1f, 1, .81f, .48f, .95f * (1 - S(1, 3.2f, I)) / (1 + i * .7f)); muraille(e, w, R, 7 * (1 - S(.3f, 2.6f, I)), .75f * (1 - S(.6f, 2.6f, I))); }
		if (I > 0) { float o = .5f * exp(-I * .7f) + .14f * (1 - S(T6, T6 + 1.5f, t)), d = Math.min(14, I * 55); tapis(e, w, M.HALO_B, 0, 0, d, 0, .07f, 1, .61f, .24f, q -> o); }
		lampes(e, w, t, I);
		if (t > T5) automates(e, w, t);
		couronne(e, w, t, SO, k);
		etincelles(w, E1, t, 0, SO, 0, 1, .92f, .65f, 1, .45f, .1f, .05f); etincelles(w, E2, t, 0, SO, 0, 1, .9f, .55f, 1, .4f, .08f, .09f); etincelles(w, E3, t, 0, 0, 0, 1, 1, .9f, 1, .7f, .3f, .05f);
		etincelles(w, E4, t, e.lanceur.x, e.lanceur.y, e.lanceur.z, 1, .95f, .7f, 1, .6f, .15f, .05f);
		// la vapeur des pistons, puis celle de l'embrasement
		for (float[] d : VD) { float a = t - d[0], q = a / d[5]; if (a <= 0 || q >= 1) continue; float r = d[2] + a * 1.4f, x = cos(d[1]) * r + d[6] * q, z = sin(d[1]) * r, g = e.sol.y(x, z), s = d[4] * (.7f + q * 2.6f); if (Float.isNaN(g)) continue;
			w.image(M.FUMEE, x, g + .4f + d[3] * a * (1 - q * .35f), z, s, s, .91f, .86f, .8f, .3f * S(0, .15f, q) * (1 - q)); }
		// la poussière d'or dans l'aube
		if (I > .4f) { Vector3f p = new Vector3f(), q = new Vector3f(); float o = .75f * S(.4f, 1.2f, I) * (1 - S(T6, T6 + 1.5f, t));
			for (float[] d : POU) { float y = (d[2] + t * d[3]) % 13, a = d[0] + t * .12f, f = o * (.5f + .5f * sin(t * 4 + d[4])); p.set(cos(a) * d[1], y, sin(a) * d[1]); q.set(p.x, y + .09f, p.z); seg(w, p, q, .035f, .035f, 1, .8f, .4f, f, f * .5f); } }
	}

	/** L'étoile quitte la main du joueur et se loge dans la niche ; puis la lueur du Cœur. */
	private static void etoile(Etat e, Toile w, float t) {
		float b = bat(t);
		if (t < .6f) { float k = S(.12f, .42f, t), x = L(e.lanceur.x + .35f, 0, k), y = L(e.lanceur.y + 1.3f, NCY, k), z = L(e.lanceur.z - .7f, NCZ, k), s = L(1, .35f, k);
			for (int i = 0; i < 2; i++) { float l = (i == 0 ? .13f : .2f) * s; Matrix4f m = new Matrix4f().translate(x, y, z).rotateY(t * 7 + i * PI / 4);
				float[][] c = {{l, 0, 0}, {0, 0, l * .5f}, {-l, 0, 0}, {0, 0, -l * .5f}}; Vector3f p = new Vector3f();
				for (int f = 0; f < 4; f++) for (int h = -1; h < 2; h += 2) { float[] a = c[f], d = c[(f + 1) % 4]; float[][] q = {a, d, {0, h * l * 1.5f, 0}, {0, h * l * 1.5f, 0}}; for (float[] v : q) { m.transformPosition(v[0], v[1], v[2], p); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, 1, .98f, .9f, 1); } } }
			w.image(M.HALO_B, x, y, z, 1.6f * s, 1.6f * s, 1, .94f, .75f, 1); }
		// les cercles de lumière que chaque battement envoie au sol
		int n = -1; for (float x : BT) if (x <= t) n++;
		for (int i = 0; i < 5; i++) { if (n - i < 0 || t > T3 && t < T6 + .3f) continue; float a = t - BT[n - i]; if (a < .75f) anneau(e, w, 0, 0, (1 + a * (t < T1 ? 18 : 34)) / 2, .17f, 1, .48f, .16f, .9f * (1 - a / .75f)); }
	}

	private static void mecanisme(Etat e, Toile w, float t, float A, float nb, float ch, float re, float jour, boolean gel) {
		float ou = S(T1, T1 + .9f, t), ty = L(-.3f, .03f, ou) - (1 - re) * .3f; Matrix4f m = new Matrix4f();
		// le train planétaire : le soleil denté, ses six satellites, la grande couronne
		w.op = ou * re; if (w.op > .02f) { roue(w, aPlat(0, ty, 0, A).scale(L(.4f, 1, out((t - T1) / .7f))), 24, MO, 1.75f, .12f, -4, ch); }
		float wc = A * 24 / 78;
		for (int i = 0; i < 6; i++) { float a = wc + i * PI / 3, k = back((t - T1 - .25f - i * .09f) / .35f); w.op = cl(k) * re; if (t < T1 + .25f + i * .09f || w.op < .02f) continue;
			roue(w, aPlat(cos(a) * 7.8f, ty + .01f, -sin(a) * 7.8f, a + PI + PI / 15 - 24 / 15f * (A - a)).scale(Math.max(.01f, k)), 15, MO, .8f, .14f, -3, ch); }
		w.op = S(T1 + .5f, T1 + 1, t) * re; if (w.op > .02f) couronneInterieure(w, aPlat(0, ty, 0, 0).scale(L(.8f, 1, out((t - T1 - .5f) / .5f))), 54, MO, 12.1f, .12f, ch * .8f);
		w.op = 1;
		anneau(e, w, 0, 0, 13, .18f, 1, .6f, .23f, (.25f * ou + .6f * nb * ou) * re * (gel ? .1f : 1) * (1 - jour * .7f));
		// les roues géantes qui sortent de terre au fond
		for (int i = 0; i < 5; i++) { float k = back((t - 2.15f - i * .17f) / .75f), d = 1 - S(T6 + .3f + i * .1f, T6 + 1.6f, t); if (t < 2.15f + i * .17f || k * d <= 0) continue;
			int n = (int) VG[i][2]; float a = VG[i][0], r = VG[i][1] * 1.05f, x = cos(a) * r, z = sin(a) * r, R = n * .24f, g = relief(e, x, z); if (Float.isNaN(g) || Math.abs(g) > 5) continue;
			m.identity().translate(x, g + L(-R - 1.6f, .3f, k * d), z).rotateY(PI / 2 - a).rotateZ((i % 2 == 1 ? 1 : -1) * A * 24 / n * 1.4f);
			roue(w, m, n, .24f, n * .24f * .62f, 1.3f, -3, ch * .75f); }
	}

	private static void pistons(Etat e, Toile w, float t, float I, float A, float ch, float re) {
		if (t < 2.2f || re <= .01f) return;
		Matrix4f m = new Matrix4f(), q = new Matrix4f(); float bas = Math.max(.6f, e.place);
		for (int i = 0; i < 24; i++) {
			float a = (i + .5f) / 24 * TAU, x = cos(a) * 12.9f, z = sin(a) * 12.9f, s = out((t - 2.2f - (i % 12) * .07f) / .4f) * re, h, g = e.sol.y(x, z);
			if (t < 2.2f + (i % 12) * .07f || s <= .01f || Float.isNaN(g)) continue;
			if (t < T3) h = 1.1f + 2.6f * (float) Math.pow(.5f + .5f * sin(A * 7 + i * TAU / 6), 2) * S(2.6f, 4, t) + 1.2f * S(4, 6, t);
			else if (t < T4) h = L(3, .35f, cl((t - T3) / .12f)); else h = L(.35f, 5.4f + .5f * sin(i * TAU / 3), back(I / .4f));
			h *= bas; m.identity().translate(x, g, z).rotateY(-a);
			boite(w, M.AIRAIN, q.set(m).translate(0, .55f * s - .05f, 0).scale(1.5f, 1.1f * s, 1.5f), 1, 1, 1, .3f + ch * .3f, .17f + ch * .2f, .05f + ch * .06f);
			boite(w, M.VOXEL, q.set(m).translate(0, (1 + h / 2) * s, 0).scale(.55f, h * s, .55f), .66f, .62f, .55f, .1f + ch * .35f, .09f + ch * .3f, .07f + ch * .22f);
			boite(w, M.AIRAIN, q.set(m).translate(0, (1.25f + h) * s, 0).scale(1.35f, .55f * s, 1.35f), 1, 1, 1, .32f + ch * .6f, .17f + ch * .35f, .04f + ch * .1f);
			if (I > 0) { float l = (2.1f + .4f * sin(t * 23 + i * 2)) * s; w.image(M.HALO_B, x, g + (1.9f + h) * s, z, l, l, 1, .69f, .29f, S(.1f, .5f, I) * re * .9f); } }
	}

	/** Les douze arcs dentés qui s'enclenchent en trois anneaux, et l'airain fondu qui monte vers leur centre. */
	private static void sphere(Toile w, float t, float I, float SO, float k, boolean gel) {
		if (t < T2 || t > T6 + 1.2f) return;
		float tour = (t < T3 ? S(T2 + 1.9f, T3 - .05f, t) * Math.max(0, t - T2 - 1.9f) * 3.2f : (T3 - T2 - 1.9f) * 3.2f) + (I > 0 ? I * 1.5f + 2.2f * (1 - exp(-I * 1.4f)) : 0), r = S(T6, T6 + 1.15f, t);
		Matrix4f m = new Matrix4f();
		for (int j = 0; j < 3; j++) { float[] n = AN[j]; Vector3f ax = new Vector3f(n[4], n[5], n[6]).normalize(), a0 = new Vector3f(1, .3f * j, 0).normalize();
			Quaternionf q = axe(n[7] * tour, ax.x, ax.y, ax.z).mul(axe(.5f + j * 1.05f, a0.x, a0.y, a0.z));
			for (int i = 0; i < 4; i++) { float d = clac(j * 4 + i) - .34f, v = cl((t - d) / .34f), c = 1 - v * v * v, cla = v >= 1 ? exp(-(t - d - .34f) * 7) : 0, an = i * PI / 2 + PI / 4 + j * .5f;
				w.op = S(0, .25f, v) * (1 - S(.8f, 1, r)); if (w.op < .02f) continue;
				float x = L(cos(an) * 26 * c * k, 0, r * r), y = L((18 + j * 5) * c * k + SO, NCY, r * r), z = L(sin(an) * 26 * c * k, NCZ, r * r), s = Math.max(.02f, k * (1 + (I > 0 ? .12f * exp(-I * 3) * sin(I * 22) : 0)) * (1 - r * r));
				m.identity().translate(x, y, z).rotate(q); if (v < 1) m.rotate(axe(c * 5 * (i % 2 == 1 ? 1 : -1), AX.x, AX.y, AX.z));
				int nd = (int) n[0]; arc(w, m.scale(s), nd, n[1], n[2], n[3], -3, i * nd / 4, (i + 1) * nd / 4, cla * 1.2f + (I > 0 ? .32f + exp(-I * 2) : .2f + .25f * S(T2, T3, t) * (gel ? 0 : 1))); } }
		w.op = 1;
		if (t > T2 + .3f && t < T3 + .1f) { float h = S(T2 + .3f, T2 + 1.3f, t), o = .95f * (1 - S(T3 - .02f, T3 + .1f, t));
			for (int j = 0; j < 6; j++) { final int f = j; trainee(w, (u, p) -> { float x = u * h, a = f * PI / 3 + x * 7 - t * 6, R = .55f + 3.1f * k * sin(x * PI) * (1 - x * .35f); p.set(cos(a) * R, 1.6f + x * (SO - 1.6f), sin(a) * R); }, 0, 1, 26, .17f, 1, j % 2 == 1 ? .45f : .78f, j % 2 == 1 ? .1f : .32f, o); } }
	}

	private static void soleil(Toile w, float t, float I, float SO, float k, float b) {
		// le grain où toute la lumière se retire
		if (t > .42f || b > 0) { float x = 0, y, z, l, a;
			if (t < T2) { y = NCY; z = NCZ; l = 1.2f + 3.2f * b + (t > .42f && t < .95f ? .8f * exp(-(t - .42f) * 3) : 0); a = cl(b + (t > .42f ? .35f : 0)); }
			else if (t < T4) { float q = S(T2, T2 + .6f, t); y = L(NCY, SO, q); z = L(NCZ, 0, q); l = L(2 + 3.84f * S(T2, T3, t) + b, .55f, S(T3, T3 + .25f, t)); a = 1; }
			else { float q = S(T6 + .2f, T6 + 1.1f, t); y = NCY; z = NCZ + .1f; l = 1.1f + 2.4f * b; a = q * (.45f + .55f * b) * (1 - S(13.9f, 14.4f, t)); }
			w.image(M.HALO_B, x, y, z, l, l, 1, .95f, .8f, a); }
		float rs = S(T6, T6 + 1.1f, t); if (I <= 0 || rs >= 1) return;
		float q = rs * rs, y = L(SO, NCY, q), z = L(0, NCZ, q), sr = 2.5f * k * back(I / .45f) * (1 - rs) * (1 + .02f * sin(t * 9)), ec = exp(-I * 2.6f), v = 1 - rs, l;
		boule(w, M.PLASMA, 0, y, z, sr, t * .5f, t * .02f);
		l = sr * 4.6f + ec * 44; w.image(M.HALO_B, 0, y, z, l, l, 1, .82f, .48f, cl(.75f + ec) * v);
		l = sr * 10 + ec * 70; w.image(M.HALO_B, 0, y, z, l, l, 1, .54f, .16f, .45f * v + ec * .4f);
		for (int i = 0; i < 2; i++) imageTournee(w, M.RAYONS, 0, y, z, sr * (i == 1 ? 14 : 10) * (1 + .05f * sin(t * 3 + i)) + ec * 30, t * (i == 1 ? .16f : -.11f), 1, .66f, .28f, (.5f + ec * .5f) * v);
	}

	/** Le front de l'onde : un mur de lumière qui suit le relief. */
	private static void muraille(Etat e, Toile w, float r, float h, float a) {
		if (a <= .004f || r < .05f) return;
		int N = 96;
		for (int i = 0; i < N; i++) { float a0 = i / (float) N * TAU, a1 = (i + 1) / (float) N * TAU, x0 = cos(a0) * r, z0 = sin(a0) * r, x1 = cos(a1) * r, z1 = sin(a1) * r, y0 = relief(e, x0, z0), y1 = relief(e, x1, z1), u = 9f / N;
			if (Float.isNaN(y0) || Float.isNaN(y1) || Math.abs(y0 - y1) > 6) continue;
			w.s(M.MUR_B, x0, y0 - .2f, z0, i * u, 1, 1, .69f, .3f, a); w.s(M.MUR_B, x1, y1 - .2f, z1, (i + 1) * u, 1, 1, .69f, .3f, a); w.s(M.MUR_B, x1, y1 + h, z1, (i + 1) * u, 0, 1, .69f, .3f, a); w.s(M.MUR_B, x0, y0 + h, z0, i * u, 0, 1, .69f, .3f, a); }
	}

	/** Les lampes de l'Empire, rallumées une à une par l'onde ; dans une salle, elles bordent la salle. */
	private static void lampes(Etat e, Toile w, float t, float I) {
		if (I <= 0) return;
		float fin = 1 - S(14, 17, t);
		for (int i = 0; i < LA.length; i++) { float[] d = LA[i]; float r = e.couvert ? 8.5f + (d[3] - 16) * .1f : d[3], a = I - r / 46; if (a <= 0) continue;
			float x = d[0] * r, z = d[1] * r, g = relief(e, x, z), s = S(0, .12f, a) * fin, h = d[2] * (e.couvert ? .6f : 1); if (Float.isNaN(g) || s < .01f) continue;
			boite(w, M.AIRAIN, new Matrix4f().translate(x, g + h * s / 2 - .1f, z).scale(.18f, h * s, .18f), .6f, .5f, .45f, .1f, .06f, .02f);
			float l = (1.5f + 5 * exp(-a * 4) + .12f * sin(t * 7 + i)) * s; w.image(M.HALO_B, x, g + h * s + .15f, z, l, l, 1, i % 4 == 0 ? .6f : .81f, i % 4 == 0 ? .29f : .5f, .95f * fin); }
	}

	private static final float[] OR = {1, .886f, .66f}, LUI = {.52f, .33f, .09f};
	/** Les automates d'autrefois se dressent en lumière, puis mettent un genou à terre devant celui qui a choisi. */
	private static void automates(Etat e, Toile w, float t) {
		float ge = S(T5 + .95f, T5 + 1.4f, t), op = 1 - S(T6, T6 + .9f, t); if (op <= .02f) return;
		for (int i = 0; i < 12; i++) { float A = i < 6 ? -.42f - i * .36f : -(PI - .42f) + (i - 6) * .36f, r = 8.2f + (i % 2) * 1.5f, x = cos(A) * r, z = sin(A) * r, a = t - T5 - .1f - (i % 6) * .13f, k = out(a / .55f), g = e.sol.y(x, z); if (a <= 0 || Float.isNaN(g)) continue;
			w.op = cl(.86f * k * op * (1 + .6f * exp(-Math.max(0, a - .4f) * 4)));
			Matrix4f m = new Matrix4f().translate(x, g + L(-2.6f, 0, k) - .52f * ge, z).rotateY((float) Math.atan2(e.lanceur.x - x, e.lanceur.z - z)).scale(1.2f);
			membre(w, m, 0, 32, .5f * ge, 8, 8, 8, 0, 36, 2); membre(w, m, 0, 0, .12f * ge, 16, 14, 9, 0, 25, 0); membre(w, m, 0, 0, .12f * ge, 10, 5, 7, 0, 15.5f, 0);
			membre(w, m, 11, 31, -1.1f * ge, 5, 22, 6, 11, 20, 0); membre(w, m, -11, 31, -.1f * ge, 5, 22, 6, -11, 20, 0); membre(w, m, 4.5f, 14, -1.3f * ge, 6, 14, 6, 4.5f, 7, 0); membre(w, m, -4.5f, 14, .9f * ge, 6, 14, 6, -4.5f, 7, 0);
			Vector3f p = m.transformPosition(0, 2.25f, .42f, new Vector3f()); w.image(M.HALO_B, p.x, p.y, p.z, .66f, .66f, 1, .96f, .85f, S(.5f, .7f, a) * op); }
		w.op = 1;
	}
	private static void membre(Toile w, Matrix4f m, float px, float py, float rx, float l, float h, float p, float x, float y, float z) {
		partie(w, M.AIRAIN, new Matrix4f(m).translate(px / 16, py / 16, 0).rotateX(rx), l, h, p, x - px, y - py, z, OR, LUI, 1);
	}

	private static final int[] TEINTES = {0xd9a552, 0xa56a28, 0xffe39a, 0x7a4a20, 0x8d5a24, 0xc98f3f, 0x6b3f1a};
	/** La couronne descend du soleil et se pose sur la tête ; la vraie prend sa place juste après. */
	private static void couronne(Etat e, Toile w, float t, float SO, float k0) {
		float a = t - T5 - .35f, k = S(0, 1.65f, a); if (a <= 0 || a > 1.75f || e.moi && k >= .995f) return;
		float x = L(0, e.lanceur.x, S(0, .8f, k)), y = L(SO - 1.5f * k0, e.lanceur.y + 1.41f, k), z = L(0, e.lanceur.z, S(0, .8f, k)), s = L(3.2f, .97f, S(.2f, .95f, k)), v = 1 - k + 1.8f * exp(-Math.abs(a - 1.67f) * 5);
		Matrix4f m = new Matrix4f().translate(x, y, z).rotateY(PI + e.cap * k + (1 - k) * 9).scale(s), q = new Matrix4f();
		for (float[] c : CouronneGeo.SEULE) { float[] n = teinte(TEINTES[Math.min(6, (int) c[6])]);
			boite(w, M.VOXEL, q.set(m).translate(-(c[0] + c[3] / 2) / 16, -(c[1] + c[4] / 2) / 16, -(c[2] + c[5] / 2) / 16).scale(c[3] / 16 * 1.02f, c[4] / 16 * 1.02f, c[5] / 16 * 1.02f), n[0], n[1], n[2], n[0] * (.2f + .5f * v), n[1] * (.2f + .45f * v), n[2] * (.1f + .3f * v)); }
		if (k < 1) for (int j = 0; j < 12; j++) { float g = j / 12f * TAU + t * 2; trainee(w, (u, p) -> { float r = (.35f + u * 1.1f) * s * .6f; p.set(x + cos(g + u) * r, y + .3f + u * 3.6f, z + sin(g + u) * r); }, 1, 0, 7, .05f, 1, .75f, .35f, .7f * (1 - S(1.5f, 1.75f, a))); }
	}
}

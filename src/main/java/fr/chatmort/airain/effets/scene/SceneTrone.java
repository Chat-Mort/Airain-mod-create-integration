package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : les décrets du trône et le rappel au trône, d'après l'aperçu validé par Liam le 31 décembre 2026. Les chants du solium sont dans SceneChant.
 * L'origine est au pied du siège, qui regarde vers +z ; e.place réduit toute la scène dans une petite salle (SceneClient s'en charge).
 */
public final class SceneTrone {
	private SceneTrone() {}

	/** Le coup de sceau. */
	public static final float TD = 2.7f;
	static final float PY = 5.1f, PZ = 3.2f, LP = 3.1f, HP = 4.1f;
	static final float[] ORV = {1, .9f, .6f}, ORB = {1, .45f, .1f}, FER = {.34f, .46f, .95f};

	// ------------------------------------------------------------ outils communs aux deux sièges
	/** Un éclat de lumière parti à l'instant h, qui s'éteint à la vitesse d. */
	static float ex(float t, float h, float d) { return t > h ? exp(-(t - h) * d) : 0; }
	static Eclat[] gerbe(int n, float t0, float x, float y, float z, float v, float h, float l, float vie) {
		Eclat[] r = new Eclat[n];
		for (int i = 0; i < n; i++) { float a = al() * TAU; r[i] = new Eclat(t0 + al() * .04f, 0, x + cos(a) * .15f, y, z + sin(a) * .15f, cos(a) * v * (.4f + al()), h * (.3f + al()), sin(a) * v * (.4f + al()), -19, vie * (.6f + al()), l, 0); }
		return r;
	}
	static Eclat[] joindre(List<Eclat[]> l) { var r = new ArrayList<Eclat>(); for (Eclat[] q : l) r.addAll(List.of(q)); return r.toArray(new Eclat[0]); }
	/** Des anneaux qui courent au sol : instant, x, z, vitesse. */
	static void ondes(Etat e, Toile w, float t, float r, float g, float b, float... l) {
		for (int i = 0; i < l.length; i += 4) { float a = t - l[i]; if (a > 0 && a < .9f) choc(e, w, l[i + 1], l[i + 2], a * l[i + 3], r, g, b, 1 - a / .9f); }
	}
	/** Vu par ses propres yeux, une lumière trop proche s'efface. */
	static float pres(Etat e, Toile w, Vector3f p) { return e.moi ? S(.8f, 3.4f, w.oeil.distance(p)) : 1; }
	static void halo(Toile w, float x, float y, float z, float l, float r, float g, float b, float a) { w.image(M.HALO_B, x, y, z, l, l, r, g, b, a); }
	static final float[] EA = {.3f, .16f, .035f};
	/** Un cylindre debout, posé en « t », de rayon r0 en bas et r1 en haut. */
	static void fut(Toile w, M m, Matrix4f t, int n, float r0, float r1, float h, float y, float[] c, float[] em) { tourner(w, m, new Matrix4f(t).translate(0, y, 0).rotateX(-PI / 2), n, c, em, 0, 0, r0, 0, r1, h, 0, h); }

	// ------------------------------------------------------------ l'ouverture des décrets
	private static final Eclat[] SCEAU = gerbe(120, TD, 0, 4.7f, 3.2f, 7, 7, .035f, .6f), PISTONS;
	private static final Bouffee[] VAPEURS = new Bouffee[24];
	private static final float[][] LAMBEAUX = new float[70][7];
	private static float px(int i) { return (i % 2 == 1 ? 1 : -1) * (3 + (i >> 1) * 1.15f); }
	private static float pz(int i) { return -1.7f + (i >> 1) * .75f; }
	private static float ph(int i) { return 3.7f + .7f * (2 - (i >> 1)); }
	static {
		var l = new ArrayList<Eclat[]>(); for (int i = 0; i < 6; i++) l.add(gerbe(12, .65f + i * .13f, px(i), ph(i), pz(i), 1.2f, 3, .03f, .4f)); PISTONS = joindre(l);
		for (int i = 0; i < 24; i++) VAPEURS[i] = new Bouffee(.7f + i % 6 * .13f + al() * .2f, 0, px(i % 6), ph(i % 6), pz(i % 6), 0, 2.5f, 0, .7f + al() * .6f, .9f + al() * .6f, .91f, .8f, .68f, .3f);
		for (float[] d : LAMBEAUX) { d[0] = (al() - .5f) * LP; d[1] = (al() - .5f) * HP; d[2] = (al() - .5f) * 7; d[3] = al() * 5; d[4] = (al() - .5f) * 7; d[5] = al() * 12 - 6; d[6] = .16f + al() * .3f; }
	}
	static float voileD(float t, float D) { return .4f * S(.1f, 1, t) * (1 - S(D - 1.4f, D, t)); }

	/** Sceau d'engrenages, roue dressée, pistons, rouleau d'airain, tampon. titre : 0 guerre, 1 forge, 2 prospérité. */
	static void decret(Etat e, Toile w, int titre, float D) {
		float t = e.t, f = ex(t, TD, 3.2f), fin = 1 - S(D - 1.3f, D - .2f, t); Matrix4f m = new Matrix4f();
		sceau(e, w, 4, out((t - .2f) / .7f) * (1 + .12f * S(TD, TD + .3f, t)), t * .35f + S(TD, TD + 1, t) * 1.2f, fin, -.1f + .8f * f);
		// la grande roue dressée : devant le dossier s'il y a un mur juste derrière
		float kd = back((t - .5f) / .9f) * (1 - S(D - 1, D - .1f, t)), zd = e.arriere < 1.7f ? -.47f : -1.25f, tr = t * .5f + S(TD, TD + .8f, t) * 1.5f;
		if (kd > .02f) { rouage(w, m.translation(0, -3.4f + 5.7f * kd, zd).rotateZ(tr), 40, .085f, 2.55f, .22f, 3, -.05f + .6f * f, 1);
			for (int i = 0; i < 2; i++) rouage(w, m.translation((i == 1 ? 1 : -1) * 3.6f, -3 + 4.3f * kd + (i == 1 ? 2.3f : 0), zd + .05f).rotateZ(-tr * 40 / 18), 18, .085f, .7f, .2f, 3, -.05f + .45f * f, 1); }
		for (int i = 0; i < 6; i++) { float k = back((t - .45f - i * .13f) / .35f) * (1 - S(D - 1.1f + i * .1f, D - .4f + i * .1f, t)), h = ph(i) - .5f; if (k <= .01f) continue;
			m.translation(px(i), -ph(i) * (1 - k) - .35f * ex(t, TD, 9) + .12f * sin(t * 3 + i) * S(3, 4, t), Math.max(pz(i), .55f - e.arriere));
			fut(w, M.AIRAIN, m, 10, .2f, .2f, h, 0, LAITON, EA); fut(w, M.VOXEL, m, 10, .34f, .34f, .3f, h * .35f - .15f, c(.36f, .23f, .13f), c(.1f, .05f, .01f)); fut(w, M.VOXEL, m, 10, .34f, .34f, .3f, h * .7f - .15f, c(.36f, .23f, .13f), c(.1f, .05f, .01f));
			fut(w, M.AIRAIN, m, 12, .42f, .42f, .35f, h - .17f, LAITON, EA); fut(w, M.VOXEL, m, 10, .26f, .26f, .2f, h + .15f, c(.36f, .23f, .13f), c(.1f, .05f, .01f)); }
		page(e, w, titre, t, f);
		// le tampon recule pour prendre de l'élan, puis frappe
		if (t > 1.7f && t < TD + .7f) { float ka = S(1.7f, 2.35f, t), kb = vite(cl((t - 2.45f) / (TD - 2.45f))), kc = S(TD + .12f, TD + .7f, t);
			m.translation(0, PY - .62f + 3 * kc, PZ + .1f + (1 - kb) * (2.2f + .9f * ka) + 3 * kc).scale(.15f + .8f * back((t - 1.7f) / .4f) * (1 - kc) + .001f);
			tourner(w, M.AIRAIN, m, 20, LAITON, EA, 0, .05f, 1, .05f, 1, .35f, .8f, .35f, .45f, .8f, 0, .8f); tourner(w, M.VOXEL, m, 12, c(.35f, .1f, .1f), c(.11f, .015f, .015f), 0, .7f, .2f, .7f, .2f, 2.15f, 0, 2.15f); tourner(w, M.AIRAIN, m, 14, LAITON, EA, 0, 2.02f, .36f, 2.02f, .36f, 2.38f, 0, 2.38f);
			rouage(w, new Matrix4f(m).translate(0, 0, .05f).rotateZ(t * 3 * (1 - kb)), 24, .09f, .9f, .24f, 0, 0, 1); }
		boolean la = t > 1 && t < TD + .02f; if (la) { Vector3f v = new Vector3f(0, PY, PZ).sub(w.oeil); float d = Math.max(.1f, v.length()), k = 1 + 2.6f / d; v.mul(k).add(w.oeil); halo(w, v.x, v.y, v.z, 7 * k, 1, .69f, .25f, .4f * S(1.1f, 1.6f, t)); }   // repoussé derrière la page, sinon il la traverse
		nappe(e, w, 0, 0, 15, 1, .6f, .19f, .28f * S(.2f, 1, t) * fin + .4f * f);
		ondes(e, w, t, 1, .75f, .38f, .35f, 0, 0, 14, TD, 0, 0, 20, TD + .12f, 0, 0, 16);
		float a = t - TD; if (titre != 1 && a > 0 && a < 1.3f) for (float[] d : LAMBEAUX) { float s = d[6] * (1 - S(.9f, 1.3f, a)); m.translation(d[0] + d[2] * a, Math.max(.05f, PY + d[1] + d[3] * a - 8 * a * a), PZ + d[4] * a).rotate(axe(d[5] * a, .55f, .77f, .33f)).scale(s, s, .04f); boite(w, M.PARCHEMIN, m, 1, 1, 1, .6f, .4f, .2f); }
		etincelles(w, SCEAU, t, 0, 0, 0, 1, .9f, .6f, 1, .45f, .1f, .05f); etincelles(w, PISTONS, t, 0, 0, 0, 1, .9f, .6f, 1, .45f, .1f, .05f);
		for (Bouffee v : VAPEURS) bouffee(w, v, t, 0, 0, 0);
		eclair(w, 0, PY - .5f, PZ + .4f, 15 * f, 1, .78f, .42f, f);
	}

	/** Le rouleau d'airain qui se déroule, son texte en lettres brûlantes. Au décret de la forge, il fond ensuite sur l'enclume. */
	private static void page(Etat e, Toile w, int titre, float t, float f) {
		boolean fond = titre == 1 && t > TD; if (t <= 1 || t >= (titre == 1 ? 3.95f : TD + .02f)) return;
		Matrix4f m = new Matrix4f(); float s = S(1, 1.15f, t) + .001f, kh = Math.max(.02f, out((t - 1.05f) / .75f));
		if (fond) { float ft = S(2.8f, 3.9f, t); m.translation(0, PY + .1f * sin(t * 2) - 1.2f * ft, L(PZ, Forge.AZ, S(2.8f, 3.3f, t)) + .25f * ex(t, TD, 10)).rotateY(.05f * sin(t * 1.4f)).scale(1 - .8f * ft, Math.max(.02f, 1 - ft), 1); }
		else m.translation(0, PY + .1f * sin(t * 2), PZ + .25f * ex(t, TD, 10)).rotateY(.05f * sin(t * 1.4f)).rotateX(-.12f).scale(s);
		Vector3f p = new Vector3f(), n = new Vector3f(); float encre = Math.min(1, S(1.4f, 2.3f, t) * (.75f + .25f * sin(t * 9)) + 1.5f * f), er = .34f + .6f * f, eg = .3f + .5f * f, eb = .24f + .4f * f;
		for (int c = 1; c >= -1; c -= 2) { m.transformDirection(n.set(0, 0, c)).normalize(); m.transformPosition(p.set(0, 0, .02f * c)); if (new Vector3f(w.oeil).sub(p).dot(n) <= 0) continue;
			for (int k = 0; k < 2; k++) { if (k == 1 && encre < .01f) break; for (int i = 0; i < 4; i++) { float u = i == 0 || i == 3 ? 0 : 1, v = i < 2 ? 1 : 0; m.transformPosition(c * (u - .5f) * LP, HP / 2 - v * HP * kh, c * (.02f + .03f * k), p);
				if (k == 0) w.s(M.PARCHEMIN, p.x, p.y, p.z, u, v * kh, Math.min(1, .62f * lumiere(n, 0) + er), Math.min(1, .62f * lumiere(n, 1) + eg), Math.min(1, .62f * lumiere(n, 2) + eb), 1);
				else w.s(M.ENCRE, p.x, p.y, p.z, (titre + u) / 3, v * kh, encre, encre, encre, 1); } } }
		for (int i = 0; i < 2; i++) { Matrix4f q = new Matrix4f(m).translate(-LP / 2 - .15f, i == 0 ? HP / 2 + .1f : HP / 2 - HP * kh - .1f, 0).rotateY(PI / 2).rotateZ(i == 0 ? 0 : kh * 16);
			tourner(w, M.AIRAIN, q, 14, LAITON, EA, 0, 0, .17f, 0, .17f, LP + .3f, 0, LP + .3f); for (int j = 0; j < 2; j++) rouage(w, new Matrix4f(q).translate(0, 0, j == 0 ? -.11f : LP + .29f), 12, .05f, .1f, .12f, 0, .05f, 1); }
	}

	// ------------------------------------------------------------ une épée géante, pointe en bas à l'origine de « m »
	static void epee(Toile w, Matrix4f m, float l, float ch) {
		float[] a = c(.05f + .55f * ch, .03f + .3f * ch, .01f + .1f * ch), b = c(.26f + .5f * ch, .13f + .24f * ch, .03f), r = c(.1f + .1f * ch, .01f, .01f), acier = c(.74f, .66f, .52f), rouge = c(.48f, .1f, .11f);
		decoupe(w, m, .06f, acier, a, 0, 0, .3f, .75f, .26f, l * .72f, -.26f, l * .72f, -.3f, .75f);
		bloc(w, M.VOXEL, m, .1f, l * .66f, .17f, 0, l * .36f, 0, ZERO, c(1, .85f, .54f));
		bloc(w, M.AIRAIN, m, 1.7f, .2f, .3f, 0, l * .735f, 0, LAITON, b); for (int s = -1; s < 2; s += 2) bloc(w, M.AIRAIN, m, .26f, .42f, .34f, s * .8f, l * .75f, 0, LAITON, b);
		bloc(w, M.VOXEL, m, .16f, l * .2f, .16f, 0, l * .85f, 0, rouge, r); rouage(w, new Matrix4f(m).translate(0, l * .97f, -.09f), 12, .05f, .12f, .18f, 0, .1f + .6f * ch, 1);
	}

	/** Un gardien voisin lève le poing : au décret de guerre, ou quand son maître revient d'entre les morts. */
	static Pose voisin(int genre, float t, int i) {
		Pose p = new Pose(); boolean guerre = genre == Scene.GUERRE; float h = guerre ? Guerre.TG + (i >> 1) * .18f : 6, k = S(h, h + .35f, t) * (1 - (guerre ? S(7.9f, 8.7f, t) : S(7.4f, 8.1f, t))), b = guerre ? ex(t, h, 3) : 0, v = guerre ? S(h - .1f, h + .1f, t) * (1 - S(Guerre.D - 1.3f, Guerre.D - .2f, t)) : k, r = guerre ? S(2.9f, 3.6f, t) * (1 - S(h, h + .2f, t)) : 0;
		Pose.p(p.te, .35f * r - .15f * k, 0, 0); Pose.p(p.bd, -2.8f * k, 0, .1f * k); Pose.p(p.bg, -.15f * k, 0, -.1f * k); p.lueur(.22f * v + .5f * b, .09f * v + .25f * b, .01f * v); p.tient = Math.max(k, r); return p;
	}
	/** Le cœur et les yeux des gardiens voisins. */
	private static void garde(Etat e, Toile w, int genre, float t) {
		for (int i = 0; i < e.voisins.length; i++) { Vector3f q = e.voisins[i]; float h = genre == Scene.GUERRE ? Guerre.TG + (i >> 1) * .18f : 6; Pose p = voisin(genre, t, i); float v = Math.min(1, p.emi[0] / .22f), b = genre == Scene.GUERRE ? ex(t, h, 3) : 0; if (v < .02f) continue;
			regard(w, new Corps(q.x, q.y, q.z, i < e.caps.length ? e.caps[i] : 0, 1 / e.place, p), 1 / e.place, .8f * v, 5 + 4 * v + 14 * b, c(1, .48f, .16f), .55f * v, 18 + 16 * v + 30 * b, BRAISE);
			if (genre != Scene.GUERRE) continue;
			for (int j = 0; j < 5; j++) { float a = t * 2.4f + j / 5f * TAU, y = q.y + .3f + ((j * .37f + t * .8f) % 1) * 2.6f; Vector3f o = new Vector3f(q.x + sin(a) * 1.25f, y, q.z + cos(a) * 1.25f); seg(w, o, new Vector3f(o).add(0, .55f, 0), .05f, .01f, 1, .6f, .2f, .8f * v, 0); } }
	}

	// ============================================================ 1. DÉCRET DE GUERRE
	static final class Guerre implements Scene {
		static final float D = 9.6f, TX = 6.15f, TG = 4.7f; static final int N = 10;
		static float tombe(int i) { return TD + .35f + i * .12f; }
		private static float angle(int i) { return PI * ((i >> 1) + .5f) / 5 * (i % 2 == 1 ? 1 : -1); }
		static float x(int i) { return sin(angle(i)) * 7.6f; }
		static float z(int i) { return cos(angle(i)) * 7.6f; }
		private static final Eclat[] E, EX = gerbe(170, TX, 0, 5.9f, 1.2f, 8, 6, .04f, .8f); private static final Motte[] MO = new Motte[80];
		static { var l = new ArrayList<Eclat[]>(); for (int i = 0; i < N; i++) l.add(gerbe(16, tombe(i) + .22f, x(i), .15f, z(i), 3, 6, .035f, .6f)); E = joindre(l);
			for (int i = 0; i < 80; i++) { float a = al() * TAU; MO[i] = new Motte(tombe(i % N) + .22f, x(i % N), .1f, z(i % N), cos(a) * 2.5f, 2 + al() * 4, sin(a) * 2.5f, .1f + al() * .16f, al() * 9, 1 + al() * .5f, 1); } }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return D; }
		@Override public float voile(float t) { return voileD(t, D); }
		@Override public float secousse(float t) { float s = coups(t, new float[] {.4f, .06f, 8}, new float[] {TD, .4f, 4.5f}, new float[] {TG, .12f, 6}, new float[] {TX, .4f, 4}); for (int i = 0; i < N; i++) s = Math.max(s, .13f * ex(t, tombe(i) + .22f, 8)); return s; }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, fx = ex(t, TX, 3), fin = 1 - S(D - 1.3f, D - .2f, t); Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f(); decret(e, w, 0, D);
			for (int i = 0; i < N; i++) { float h = tombe(i), k = cl((t - h) / .22f), v = t - h - .22f; if (t <= h || fin <= .02f) continue; float sol = haut(e, x(i), z(i)), an = (i + .5f) / N * TAU;
				m.translation(x(i), sol + 14 * (1 - k) - .75f - 4.6f * (1 - fin), z(i)).rotateXYZ(v > 0 ? .05f * exp(-v * 5) * sin(v * 50) : 0, an, v > 0 ? .04f * exp(-v * 4) * sin(v * 44) : 0);
				epee(w, m, 4.4f, .15f + 1.1f * ex(t, h + .22f, 4) + .5f * S(4.2f, 4.6f, t) * (.7f + .3f * sin(t * 5 + i)) + .6f * fx);
				if (t < h + .22f) { a.set(x(i), sol + 14 * (1 - k) + 3, z(i)); seg(w, a, b.set(a).add(0, 5, 0), .3f, .02f, 1, .75f, .35f, .7f, 0); }
				float o = v; if (o > 0 && o < .9f) choc(e, w, x(i), z(i), o * 6, 1, .69f, .31f, 1 - o / .9f); }
			// le courant passe d'épée en épée, puis des dernières jusqu'aux gardiens
			float kc = S(4, 4.6f, t) * (1 - S(5.3f, 6, t)); int gr = (int) (t * 20) * 3;
			if (kc > .01f) { for (int i = 0; i < N - 2; i++) foudre(w, a.set(x(i), haut(e, x(i), z(i)) + 2.9f, z(i)), b.set(x(i + 2), haut(e, x(i + 2), z(i + 2)) + 2.9f, z(i + 2)), gr + i, kc * .7f, 1, .65f, .2f, .5f, .26f, 8);
				for (int g = 0; g < e.voisins.length; g++) { Vector3f q = e.voisins[g]; float kg = S(TG - .25f + (g >> 1) * .18f, TG + (g >> 1) * .18f, t) * kc; if (kg < .02f) continue; int p = 0; for (int i = 1; i < N; i++) if (Math.hypot(x(i) - q.x, z(i) - q.z) < Math.hypot(x(p) - q.x, z(p) - q.z)) p = i;
					foudre(w, a.set(x(p), haut(e, x(p), z(p)) + 2.9f, z(p)), b.set(q.x, q.y + 1.7f / e.place, q.z), gr + 40 + g, kg, 1, .65f, .2f, .7f, .3f, 8); } }
			garde(e, w, Scene.GUERRE, t); for (int g = 0; g < Math.min(4, e.voisins.length); g++) ondes(e, w, t, 1, .69f, .31f, TG + (g >> 1) * .18f, e.voisins[g].x, e.voisins[g].z, 9);
			// les deux lames croisées
			if (t > TX - .4f && fin > .02f) for (int i = 0; i < 2; i++) { float s = i == 1 ? 1 : -1, k = vite(cl((t - TX + .4f) / .4f)), v = t - TX;
				m.translation(s * (2.35f + 7 * (1 - k)), 3.6f + 4 * (1 - k) + (1 - fin) * 7, 2.6f - i * .16f).rotateZ(s * (.72f - .9f * (1 - k)) + (v > 0 ? s * .05f * exp(-v * 6) * sin(v * 40) : 0)); epee(w, m, 6.2f, .25f + 1.3f * fx + .2f * sin(t * 4)); }
			ondes(e, w, t, 1, .69f, .31f, TX, 0, 0, 26); for (Motte d : MO) if (motte(d, t, 0, haut(e, d.x(), d.z()), 0, m)) terre(e, w, m, sol(e, d.x(), d.z()), 0, 0, 0, 0);
			etincelles(w, E, t, 0, 0, 0, 1, .9f, .6f, 1, .45f, .1f, .05f); etincelles(w, EX, t, 0, 0, 0, 1, .95f, .75f, 1, .5f, .12f, .05f); eclair(w, 0, 5.9f, 3.1f, 17 * fx, 1, .8f, .46f, fx);
		}
	}

	// ============================================================ 2. LE RAPPEL AU TRÔNE
	/** Le temps s'arrête (TS), repart à l'envers (TR), les chaînes arrachent (TA) ; le serveur téléporte à TC ; retombée au trône à TB. */
	public static final float TS = .8f, TR = 1.55f, TA = 2.65f, TC = 3.3f, TB = 4.15f, DEBOUT = 5;
	static final float RETOUR = 8.6f;
	/** De combien le joueur rappelé est soulevé (à l'image seulement). */
	public static float vol(int genre, float t) { return genre == Scene.RAPPEL ? 1.2f * S(1.9f, 2.45f, t) + 26 * (t > TA ? cl((t - TA) / .5f, 0, 1.3f) * cl((t - TA) / .5f, 0, 1.3f) : 0) : Math.max(0, 9 * (1 - (t - TC) / (TB - TC))); }
	/** Où la scène mène les yeux de celui qui la vit : lacet et tangente en degrés, et de combien elle ramène d'abord la vue vers l'avant (0 à 1). */
	public static float[] vue(int g, float t) {
		float rx, ry = 0, k = S(0, .7f, t), leve = .78f * S(1, 1.5f, t);
		switch (g) {
			case Scene.GUERRE -> { rx = -.05f + leve * (1 - S(2.85f, 3.2f, t)) + .98f * S(5.7f, 6.05f, t) * (1 - S(7.4f, 8.2f, t)); ry = .55f * S(4.3f, 4.7f, t) * (1 - S(5.4f, 5.8f, t)); }
			case Scene.FORGE -> rx = -.02f + leve * (1 - S(3, 3.7f, t)) + .12f * S(3.5f, 4, t) * (1 - S(7, 8, t));
			case Scene.PROSPERITE -> rx = -.05f + leve * (1 - S(2.85f, 3.5f, t)) - .12f * S(4, 5.5f, t) * (1 - S(5.95f, 6.1f, t)) + .3f * S(6, 6.25f, t) * (1 - S(7, 7.7f, t));
			case Scene.AMES -> rx = -.02f + .12f * S(1, 2, t);
			case Scene.CROISSANCE -> rx = .02f + .12f * S(1, 2, t) - .2f * S(3.5f, 3.9f, t) * (1 - S(6.4f, 6.9f, t)) + .85f * S(6.7f, 7.2f, t) * (1 - S(8.6f, 9.6f, t));
			case Scene.RESONANCE -> rx = -.02f + .12f * S(1, 2, t) + .12f * S(4.6f, 5.2f, t) * (1 - S(TE_, TE_ + .6f, t));
			case Scene.RAPPEL -> { k = S(0, .6f, t); rx = -.05f + .25f * S(.7f, .8f, t) - 1.1f * S(TA + .05f, TA + .4f, t); }
			case Scene.RETOUR -> { k = 0; rx = t < TB ? -1.1f : -1.1f * (1 - S(TB + .1f, 5.4f, t)) + .05f * S(TB, 5.4f, t); }
			default -> { return new float[3]; }
		}
		return new float[] {-ry * 57.29578f, -rx * 57.29578f, k};
	}
	private static final float TE_ = SceneChant.TE;
	/** L'horloge et le sceau, où qu'on soit : re = temps remonté. */
	private static float remonte(float t) { return t > TR ? (t - TR) * (t - TR) * 9 : 0; }
	private static void aiguille(Toile w, Matrix4f m, float a, float z, float l, float g) { decoupe(w, new Matrix4f(m).translate(0, 0, z + .04f).rotateZ(a), .04f, c(1, .84f, .54f), c(.45f, .27f, .08f), 0, -.5f, g, .2f, g * .5f, l * .8f, 0, l, -g * .5f, l * .8f, -g, .2f); }

	static final class Rappel implements Scene {
		private static final Eclat[] E = gerbe(120, TA, 0, .3f, 0, 4, 12, .035f, .6f); private static final float[][] POU = new float[60][4], PT = {{.38f, 1.35f, 0}, {-.38f, 1.35f, 0}, {.14f, .1f, 0}, {-.14f, .1f, 0}}, AN = {{.7f}, {2.4f}, {3.9f}, {5.5f}};
		static { for (float[] p : POU) { p[0] = al() * TAU; p[1] = 1 + al() * 4.5f; p[2] = .2f + al() * 4; p[3] = .03f + al() * .05f; } }
		@Override public float duree() { return 6.2f; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return TA; }
		@Override public float voile(float t) { return .62f * S(TS, TS + .12f, t) * (1 - S(TA, TA + .3f, t)); }
		@Override public float champ(float t) { return .28f * S(TA, TA + .4f, t) * (1 - S(TC - .1f, TC + .1f, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {.05f, .16f, 9}, new float[] {TR, .08f, 6}, new float[] {1.9f, .12f, 8}, new float[] {TA, .4f, 5}); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, kh = back((t - TS) / .35f) * (1 - S(TA, TA + .45f, t)), re = remonte(t), cy = Math.min(e.libre, vol(Scene.RAPPEL, t)); Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f(), q = new Vector3f();
			// l'horloge géante : derrière lui pour ses amis, devant lui pour ses propres yeux
			if (kh > .01f) { float ks = cl((e.libre + 1.9f) / 7, .35f, 1); if (e.moi) { float d = cl(e.devant - .5f, 1.6f, 8); ks = Math.min(ks, d / 8); m.translation(0, 1.62f + 1.98f * ks, d).rotateY(PI); } else m.translation(0, 3 * ks, -Math.min(1.7f, Math.max(.45f, e.arriere - .4f))); m.scale(kh * ks);
				rouage(w, new Matrix4f(m).rotateZ(re * .35f), 48, .085f, 3.6f, .2f, 0, .2f + .6f * ex(t, TS, 3), cl(kh)); w.op = cl(kh); aiguille(w, m, .9f + re * .35f, .35f, 2.2f, .2f); aiguille(w, m, -2.2f + re * 2.2f + (t < TR && t > TS ? .03f * sin(t * 60) : 0), .45f, 3, .12f); w.op = 1;
				cadran(w, new Matrix4f(m).translate(0, 0, .25f), 3.5f, .9f * cl(kh)); }
			// la poussière suspendue
			if (t > TS && t < TA) for (float[] p : POU) { float y = p[2] + (t > TR ? -.35f * (t - TR) * ((p[0] * 7) % 1) : 0); seg(w, a.set(cos(p[0]) * p[1], y, sin(p[0]) * p[1]), b.set(a).add(0, p[3] * 1.6f, 0), p[3], p[3], 1, .85f, .5f, .7f, .7f); }
			// quatre chaînes, du sol vers les poignets et les chevilles
			if (t > 1.75f && t < TA + .5f) { float kc = S(1.75f, 2.1f, t); for (int i = 0; i < 4; i++) { float an = AN[i][0], x = cos(an) * 3.4f, z = sin(an) * 3.4f; a.set(x, haut(e, x, z), z); b.set(PT[i][0], PT[i][1] + cy, PT[i][2]); b.sub(a, q).normalize(); Quaternionf r = new Quaternionf().rotationTo(0, 1, 0, q.x, q.y, q.z); int n = Math.round(cl(a.distance(b) / .3f, 14, 40));
				for (int j = 0; j < n; j++) { float k = (j + .5f) / n; if (k > kc) break; a.lerp(b, k, q); q.y += 1.1f * sin(k * PI) * (1 - S(2.1f, 2.45f, t)); m.translation(q).rotate(r).rotateY(j % 2 == 0 ? 0 : PI / 2); maillon(w, m, .8f, .5f, .22f, .5f, .28f, .08f); } } }
			sceau(e, w, 2.3f, out((t - 1.6f) / .5f), -re * .5f, 1 - S(TA + .1f, TC, t), .4f + .6f * ex(t, TA, 3));
			// le cadran brûlé dans l'herbe, qui s'efface après son départ
			if (t > TA) tapis(e, w, M.CADRAN_SOL, 0, 0, 2.3f, 0, .05f, 1, 1, 1, u -> .9f * (1 - S(4.6f, 6.1f, t)));
			float k1 = S(TA - .35f, TA, t) * (1 - S(TA + .2f, TC, t)); if (k1 > .01f) tube(w, new Matrix4f(), 1.08f * k1, 1.56f * k1, 14, 8, 1, .85f, .56f, k1);
			float f = Math.max(ex(t, TS, 5) * .6f, ex(t, TA, 4)); nappe(e, w, 0, 0, 15, 1, .6f, .19f, .3f * S(TS, TR, t) * (1 - S(TA, TC + .5f, t)) + .4f * f);
			ondes(e, w, t, 1, .78f, .44f, TS, 0, 0, 22, TA, 0, 0, 20); etincelles(w, E, t, 0, 0, 0, 1, .92f, .65f, 1, .5f, .12f, .05f); eclair(w, 0, 1.5f, .5f, 14 * f, 1, .91f, .72f, f * (e.moi ? .6f : 1));
		}
	}
	/** Le cadran de l'horloge, dressé face à +z de « m ». */
	private static void cadran(Toile w, Matrix4f m, float r, float o) { Vector3f p = new Vector3f(); for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; m.transformPosition(x * r, y * r, 0, p); w.s(M.CADRAN_ECLAT, p.x, p.y, p.z, .5f + x / 2, .5f - y / 2, 1, 1, 1, o); } }

	/** Au trône : e.force = distance entre le siège et la place où il retombe. L'horloge continue : la scène commence à TC. */
	static final class Retour implements Scene {
		private static final Eclat[] E = gerbe(140, TB, 0, .2f, 0, 8, 5, .035f, .6f); private static final float[][] VR = new float[46][8];
		static { for (float[] d : VR) { float a = al() * TAU, b = al() * 2.1f; d[0] = cos(a) * .62f; d[1] = .1f + b * .9f; d[2] = sin(a) * .62f; d[3] = cos(a) * (2 + al() * 4); d[4] = 1 + al() * 3; d[5] = sin(a) * (2 + al() * 4); d[6] = .09f + al() * .13f; d[7] = al() * 12 - 6; } }
		@Override public float duree() { return RETOUR; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return RETOUR; }
		@Override public float voile(float t) { return .35f * S(TC, TC + .1f, t) * (1 - S(6.5f, 8, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {TB, .42f, 4.5f}); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, z = e.force, cy = Math.min(e.libre, vol(Scene.RETOUR, t)), hi = Math.min(8.6f, Math.max(2.6f, e.libre + 1.4f)); Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f(), dec = new Vector3f(0, 0, z);
			// l'iris d'engrenages s'ouvre dans le ciel
			float ki = back((t - TC) / .35f) * (1 - S(4.7f, 5.4f, t)), ou = S(TC + .2f, TC + .55f, t) * (1 - S(4.4f, 4.9f, t));
			if (ki > .02f) { rouage(w, m.translation(0, hi, z).rotateX(PI / 2).rotateZ(t).scale(ki), 48, .075f, 3, .2f, 0, .6f, 1);
				for (int i = 0; i < 8; i++) { float an = i / 8f * TAU + t * .6f, r = (1.1f + 1.15f * ou) * ki; rouage(w, m.translation(cos(an) * r, hi - .05f, z + sin(an) * r).rotateX(PI / 2).rotateZ((i % 2 == 1 ? -1 : 1) * t * 4).scale(ki), 16, .075f, .35f, .16f, 2, .5f, 1); } }
			float k2 = S(TC + .3f, TC + .55f, t) * (1 - S(TB + .4f, 5.3f, t)); tube(w, m.translation(0, 0, z), 1.3f * k2, 1.82f * k2, hi, 8, 1, .85f, .56f, (e.moi ? .25f : .5f) * k2);
			float fin = 1 - S(7, 8.3f, t); Matrix4f o = new Matrix4f(); sceauEn(e, w, 0, z, 3.2f, out((t - TB + .15f) / .4f), t * .4f, fin, .1f + .8f * ex(t, TB, 3));
			// les effets néfastes se brisent comme du verre
			float v = Math.max(0, t - 5.05f); if (t > TB + .1f && v < 1.1f) for (int i = 0; i < VR.length; i++) { float[] d = VR[i]; float s = d[6] * S(TB + .1f, TB + .4f, t) * (1 - S(.8f, 1.1f, v)); if (e.moi) s *= S(0, .15f, v); if (s < .01f) continue;
				o.translation(d[0] + d[3] * v, Math.max(.05f, d[1] + d[4] * v - 7 * v * v), z + d[2] + d[5] * v).rotate(axe(d[7] * v + i, .55f, .77f, .33f)).scale(s * 1.5f, s * 1.5f, s * .25f); w.op = .8f; boite(w, M.VOXEL, o, .48f, .78f, .42f, .11f, .35f, .11f); w.op = 1; }
			garde(e, w, Scene.RETOUR, t);
			float f = Math.max(ex(t, TC, 5) * .5f, ex(t, TB, 3.4f)); nappe(e, w, 0, z, 15, 1, .6f, .19f, .3f * fin + .4f * f); ondes(e, w, t, 1, .78f, .44f, TB, 0, z, 22, TB + .13f, 0, z, 16);
			etincelles(w, E, t, dec.x, 0, dec.z, 1, .92f, .65f, 1, .5f, .12f, .05f);
			if (t < TB) for (int i = 0; i < 6; i++) { float an = i / 6f * TAU + t * 5; seg(w, a.set(cos(an) * .6f, cy + 1, z + sin(an) * .6f), b.set(a).add(0, 3, 0), .07f, .01f, 1, .8f, .4f, .9f, 0); }
			eclair(w, 0, t < TB ? 2 : 1, z + .5f, 9 * f, 1, .91f, .72f, .6f * f * (e.moi ? .5f : 1));
		}
	}
	/** Le sceau d'engrenages ailleurs qu'à l'origine. */
	private static void sceauEn(Etat e, Toile w, float x, float z, float r, float k, float tour, float op, float ch) {
		if (k < .02f || op < .02f) return; Matrix4f b = new Matrix4f().translate(x, haut(e, x, z) + .05f, z).rotateX(-PI / 2).scale(k, k, 1); float R1 = r * 56 / 44;
		rouage(w, new Matrix4f(b).rotateZ(tour), 44, r / 44, r * .84f, .1f, 0, ch, op); rouage(w, new Matrix4f(b).rotateZ(-tour * 1.6f), 30, r * .62f / 30, r * .5f, .1f, 0, ch, op);
		for (int i = 0; i < 8; i++) { float a = i / 8f * TAU; rouage(w, new Matrix4f(b).translate(cos(a) * R1, sin(a) * R1, 0).rotateZ(a + PI + PI / 12 - 44 / 12f * (tour - a)), 12, r / 44, r * .07f, .1f, 2, ch, op); }
	}

	// ============================================================ 3. DÉCRET DE LA FORGE
	/** Les quatre coups du marteau à vapeur : deux, quatre, huit, seize lingots. */
	public static final float[] COUPS = {4.4f, 5.15f, 5.8f, 6.6f};
	static final class Forge implements Scene {
		static final float D = 10.4f, AZ = 4.6f; private static final Eclat[][] E = new Eclat[4][]; private static final Bouffee[] VA = new Bouffee[48]; private static final Motte[] MO = new Motte[50];
		static { for (int i = 0; i < 4; i++) E[i] = gerbe(70 + i * 30, COUPS[i], 0, 1.9f, AZ, 6 + i * 1.5f, 5 + i, .04f, .6f);
			for (int i = 0; i < 48; i++) { float s = i % 2 == 1 ? 1 : -1; VA[i] = new Bouffee(COUPS[i % 4] + .05f + al() * .12f, 0, s * 1.2f, 2.3f, AZ + al() - .5f, s * (2.5f + al() * 3), .6f + al(), al() - .5f, .7f + al() * .8f, .8f + al() * .7f, .91f, .8f, .68f, .32f); }
			for (int i = 0; i < 50; i++) { float a = al() * TAU; MO[i] = new Motte(2.95f + al() * .2f, cos(a) * 1.4f, .1f, AZ + sin(a) * .9f, cos(a) * 3, 2 + al() * 3, sin(a) * 3, .1f + al() * .17f, al() * 9, 1 + al() * .4f, 1); } }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return voileD(t, D); }
		@Override public float secousse(float t) { float s = coups(t, new float[] {.4f, .06f, 8}, new float[] {TD, .4f, 4.5f}, new float[] {3, .12f, 6}); for (int i = 0; i < 4; i++) s = Math.max(s, (.24f + .07f * i) * ex(t, COUPS[i], 6)); return s; }
		/** Place du lingot i après n coups ; n = 5 : l'éventail final. */
		private static Vector3f place(int i, int n) {
			if (n >= 5) { float s = (i + .5f) / 8 - 1, a = s * 1.75f; return new Vector3f(sin(a) * 5.6f, 1.5f + 1.7f * cos(s * PI / 2), cos(a) * 5.6f - .6f); }
			int j = i % (1 << n); float s = j + .5f - (1 << n) / 2f;
			if (n < 2) return new Vector3f(s * 1.15f, 1.77f, AZ); if (n == 2) return new Vector3f((j % 2 - .5f) * 1.15f, 1.77f + (j >> 1) * .32f, AZ);
			if (n == 3) return new Vector3f(((j & 3) - 1.5f) * .992f, 2.7f + .2f * sin(j * 2), AZ + ((j >> 2) - .5f) * 1.6f);
			float a = j / 16f * TAU; return new Vector3f(cos(a) * 2.6f, 2.8f + .35f * (j % 2), AZ + sin(a) * 2.6f);
		}
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, fr = 0, fin = 1 - S(D - 1.3f, D - .2f, t); for (int i = 0; i < 4; i++) fr = Math.max(fr, ex(t, COUPS[i], 5) * (.6f + .13f * i)); decret(e, w, 1, D); Matrix4f m = new Matrix4f(), q = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f();
			float[] ef = c(.06f + .3f * fr, .08f + .16f * fr, .14f); float sol = haut(e, 0, AZ);
			// l'enclume : sur la matière dorée, ces teintes donnent un fer sombre qui rougit au coup
			float ke = back((t - 2.95f) / .4f) * fin * (1 - S(7.2f, 7.9f, t)); if (ke > .02f) { m.translation(0, -2.1f * (1 - ke), AZ);
				float[][] B = {{2, .4f, 1.3f, 0, .2f}, {1.4f, .25f, .95f, 0, .52f}, {.95f, .55f, .7f, 0, .9f}, {2.5f, .6f, 1.1f, 0, 1.45f}, {.7f, .42f, .8f, 1.55f, 1.52f}, {.5f, .28f, .5f, 2.1f, 1.58f}}; for (float[] k : B) bloc(w, M.AIRAIN, m, k[0], k[1], k[2], k[3], k[4], 0, FER, ef); for (int s = -1; s < 2; s += 2) bloc(w, M.AIRAIN, m, 2.5f, .09f, .06f, 0, 1.68f, s * .56f, LAITON, EA); }
			// le rouleau fond et coule
			if (t > 3.15f && t < 4.35f) { float k0 = S(3.15f, 3.45f, t), k1 = S(3.9f, 4.15f, t), ht = PY - 1.7f, y0 = L(ht, 1.8f, k0), yh = L(ht, 1.8f, k1), kf = S(3.4f, 4, t) * (1 - S(4.2f, 4.35f, t)); float[] cou = c(1, .71f, .28f); q.translation(0, 0, AZ).scale(1 + .15f * sin(t * 30), 1, 1);
				if (yh - y0 > .02f) fut(w, M.VOXEL, q, 10, .2f, .13f, yh - y0, y0, ZERO, cou); if (k0 > .9f && k1 < 1) for (int i = 0; i < 10; i++) { float k = (t * 2.6f + i / 10f) % 1; boite(w, M.VOXEL, m.translation(.05f * sin(i * 9), L(yh, y0, k), AZ).rotateY(k * 5).scale(.27f), 0, 0, 0, 1, .71f, .28f); }
				if (kf > .02f) fut(w, M.VOXEL, m.translation(0, 0, AZ).scale(.62f * kf, 1, .36f * kf), 18, 1, 1, .07f, 1.76f, ZERO, cou); halo(w, 0, L(yh, y0, .5f), AZ, 3.4f, 1, .6f, .2f, .45f * (1 - k1)); }
			// le marteau à vapeur
			float des = S(3.6f, 4, t) * (1 - S(7, 7.7f, t)), hy = 5.2f; for (float h : COUPS) if (t > h - .55f && t < h + .45f) { float v = cl((t - h + .16f) / .16f); hy = t < h ? 1.82f + 3.4f * (1 - v * v) : 1.82f + 3.4f * S(h + .1f, h + .45f, t); }
			if (des > .01f) { m.translation(0, hy + 8 * (1 - des), AZ); bloc(w, M.AIRAIN, m, 2.3f, 1.5f, 1.7f, 0, .75f, 0, FER, ef); bloc(w, M.AIRAIN, m, 2.46f, .24f, 1.86f, 0, .4f, 0, LAITON, EA); bloc(w, M.AIRAIN, m, 2.46f, .24f, 1.86f, 0, 1.25f, 0, LAITON, EA); fut(w, M.AIRAIN, m, 14, .36f, .36f, 12, 1.5f, LAITON, EA);
				for (int i = 0; i < 2; i++) rouage(w, new Matrix4f(m).translate(0, .82f, i == 1 ? .87f : -.99f).rotateZ((i == 1 ? 1 : -1) * t * 3), 14, .05f, .2f, .12f, 3, .1f, 1);
				float Y = 8.3f + 8 * (1 - des); fut(w, M.AIRAIN, m.translation(0, 0, AZ), 18, 1.15f, 1, 2.6f, Y, LAITON, EA); rouage(w, m.translation(0, Y + .2f, AZ).rotateX(PI / 2).rotateZ(t * 1.5f), 30, .09f, 1.1f, .3f, 0, .2f + .6f * fr, 1); }
			// les lingots se dédoublent à chaque coup
			int n = 0; for (float h : COUPS) if (t >= h) n++; float ap = n > 0 ? COUPS[n - 1] : 0, k = n > 0 ? out((t - ap) / .35f) : 0, kv = S(7, 7.9f, t);
			if (t > 4.05f && fin > .01f) for (int i = 0; i < 1 << n; i++) { Vector3f p = place(i, Math.max(0, n - 1)); if (n > 0) p.lerp(place(i, n), k); if (n == 4 && t > 7) p.lerp(place(i, 5), S(0, 1, (t - 7 - i * .02f) / .9f)); if (n > 0 && k < 1) p.y += .7f * sin(k * PI); if (n >= 3) p.y += .08f * sin(t * 2.4f + i);
				float s = (n == 0 ? 1.1f : n < 3 ? 1 : .9f) * (1 + .12f * kv) * (fin > .5f ? 1 : fin * 2 + .01f), a5 = ((i + .5f) / 8 - 1) * 1.75f, ch = 1 - S(7.6f, 9.2f, t - i % 5 * .12f); float[] co = mix(c(1, 1, 1), c(.48f, .23f, .09f), ch), em = c(.16f + 1.4f * ch, .07f + .5f * ch * (.85f + .15f * sin(t * 12 + i)), .01f + .12f * ch);
				m.translation(p).rotateY(n >= 3 ? kv > 0 ? L(i, a5, kv) : i + t * .8f * S(COUPS[2], COUPS[3] + .5f, t) : 0).rotateZ(n > 0 && k < 1 ? k * TAU : 0).scale(s); lingot(w, m, co, em); halo(w, p.x, p.y + .15f, p.z, 1.5f + 1.2f * fr, 1, .6f, .23f, (.12f + .6f * ch) * pres(e, w, p));
				if (kv > 0) for (int j = 0; j < 4; j++) { a.set(p.x, p.y - .15f - j * .18f - (t * 1.5f + i * .3f) % 1 * .1f, p.z); seg(w, a, b.set(a).add(0, -.12f, 0), .03f, .03f, 1, .6f, .2f, (1 - S(7.8f, 9, t)) * (1 - j / 4f), 0); } }
			for (int i = 0; i < 4; i++) ondes(e, w, t, 1, .69f, .31f, COUPS[i], 0, AZ, 12 + i * 3); for (Bouffee v : VA) bouffee(w, v, t, 0, 0, 0); for (Motte d : MO) if (motte(d, t, 0, sol, 0, m)) terre(e, w, m, sol(e, d.x(), d.z()), 0, 0, 0, 0);
			for (Eclat[] l : E) etincelles(w, l, t, 0, 0, 0, 1, .95f, .7f, 1, .45f, .08f, .05f); eclair(w, 0, 2.1f, AZ + 1.7f, 13 * fr, 1, .74f, .38f, fr);
		}
		/** Un lingot : une barre dont les flancs penchent. */
		private static void lingot(Toile w, Matrix4f m, float[] co, float[] em) {
			Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f n = new Vector3f(), v = new Vector3f();
			for (int f = 0; f < 6; f++) { float[][] q = switch (f) { case 0 -> new float[][] {{-.5f, 0, .21f}, {.5f, 0, .21f}, {.38f, .3f, .21f}, {-.38f, .3f, .21f}}; case 1 -> new float[][] {{.5f, 0, -.21f}, {-.5f, 0, -.21f}, {-.38f, .3f, -.21f}, {.38f, .3f, -.21f}}; case 2 -> new float[][] {{.5f, 0, .21f}, {.5f, 0, -.21f}, {.38f, .3f, -.21f}, {.38f, .3f, .21f}}; case 3 -> new float[][] {{-.5f, 0, -.21f}, {-.5f, 0, .21f}, {-.38f, .3f, .21f}, {-.38f, .3f, -.21f}}; case 4 -> new float[][] {{-.38f, .3f, .21f}, {.38f, .3f, .21f}, {.38f, .3f, -.21f}, {-.38f, .3f, -.21f}}; default -> new float[][] {{-.5f, 0, -.21f}, {.5f, 0, -.21f}, {.5f, 0, .21f}, {-.5f, 0, .21f}}; };
				for (int i = 0; i < 4; i++) m.transformPosition(q[i][0], q[i][1], q[i][2], p[i]); p[1].sub(p[0], n).cross(p[3].sub(p[0], v)).normalize(); if (w.oeil.sub(p[0], v).dot(n) <= 0) continue;
				for (int i = 0; i < 4; i++) w.s(M.AIRAIN, p[i].x, p[i].y, p[i].z, q[i][0] + .5f, f == 4 || f == 5 ? q[i][2] : q[i][1], Math.min(1, co[0] * lumiere(n, 0) + em[0]), Math.min(1, co[1] * lumiere(n, 1) + em[1]), Math.min(1, co[2] * lumiere(n, 2) + em[2]), 1); }
		}
	}

	// ============================================================ 4. DÉCRET DE PROSPÉRITÉ
	/** La pièce claque au sol (TP), puis chaque pile grandit de moitié (TM). */
	public static final float TP = 6, TM = 7.95f;
	static final class Prosperite implements Scene {
		static final float D = 10.4f, ZP = 5, RP = 2.3f; static final int NP = 14;
		private static float a(int i) { return (i % 2 == 1 ? 1 : -1) * (.78f + (i >> 1) * .27f); }
		private static float r(int i) { return 5.2f + (i >> 1) % 2 * 1.7f; }
		private static float x(int i) { return sin(a(i)) * r(i); }
		private static float z(int i) { return cos(a(i)) * r(i) + .6f; }
		private static int h(int i) { return 12 + i * 7 % 5 * 2; }
		/** pile, rang, départ, élan, tour, écart x, écart z, angle. */
		private static final float[][] VO, PL = new float[90][5]; private static final Eclat[] E = gerbe(200, TP, 0, .2f, ZP, 7, 11, .04f, .9f), EM; private static final Motte[] MO = new Motte[60];
		static { var l = new ArrayList<float[]>(); var g = new ArrayList<Eclat[]>(); for (int i = 0; i < NP; i++) { g.add(gerbe(9, TM + i * .05f, x(i), h(i) * .12f, z(i), 1.6f, 5, .035f, .6f)); for (int j = 0; j < h(i); j++) l.add(new float[] {i, j, TP + .05f + j * .055f + al() * .12f, 7 + al() * 3, al() * 14 + 5, (al() - .5f) * .09f, (al() - .5f) * .09f, al() * 3}); } VO = l.toArray(new float[0][]); EM = joindre(g);
			for (float[] p : PL) { float a = al() * TAU; p[0] = TP + al() * 1.5f; p[1] = cos(a) * (1 + al() * 5); p[2] = sin(a) * (1 + al() * 5); p[3] = 9 + al() * 7; p[4] = al() * 16 - 8; }
			for (int i = 0; i < 60; i++) { float a = al() * TAU; MO[i] = new Motte(TP + al() * .06f, cos(a) * 1.2f, .1f, ZP + sin(a) * 1.2f, cos(a) * 5, 3 + al() * 5, sin(a) * 5, .1f + al() * .2f, al() * 9, 1.2f + al() * .4f, 1); } }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return voileD(t, D); }
		@Override public float secousse(float t) { return coups(t, new float[] {.4f, .06f, 8}, new float[] {TD, .4f, 4.5f}, new float[] {3.55f, .2f, 7}, new float[] {4.05f, .1f, 8}, new float[] {TP, .45f, 4.5f}, new float[] {TM, .1f, 5}); }
		private static final float[] CP = {.82f, .57f, .24f}, EP = {.24f, .12f, .02f};
		/** Une pièce couchée : le dessus seulement et huit pans. */
		private static void piece(Toile w, Matrix4f m, float r, float h, float[] c, float[] em, boolean dessus) { if (dessus) tourner(w, M.VOXEL, m.rotateX(-PI / 2), 9, c, em, 0, -h / 2, r, -h / 2, r, h / 2, 0, h / 2); else tourner(w, M.VOXEL, m.rotateX(-PI / 2), 9, c, em, r, -h / 2, r, h / 2); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, TP, 3), fm = ex(t, TM, 3), fin = 1 - S(D - 1.3f, D - .2f, t); decret(e, w, 2, D); Matrix4f m = new Matrix4f(), q = new Matrix4f(); Vector3f A = new Vector3f(), B = new Vector3f();
			// la pièce géante : chute, rebond, puis elle se couche en accélérant
			if (t > TD && fin > .02f) { float y, z = ZP, th = 0, ph;
				if (t < 3.55f) { float k = cl((t - TD - .25f) / .6f); y = L(PY, RP, k * k); z = L(PZ, ZP, S(TD, 3.5f, t)); ph = (t - TD) * 9; } else if (t < 4.05f) { float k = (t - 3.55f) / .5f; y = RP + 6 * k * (1 - k); ph = 7.65f + (t - 3.55f) * 8; }
				else { float k = cl((t - 4.05f) / (TP - 4.05f)); th = k * k * PI / 2; ph = 11.65f + (Math.min(t, TP) - 4.05f) * 6 + 12 * k * k * k; y = RP * cos(th) + .14f * sin(th); }
				float g = Math.max(ex(t, TD, 2.2f), f); m.translation(0, y - (1 - fin) * .6f, z).rotateY(ph).rotateX(th).scale(.3f + .7f * back((t - TD) / .35f)); grande(w, m, .4f + .6f * g, .34f + .56f * g, .26f + .5f * g); rouage(w, q.set(m).translate(0, 0, -.1f), 40, RP / 40 * 1.05f, RP - .05f, .2f, 0, .1f + .9f * Math.max(ex(t, TD, 2), Math.max(f, .8f * fm)), 1);
				if (t > 4.05f && t < TP) for (int i = 0; i < 14; i++) { float u = ph - i * .13f, k = 1 - i / 14f; seg(w, A.set(sin(u) * RP * sin(th), .08f, ZP + cos(u) * RP * sin(th)), B.set(sin(u - .13f) * RP * sin(th), .08f, ZP + cos(u - .13f) * RP * sin(th)), .09f * k, .08f * k, 1, .72f, .28f, .9f * k, .9f * k); } }
			// les pièces retombent en piles ; seule celle du dessus montre sa face
			for (float[] o : VO) { int i = (int) o[0]; float a = t - o[2], k = cl(a / .95f), Y = .06f + o[1] * .12f, s = haut(e, x(i), z(i)); if (a <= 0 || fin < .02f) continue;
				if (k < 1) piece(w, m.translation(L(0, x(i), k), L(.3f, Y + s, k) + o[3] * 4 * k * (1 - k), L(ZP, z(i), k)).rotate(axe(o[4] * (1 - k) * 1.5f, .55f, .77f, .33f)), .42f, .12f, CP, EP, true);
				else piece(w, m.translation(x(i) + o[5], s + Y - (1 - fin) * 3, z(i) + o[6]).rotateY(o[7]), .42f, .12f, CP, EP, o[1] == h(i) - 1 && t < TM + i * .05f || t < TP + 2); }
			// la moitié en plus, en or brillant
			float[] co = {.95f, .78f, .29f}, em = c(.5f + .12f * sin(t * 6) + .4f * fm, .27f + .07f * sin(t * 6) + .25f * fm, .03f);
			if (t > TM && fin > .02f) for (int i = 0; i < NP; i++) { float hh = TM + i * .05f, s = haut(e, x(i), z(i)), ec = ex(t, hh, 2); int n = h(i) / 2; for (int j = 0; j < n; j++) { float a = t - hh - j * .03f, k = back(a / .25f); if (a <= 0) break; piece(w, m.translation(x(i) + .05f * sin(j * 5 + i), s + .06f + (h(i) + j) * .12f + .9f * (1 - Math.min(1, k)) - (1 - fin) * 4, z(i) + .05f * cos(j * 7)).rotateY(j), .43f * Math.max(.01f, k), .12f, co, em, j == n - 1 || k < 1); }
				halo(w, x(i), s + h(i) * .15f, z(i), 2 + 3 * ec, 1, .82f, .38f, (.3f * S(hh, hh + .1f, t) + .7f * ec) * fin); }
			for (float[] o : PL) { float a = t - o[0], Y = o[3] * a - 10 * a * a; if (a > 0 && Y > 0) piece(w, m.translation(o[1] * a, .2f + Y, ZP + o[2] * a).rotate(axe(o[4] * a, .55f, .77f, .33f)), .26f, .08f, CP, EP, true); }
			float kf = S(TP, TP + .1f, t) * (1 - S(TP + 1, TP + 1.7f, t)); if (kf > .01f) tube(w, m.translation(0, 0, ZP), .5f * (.6f + kf), 1.4f * (.6f + kf), 7, 6, 1, .82f, .44f, .7f * kf);
			for (Motte d : MO) if (motte(d, t, 0, haut(e, 0, ZP), 0, m)) terre(e, w, m, sol(e, d.x(), d.z()), 0, 0, 0, 0);
			ondes(e, w, t, 1, .82f, .44f, 3.55f, 0, ZP, 8, 4.05f, 0, ZP, 6, TP, 0, ZP, 26, TP + .12f, 0, ZP, 20, TM, 0, 0, 20); etincelles(w, E, t, 0, 0, 0, 1, .95f, .7f, 1, .6f, .15f, .05f); etincelles(w, EM, t, 0, 0, 0, 1, .95f, .7f, 1, .7f, .2f, .05f); eclair(w, 0, 1, ZP + .5f, 16 * f, 1, .9f, .66f, f);
		}
		/** Les deux faces frappées au soleil, et la tranche. */
		private static void grande(Toile w, Matrix4f m, float r, float g, float b) {
			Vector3f p = new Vector3f(), n = new Vector3f(), v = new Vector3f(); tourner(w, M.AIRAIN, m, 40, LAITON, c(.35f, .2f, .05f), RP, -.12f, RP, .12f);
			for (int f = 1; f >= -1; f -= 2) { m.transformDirection(n.set(0, 0, f)).normalize(); m.transformPosition(0, 0, .121f * f, p); if (w.oeil.sub(p, v).dot(n) <= 0) continue;
				for (int i = 0; i < 20; i++) for (int k = 0; k < 4; k++) { float an = (k == 0 || k == 3 ? 0 : k == 1 ? i * 2 : i * 2 + 2) / 40f * TAU, d = k == 0 ? 0 : 1; if (k == 3) { an = (i * 2 + 2) / 40f * TAU; d = 0; } float x = cos(an) * d, y = sin(an) * d; m.transformPosition(x * RP * f, y * RP, .121f * f, p);
					w.s(M.MONNAIE, p.x, p.y, p.z, .5f + x / 2, .5f - y / 2, Math.min(1, .6f * lumiere(n, 0) + r), Math.min(1, .6f * lumiere(n, 1) + g), Math.min(1, .6f * lumiere(n, 2) + b), 1); } }
		}
	}
}
